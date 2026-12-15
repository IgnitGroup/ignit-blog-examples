#!/usr/bin/env python3
r"""
record_tests.py - run Android instrumentation tests on one or more Android
devices, record each device with scrcpy (one recording per device per run),
timestamp every test start/end, then cut per-test clips with ffmpeg and
generate an HTML report.

Requirements on PATH: adb, scrcpy (2.5 or newer; tested with 5.0), ffmpeg + ffprobe,
Python 3.8+.

Before the tests start, each device briefly opens Settings and returns Home. These two
screen changes are timing markers: scrcpy's video starts at its first frame, not when
scrcpy starts, so the markers are found in the video afterwards to line test events up
with it (see Recorder). Per-device recording details are written to recording.json.

By default every connected device runs and records the full suite. Pass --shard to split
the suite across devices instead (faster, but each device records only its part).

Example:
  python3 record_tests.py \
      --instrument com.example.app.test/androidx.test.runner.AndroidJUnitRunner \
      --clips failed
"""
import argparse
import json
import os
import re
import shutil
import signal
import socket
import subprocess
import sys
import threading
import time
from concurrent.futures import ThreadPoolExecutor
from datetime import datetime
from pathlib import Path

# Next to this script: the report and overview pages, and the local server for them.
from report import FAILED_STATUSES, load_run, safe_name, write_index, write_report, write_run_meta
from server import serve

# Status codes printed by `am instrument -r` (INSTRUMENTATION_STATUS_CODE)
CODE_START = 1
# -4 is a failed JUnit assumption (assumeTrue): the test was skipped, so it counts as ignored.
CODE_RESULTS = {0: "passed", -1: "error", -2: "failed", -3: "ignored", -4: "ignored"}


# --------------------------------------------------------------------------
# Parsing `adb shell am instrument -w -r` output
# --------------------------------------------------------------------------
class InstrumentationParser:
    """Feed lines one at a time; returns {'code': int, 'data': dict} when a
    status block completes, otherwise None.

    Also keeps what the run as a whole reported, for failures outside any test:
    `result` (INSTRUMENTATION_RESULT keys, e.g. shortMsg=Process crashed.) and `problems`
    (INSTRUMENTATION_ABORTED / INSTRUMENTATION_FAILED lines)."""

    def __init__(self):
        self.block = {}
        self.result = {}
        self.problems = []
        self.target, self.last_key = None, None  # where continuation lines go

    def feed(self, line):
        line = line.rstrip("\r\n")
        if line.startswith("INSTRUMENTATION_STATUS_CODE:"):
            code = int(line.split(":", 1)[1].strip())
            result = {"code": code, "data": self.block}
            self.block, self.target, self.last_key = {}, None, None
            return result
        for prefix, target in (("INSTRUMENTATION_STATUS:", self.block),
                               ("INSTRUMENTATION_RESULT:", self.result)):
            if line.startswith(prefix):
                key, _, value = line[len(prefix):].strip().partition("=")
                target[key] = value
                self.target, self.last_key = target, key
                return None
        if line.startswith("INSTRUMENTATION_"):
            if line.startswith("INSTRUMENTATION_ABORTED:"):
                self.problems.append(line)
            self.target, self.last_key = None, None
            return None
        if "INSTRUMENTATION_FAILED" in line:  # e.g. android.util.AndroidException: ...
            self.problems.append(line.strip())
            return None
        if self.target is not None:  # continuation line (e.g. multi-line stack trace)
            self.target[self.last_key] += "\n" + line
        return None

    def run_error(self, code, data):
        """A status block that belongs to no test (no class/test keys) is a failure of the
        run itself, e.g. a missing test APK. Returns its message, or None."""
        if data.get("test") or code >= 0:
            return None
        return (data.get("Error") or data.get("stream") or f"status code {code}").strip()


# --------------------------------------------------------------------------
# scrcpy recorder
# --------------------------------------------------------------------------
def detect_playback_flags():
    """scrcpy flags to record without playing the video or opening a window.

    Since scrcpy 2.5, --no-playback alone still opens a (black) window; --no-window
    disables it. Older versions only have --no-playback (2.1+) or --no-display."""
    out = subprocess.run(["scrcpy", "--help"], capture_output=True, text=True)
    text = (out.stdout or "") + (out.stderr or "")
    if "--no-window" in text:
        return ["--no-playback", "--no-window"]
    return ["--no-playback"] if "--no-playback" in text else ["--no-display"]


class Recorder:
    """One scrcpy recording of one device.

    Timing: scrcpy rebases the video so that t=0 is the *first frame it receives*, which can
    come well after scrcpy starts (a static screen produces no frames). To place test events
    on the video timeline, the recorder opens Settings right after connecting and presses
    Home MARKER_GAP_S after Settings is drawn. After the run it finds the Home screen change
    in the video with ffmpeg and calibrates t0 (the host time of video t=0) from it.
    Without ffmpeg, or if the change is not found, it falls back to the connection time.
    Event times are kept as raw time.monotonic() values and converted with [video_time].
    """

    READY_MARKERS = ("Recording started", "INFO: Device:")
    MARKER_GAP_S = 1.0

    def __init__(self, serial, path, playback_flags, extra_args):
        self.serial = serial
        self.path = Path(path)
        # --stay-awake: the screen must not turn off mid-run (scrcpy restores the setting on exit)
        self.cmd = ["scrcpy", "-s", serial, "--no-audio", "--stay-awake", *playback_flags,
                    f"--record={self.path}"] + list(extra_args)
        self.proc = None
        self.t0 = None              # host monotonic time of video t=0
        self.t0_source = None       # "connect" (fallback) or "markers"
        self.t_connect = None       # host monotonic time scrcpy reported the session up
        self.t_home = None          # host monotonic time the Home marker was pressed
        self.home_change_s = None   # video time of the Home marker's screen change
        self.t_stop = None
        self.stop_method = None     # "signal", "device" (server stopped on device) or "kill"
        self.finalized = False      # scrcpy reported "Recording complete"
        self.died_early = False     # scrcpy exited on its own before stop()
        self.log = []

    def start(self, timeout=20.0):
        kwargs = {}
        if os.name == "nt":
            kwargs["creationflags"] = subprocess.CREATE_NEW_PROCESS_GROUP
        self.proc = subprocess.Popen(
            self.cmd, stdin=subprocess.DEVNULL, stdout=subprocess.PIPE,
            stderr=subprocess.STDOUT, text=True, errors="replace", **kwargs)
        ready = threading.Event()

        def pump():
            # scrcpy's own log lines are block-buffered when piped (they may only show up at
            # exit), but the lines relayed from the device server arrive live, so either
            # marker is enough to know the session is up.
            for line in self.proc.stdout:
                self.log.append(line)
                if any(marker in line for marker in self.READY_MARKERS):
                    ready.set()
                if "Recording complete" in line:
                    self.finalized = True

        threading.Thread(target=pump, daemon=True).start()

        deadline = time.monotonic() + timeout
        while not ready.is_set():
            if self.proc.poll() is not None:
                raise RuntimeError(f"[{self.serial}] scrcpy exited early:\n" + "".join(self.log))
            if time.monotonic() > deadline:
                self.stop()
                raise RuntimeError(f"[{self.serial}] scrcpy did not connect in {timeout}s:\n" + "".join(self.log))
            time.sleep(0.05)

        self.t_connect = time.monotonic()
        self.t0, self.t0_source = self.t_connect, "connect"
        time.sleep(0.5)  # let the recorder open the file
        self._show_markers()

    def _show_markers(self):
        """Opens Settings, then presses Home at a known host time (self.t_home).

        `am start -W` returns once Settings is drawn, so on a slow device Home is never
        pressed while Settings is still opening. Home is the anchor: its screen change is
        found in the video afterwards (see _calibrate). The quiet time afterwards keeps the
        first test's screen changes clearly after it.
        """
        # Every call has a timeout: on a sleeping device these can block indefinitely, which
        # stalls the run before the first test. Without markers, _calibrate keeps the
        # connection time and the run carries on.
        try:
            adb(self.serial, "shell", "am", "start", "-W", "-a", "android.settings.SETTINGS", timeout=20)
        except subprocess.TimeoutExpired:
            print(f"[{self.serial}] WARNING: Settings did not open within 20 s (is the screen on?); "
                  "running without timing markers")
            return
        time.sleep(self.MARKER_GAP_S)  # Settings stays on screen at least this long
        try:
            adb(self.serial, "shell", "input", "keyevent", "KEYCODE_HOME", timeout=10)
        except subprocess.TimeoutExpired:
            print(f"[{self.serial}] WARNING: the Home key press did not return within 10 s; "
                  "running without timing markers")
            return
        # Taken once the key is injected, not before the call: the adb round trip would
        # otherwise make every clip start that much late.
        self.t_home = time.monotonic()
        time.sleep(2.0)

    def video_time(self, t_monotonic):
        """Converts a time.monotonic() value to seconds into the video."""
        return t_monotonic - self.t0

    def stop(self):
        if not self.proc:
            return
        if self.proc.poll() is not None:
            self.died_early = self.t_stop is None
            return
        # 1. Ask scrcpy to stop with a signal. On macOS, scrcpy 5.0 ignores signals while it
        # has a window open (--no-playback alone still opens one), so without --no-window the
        # 5 s wait would only delay every run: go straight to step 2.
        stopped = False
        if "--no-window" in self.cmd or sys.platform != "darwin":
            self.t_stop, self.stop_method = time.monotonic(), "signal"
            try:
                sig = signal.CTRL_BREAK_EVENT if os.name == "nt" else signal.SIGTERM
                self.proc.send_signal(sig)
                self.proc.wait(timeout=5)
                stopped = True
            except subprocess.TimeoutExpired:
                pass
        if not stopped:
            # 2. Stop the server on the device: scrcpy sees the stream end, finalizes the
            # file and exits.
            self.t_stop, self.stop_method = time.monotonic(), "device"
            try:
                adb(self.serial, "shell", "pkill", "-f", "com.genymobile.scrcpy.Server", timeout=10)
                self.proc.wait(timeout=10)
            except subprocess.TimeoutExpired:
                # 3. Last resort: the file may not be finalized (mkv usually stays playable).
                self.t_stop, self.stop_method = time.monotonic(), "kill"
                self.proc.kill()
                self.proc.wait()
        time.sleep(0.2)  # let the pump read the final log lines
        self._calibrate()

    def _calibrate(self):
        """Sets t0 from the Home marker's screen change in the video.

        The video starts with its first frame, somewhere between scrcpy connecting and
        Settings opening. So the Home change is at least MARKER_GAP_S into the video and at
        most (t_home - t_connect) into it; it is the last scene change in that window (the
        Settings window opening can fall inside it too, but comes before Home). The error is
        one-way: Home is drawn after t_home, so clips can run up to that render time late
        (~0.1-0.4 s).
        """
        if self.t_home is None:
            return
        changes = scene_changes(self.path, first_seconds=(self.t_home - self.t_connect) + 5)
        earliest = self.MARKER_GAP_S - 0.3
        latest = (self.t_home - self.t_connect) + 0.5
        candidates = [c for c in changes if earliest <= c <= latest]
        if not candidates:
            return
        self.home_change_s = candidates[-1]
        self.t0, self.t0_source = self.t_home - self.home_change_s, "markers"


# Seconds to keep recording after the last test ends. On an emulator the video ended ~0.5 s
# before the last test did when scrcpy was stopped immediately.
RECORD_TAIL_S = 2.0

# Dark Settings -> dark launcher on a Pixel 5 scores ~0.22; 0.15 catches it, while the
# status bar clock or cursor blinking stays below 0.05.
SCENE_THRESHOLD = 0.15


def scene_changes(path, first_seconds):
    """Video times (s) of large scene changes in the first seconds of a video."""
    if not shutil.which("ffmpeg") or not Path(path).exists():
        return []
    # setparams: some devices (a Pixel 5) tag the stream as YCgCo, which ffmpeg's filters
    # refuse to convert, so no frame is analysed. The scene score only needs the pixels.
    vf = f"setparams=colorspace=bt709,select='gt(scene,{SCENE_THRESHOLD})',showinfo"
    out = subprocess.run(["ffmpeg", "-t", str(first_seconds), "-i", str(path),
                          "-vf", vf, "-f", "null", "-"],
                         capture_output=True, text=True).stderr
    return [float(t) for t in re.findall(r"pts_time:([0-9.]+)", out)]


# --------------------------------------------------------------------------
# adb helpers
# --------------------------------------------------------------------------
def list_devices():
    out = subprocess.run(["adb", "devices"], capture_output=True, text=True, check=True).stdout
    serials = []
    for line in out.splitlines()[1:]:
        parts = line.split()
        if len(parts) == 2 and parts[1] == "device":
            serials.append(parts[0])
    return serials


def adb(serial, *args, **kwargs):
    return subprocess.run(["adb", "-s", serial, *args], capture_output=True, text=True, **kwargs)


def device_info(serial):
    """Model, manufacturer and Android version from getprop (read-only)."""
    try:
        out = adb(serial, "shell", "getprop", timeout=10).stdout
    except subprocess.TimeoutExpired:
        out = ""
    props = dict(re.findall(r"^\[([^\]]+)\]: \[([^\]]*)\]", out, re.M))
    avd = props.get("ro.boot.qemu.avd_name") or props.get("ro.kernel.qemu.avd_name", "")
    model = props.get("ro.product.model", "")
    return {
        "serial": serial,
        "manufacturer": props.get("ro.product.manufacturer", ""),
        "model": model,
        # Emulators report a generic model (sdk_gphone64_arm64); their AVD name is more useful.
        "name": avd.replace("_", " ") if avd else (model or serial),
        "android": props.get("ro.build.version.release", ""),
        "sdk": props.get("ro.build.version.sdk", ""),
        "emulator": bool(avd) or serial.startswith("emulator-"),
    }


def wake_device(serial, timeout=5.0):
    """Turns the screen on and dismisses a lock screen without a PIN. Returns False if the
    device is still not awake: on a sleeping screen the Home marker is ignored and UI tests
    can't run."""
    for cmd in (["input", "keyevent", "KEYCODE_WAKEUP"], ["wm", "dismiss-keyguard"]):
        try:
            adb(serial, "shell", *cmd, timeout=10)
        except subprocess.TimeoutExpired:
            pass
    deadline = time.monotonic() + timeout
    while time.monotonic() < deadline:
        try:
            out = adb(serial, "shell", "dumpsys", "power", timeout=10).stdout
        except subprocess.TimeoutExpired:
            out = ""
        state = re.search(r"mWakefulness=(\w+)", out)
        if not state or state.group(1) == "Awake":  # unknown format: assume it worked
            return True
        time.sleep(0.5)
    return False


def prepare_device(serial):
    """Wake the screen, dismiss keyguard (no PIN), disable animations. (The screen is
    woken on every run anyway; see wake_device.)"""
    adb(serial, "shell", "input", "keyevent", "KEYCODE_WAKEUP")
    adb(serial, "shell", "wm", "dismiss-keyguard")
    for key in ("window_animation_scale", "transition_animation_scale", "animator_duration_scale"):
        adb(serial, "shell", "settings", "put", "global", key, "0")


# --------------------------------------------------------------------------
# One device: record + run + collect events
# --------------------------------------------------------------------------
def run_on_device(serial, shard_index, shard_count, args, run_dir, playback_flags):
    dev_dir = run_dir / re.sub(r"[^A-Za-z0-9_.-]", "_", serial)
    dev_dir.mkdir(parents=True, exist_ok=True)
    video = dev_dir / "run.mkv"
    info = device_info(serial)
    (dev_dir / "device.json").write_text(json.dumps(info, indent=2), encoding="utf-8")

    # Always: a sleeping screen ignores the Home marker and UI tests can't run on it.
    if not wake_device(serial):
        print(f"[{serial}] WARNING: the screen is still off after waking it; unlock the device "
              "if it has a PIN or pattern")
    if args.prepare:
        prepare_device(serial)

    cmd = ["adb", "-s", serial, "shell", "am", "instrument", "-w", "-r"]
    if shard_count > 1:
        cmd += ["-e", "numShards", str(shard_count), "-e", "shardIndex", str(shard_index)]
    if args.test_class:
        cmd += ["-e", "class", args.test_class]
    for kv in args.extra:
        key, _, value = kv.partition("=")
        cmd += ["-e", key, value]
    cmd.append(args.instrument)

    scrcpy_args = list(args.scrcpy_arg)
    tunnel_host = os.environ.get("SCRCPY_TUNNEL_HOST")
    if tunnel_host:
        # In Docker the adb server runs on the host, so the tunnel to the scrcpy server
        # opens there too. One port per device, so parallel devices don't share a tunnel.
        # scrcpy only accepts an IPv4 address here, not a host name.
        tunnel_ip = socket.gethostbyname(tunnel_host)
        # (--no-window comes from detect_playback_flags: a container has no display.)
        scrcpy_args += [f"--tunnel-host={tunnel_ip}", f"--port={27183 + shard_index}"]
    recorder = Recorder(serial, video, playback_flags, scrcpy_args)
    events, current, run_errors = [], None, []
    parser = InstrumentationParser()
    raw_log = dev_dir / "instrumentation.log"

    recorder.start()
    print(f"[{serial}] recording started, running tests...")
    try:
        with open(raw_log, "w", encoding="utf-8") as log_file:
            proc = subprocess.Popen(cmd, stdout=subprocess.PIPE, stderr=subprocess.STDOUT, text=True)
            for line in proc.stdout:
                now = time.monotonic()  # converted to video time after the recorder stops
                log_file.write(line)
                result = parser.feed(line)
                if not result:
                    continue
                code, data = result["code"], result["data"]
                error = parser.run_error(code, data)
                if error:
                    run_errors.append(error)
                    continue
                name = f"{data.get('class', '?')}#{data.get('test', '?')}"
                if code == CODE_START:
                    current = {"test": name, "start": now}
                elif code in CODE_RESULTS:
                    if current is None or current["test"] != name:
                        current = {"test": name, "start": now}
                    current.update(end=now, status=CODE_RESULTS[code],
                                   stack=data.get("stack", ""))
                    events.append(current)
                    print(f"[{serial}] {CODE_RESULTS[code].upper():8} {name} "
                          f"({current['end'] - current['start']:.1f}s)")
                    current = None
            proc.wait()
        # A test that started but never reported a result = crash/hang
        if current is not None:
            current.update(end=time.monotonic(), status="crashed", stack="")
            events.append(current)
        # Failures of the run itself: the app process crashed, the runner was not found, ...
        if parser.result.get("shortMsg"):
            run_errors.append(parser.result["shortMsg"].strip())
        run_errors += parser.problems[:1]  # the first line says it; later ones repeat it
        if not events and not run_errors:
            run_errors.append("no tests ran: check --instrument and --class, and that the test "
                              "APK is installed")
        # Frames reach the file a few hundred ms after they are drawn, so stopping right away
        # would cut off the end of the last test. Keep recording a little longer.
        time.sleep(RECORD_TAIL_S)
    finally:
        recorder.stop()

    # Raw monotonic times -> seconds into the video, using the calibrated t0.
    for ev in events:
        ev["start"] = round(recorder.video_time(ev["start"]), 3)
        ev["end"] = round(recorder.video_time(ev["end"]), 3)

    recording = {
        "t0_source": recorder.t0_source,
        # Seconds between connecting and the first frame; large values mean the screen
        # was static at the start.
        "first_frame_after_connect_s": round(recorder.t0 - recorder.t_connect, 3),
        # Video time of the Home marker's screen change (null = not found, t0 = connect time).
        "home_marker_video_s": recorder.home_change_s,
        "stop_method": recorder.stop_method,
        "finalized": recorder.finalized,
        "scrcpy_died_early": recorder.died_early,
        # Why the run itself failed (null = it didn't); tests may be missing from events.json.
        "instrumentation_error": "\n".join(dict.fromkeys(run_errors)) or None,
    }
    print(f"[{serial}] recording: t0 from {recorder.t0_source}, stopped via {recorder.stop_method},"
          f" finalized={recorder.finalized}"
          + (", WARNING: scrcpy stopped before the tests finished" if recorder.died_early else ""))
    if recording["instrumentation_error"]:
        print(f"[{serial}] ERROR: instrumentation failed: {recording['instrumentation_error']}")
    (dev_dir / "recording.json").write_text(json.dumps(recording, indent=2), encoding="utf-8")
    (dev_dir / "events.json").write_text(json.dumps(events, indent=2), encoding="utf-8")
    return {"serial": serial, "info": info, "dir": dev_dir, "video": video, "events": events,
            "recording": recording}


# --------------------------------------------------------------------------
# Clips (the report itself is written by report.py)
# --------------------------------------------------------------------------
def add_clip_windows(events, pad):
    """Sets each event's clip_start/clip_end: the test plus up to `pad` seconds on each side,
    but at most half of the gap to the previous / next test, so clips never show (or
    overlap) a neighbouring test. Tests on a device usually run back to back (gap ~0 s),
    where a fixed padding would show parts of the neighbouring tests."""
    ordered = sorted(events, key=lambda e: e["start"])
    for i, ev in enumerate(ordered):
        lo = ev["start"] - pad
        hi = ev["end"] + pad
        if i > 0:
            lo = max(lo, min((ordered[i - 1]["end"] + ev["start"]) / 2, ev["start"]))
        if i + 1 < len(ordered):
            hi = min(hi, max((ev["end"] + ordered[i + 1]["start"]) / 2, ev["end"]))
        ev["clip_start"] = round(max(0.0, lo), 3)
        ev["clip_end"] = round(hi, 3)


# Clips are re-encoded at a constant frame rate. scrcpy's video has a variable one (a frame
# when the screen changes, and the last one repeated after 100 ms of no change) and no
# declared frame rate, only a 1 ms time base. ffmpeg passes that to x264 as 1000 fps, which
# at phone resolutions means H.264 level 6.2. Hardware decoders, such as Chrome's on macOS,
# then fail partway through the clip and the player freezes there. 60 fps keeps UI states
# that last only a few frames.
CLIP_FPS = 60


def stream_colorspace(video):
    """The video's color matrix tag, e.g. "bt709" or "ycgco" (None if unknown)."""
    if not shutil.which("ffprobe"):
        return None
    out = subprocess.run(["ffprobe", "-v", "error", "-select_streams", "v:0", "-show_entries",
                          "stream=color_space", "-of", "csv=p=0", str(video)],
                         capture_output=True, text=True).stdout.strip()
    return out or None


def cut_clip(video, start, end, out, colorspace=None):
    vf = f"fps={CLIP_FPS}"
    if colorspace == "ycgco":
        # Some devices (a Pixel 5) tag their stream as YCgCo; the pixels are ordinary
        # BT.709 YUV (see scene_changes). Tag the clip correctly so players show the
        # right colors.
        vf = "setparams=colorspace=bt709:color_trc=bt709:color_primaries=bt709," + vf
    cmd = ["ffmpeg", "-y", "-loglevel", "error", "-ss", f"{start:.3f}", "-i", str(video),
           "-t", f"{end - start:.3f}", "-an", "-vf", vf, "-c:v", "libx264", "-preset", "veryfast",
           "-crf", "28", "-pix_fmt", "yuv420p", "-movflags", "+faststart", str(out)]
    return subprocess.run(cmd, capture_output=True, text=True).returncode == 0


def default_jobs():
    """Parallel ffmpeg processes for cutting clips: half the CPU cores, since x264 already
    uses several threads per clip. Most clips are a few seconds long, so each ffmpeg spends
    much of its time starting up and seeking, and running several at once keeps the CPU busy."""
    return max(1, (os.cpu_count() or 2) // 2)


def clip_jobs(device_result, args):
    """The clips one device needs, as (device_result, event, output path, colorspace)."""
    for ev in device_result["events"]:
        ev["clip"] = None
    skipped_or_passed = ("passed", "ignored")
    wanted = [ev for ev in device_result["events"]
              if args.clips == "all" or (args.clips == "failed" and ev["status"] not in skipped_or_passed)]
    if not wanted or not shutil.which("ffmpeg") or not device_result["video"].exists():
        return []
    clips_dir = device_result["dir"] / "clips"
    clips_dir.mkdir(exist_ok=True)
    colorspace = stream_colorspace(device_result["video"])
    return [(device_result, ev, clips_dir / f"{safe_name(ev['test'])}.mp4", colorspace) for ev in wanted]


def make_clips(device_results, args):
    """Cuts the clips of every device in one pool of --jobs ffmpeg processes."""
    jobs = [job for dr in device_results for job in clip_jobs(dr, args)]
    if not jobs:
        return
    workers = max(1, min(args.jobs, len(jobs)))
    print(f"Cutting {len(jobs)} clips, {workers} at a time", flush=True)
    lock = threading.Lock()
    done = 0

    def cut(job):
        nonlocal done
        dr, ev, out, colorspace = job
        if cut_clip(dr["video"], ev["clip_start"], ev["clip_end"], out, colorspace):
            ev["clip"] = out
        with lock:
            done += 1
            # Re-encoding is slow under emulation (Docker on Apple Silicon), so show progress.
            print(f"[{dr['serial']}] cut clip {done}/{len(jobs)}: {ev['test']}", flush=True)

    with ThreadPoolExecutor(max_workers=workers) as pool:
        list(pool.map(cut, jobs))


def make_playable(video):
    """Copies run.mkv into run.mp4 without re-encoding, so browsers can play and seek the
    complete recording in the report. Returns the mp4 path, or the mkv if that fails."""
    mp4 = video.with_suffix(".mp4")
    if not shutil.which("ffmpeg") or not video.exists():
        return video
    cmd = ["ffmpeg", "-y", "-loglevel", "error", "-i", str(video), "-c", "copy", "-an",
           "-movflags", "+faststart", str(mp4)]
    return mp4 if subprocess.run(cmd, capture_output=True).returncode == 0 else video


def finish_run(run_dir, device_results, args, mode=""):
    """Clips, playable video and report for every device of a run."""
    for dr in device_results:
        add_clip_windows(dr["events"], args.pad)
    if args.clips != "none":
        make_clips(device_results, args)
    for dr in device_results:
        dr["playable"] = make_playable(dr["video"])
    return write_report(run_dir, device_results, mode)


# --------------------------------------------------------------------------
# Main
# --------------------------------------------------------------------------
def default_out():
    """recordings/ next to this script, shown relative to the current folder when possible
    (recorder/recordings from the repository root, recordings from inside recorder/)."""
    out = Path(__file__).resolve().parent / "recordings"
    try:
        rel = os.path.relpath(out)
    except ValueError:  # Windows: on another drive than the current folder
        return str(out)
    return str(out) if rel.startswith("..") else rel


def main():
    p = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    p.add_argument("--instrument",
                   help="<test-package>/<runner>, e.g. com.example.app.test/androidx.test.runner.AndroidJUnitRunner")
    p.add_argument("--serials", nargs="*", help="device serials (default: all connected)")
    p.add_argument("--out", default=default_out(),
                   help="output root directory (default: the recordings folder next to this script)")
    p.add_argument("--clips", choices=["failed", "all", "none"], default="failed")
    p.add_argument("--jobs", type=int, default=default_jobs(), metavar="N",
                   help="clips to cut in parallel (default: half the CPU cores, here %(default)s)")
    p.add_argument("--pad", type=float, default=1.0,
                   help="max seconds of padding around each clip; never extends into the previous/next test")
    p.add_argument("--class", dest="test_class", help="run only this class (or class#method)")
    p.add_argument("--extra", action="append", default=[], metavar="KEY=VALUE",
                   help="extra instrumentation argument, repeatable")
    p.add_argument("--shard", action="store_true",
                   help="split the suite across devices (numShards/shardIndex) instead of running "
                        "the full suite on every device (the default)")
    p.add_argument("--prepare", action="store_true", help="dismiss the lock screen and disable animations first (the screen is "
                        "woken on every run anyway)")
    p.add_argument("--scrcpy-arg", action="append", default=[], metavar="ARG",
                   help="extra scrcpy argument, repeatable, e.g. --scrcpy-arg=--max-size=1280")
    p.add_argument("--serve", nargs="?", const=True, metavar="RUN_DIR",
                   help="serve a run's report on localhost so Download links and video seeking "
                        "work. With RUN_DIR: serve that run (or the recordings folder, for the "
                        "overview of all runs). Without: serve after this run")
    p.add_argument("--report-only", metavar="RUN_DIR",
                   help="rebuild clips and report.html of an existing run, e.g. one stopped while "
                        "cutting clips. No devices needed. Combine with --serve to open it")
    args = p.parse_args()

    if args.report_only:
        run_dir = Path(args.report_only)
        device_results = load_run(run_dir) if run_dir.is_dir() else []
        if not device_results:
            sys.exit(f"ERROR: no device results (events.json) in {run_dir}")
        flat = finish_run(run_dir, device_results, args)
        write_run_meta(run_dir, finished=True)
        write_index(run_dir.parent)
        print(f"Report: {run_dir / 'report.html'} ({len(flat)} tests)")
        if args.serve:
            serve(run_dir)
        return
    if isinstance(args.serve, str):
        run_dir = Path(args.serve)
        is_run = run_dir.name.startswith("run-") or (run_dir / "run.json").exists()
        if (run_dir / "report.html").exists():
            serve(run_dir)
        elif is_run:
            sys.exit(f"ERROR: no report.html in {run_dir}. If the run stopped before the report "
                     f"was written, rebuild it with --report-only {run_dir}")
        else:
            # The recordings folder: the overview of all runs. It may still be empty (a fresh
            # viewer in Docker); runs show up on the page as they are recorded.
            run_dir.mkdir(parents=True, exist_ok=True)
            write_index(run_dir)
            serve(run_dir, page="index.html")
        return
    if not args.instrument:
        p.error("--instrument is required (unless using --serve RUN_DIR or --report-only RUN_DIR)")

    for tool in ("adb", "scrcpy"):
        if not shutil.which(tool):
            sys.exit(f"ERROR: '{tool}' not found on PATH")
    if args.clips != "none" and not shutil.which("ffmpeg"):
        print("WARNING: ffmpeg not found - clips will not be created (report links to full video)")

    serials = args.serials or list_devices()
    if not serials:
        sys.exit("ERROR: no devices connected (check `adb devices`)")
    print(f"Devices: {', '.join(serials)}")

    run_dir = Path(args.out) / datetime.now().strftime("run-%Y%m%d-%H%M%S")
    run_dir.mkdir(parents=True, exist_ok=True)
    playback_flags = detect_playback_flags()
    # Default: every device runs (and records) the full suite. --shard splits it instead.
    shard_count = len(serials) if args.shard else 1
    mode = "suite split across devices" if shard_count > 1 else "full suite on every device"
    write_run_meta(run_dir, mode)
    print(f"Mode: {'suite split into ' + str(shard_count) + ' shards' if shard_count > 1 else 'full suite on every device'}")

    with ThreadPoolExecutor(max_workers=len(serials)) as pool:
        futures = [pool.submit(run_on_device, s, i, shard_count, args, run_dir, playback_flags)
                   for i, s in enumerate(serials)]
        device_results = []
        for f in futures:
            try:
                device_results.append(f.result())
            except Exception as exc:  # keep other devices' results
                print(f"ERROR: {exc}")

    flat = finish_run(run_dir, device_results, args, mode)
    write_run_meta(run_dir, finished=True)
    write_index(run_dir.parent)

    bad = [r for r in flat if r["status"] in FAILED_STATUSES]
    broken = [dr["serial"] for dr in device_results if dr["recording"].get("instrumentation_error")]
    print(f"\nDone: {len(flat)} tests, {len(bad)} failed."
          + (f" Instrumentation failed on {', '.join(broken)}." if broken else ""))
    viewer = os.environ.get("VIEWER_URL", "").rstrip("/")
    if args.serve:
        serve(run_dir)  # prints the report and overview URLs
    elif viewer:  # Docker Compose: the viewer service already serves every run
        print(f"Report:   {viewer}/{run_dir.name}/report.html")
        print(f"All runs: {viewer}/index.html (start it with: docker compose up -d viewer)")
    else:
        print(f"Report:   {run_dir / 'report.html'}")
        print(f"All runs: python3 {sys.argv[0]} --serve {run_dir.parent}")
        print(f"To download clips from the report, serve it: python3 {sys.argv[0]} --serve {run_dir}")
    sys.exit(1 if bad or broken or len(device_results) < len(serials) else 0)


if __name__ == "__main__":
    main()
