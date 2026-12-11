"""
report.py - writes report.html for a run and the data behind recordings/index.html.

Used by record_tests.py. Reads only the files a run leaves in recordings/ (events.json,
device.json, recording.json, run.json), so it needs no devices, adb or scrcpy. The pages
are built from templates/ next to this file.
"""
import html
import json
import re
import shutil
import string
import subprocess
import sys
from datetime import datetime
from pathlib import Path


def safe_name(text):
    return re.sub(r"[^A-Za-z0-9_.-]", "_", text)[:120]


def video_duration(path):
    if not shutil.which("ffprobe") or not Path(path).exists():
        return None
    out = subprocess.run(["ffprobe", "-v", "error", "-show_entries", "format=duration",
                          "-of", "csv=p=0", str(path)], capture_output=True, text=True).stdout
    try:
        return float(out.strip())
    except ValueError:
        return None


FAILED_STATUSES = ("failed", "error", "crashed")


# HTML, CSS and JS of the pages live in templates/ next to this script. Pages inline their
# CSS and JS when written, so a run folder stays self-contained when it is moved or zipped;
# common.css is shared by report.html and index.html.
TEMPLATES = Path(__file__).resolve().parent / "templates"


def _template(name):
    try:
        return (TEMPLATES / name).read_text(encoding="utf-8")
    except FileNotFoundError:
        sys.exit(f"ERROR: {TEMPLATES / name} not found; keep the templates/ folder next to the script")


def _render(template_name, **values):
    """Fills ${placeholders} in templates/<template_name>. Values are inserted as given, so
    escape them first."""
    return string.Template(_template(template_name)).substitute(values)


def _css(*names):
    return "\n".join(_template(n).strip() for n in names)


def _device_failed(dr):
    """A test failed, or the instrumentation run itself did."""
    return (any(ev["status"] in FAILED_STATUSES for ev in dr["events"])
            or bool(dr["recording"].get("instrumentation_error")))


def _counts(events):
    counts = {}
    for ev in events:
        counts[ev["status"]] = counts.get(ev["status"], 0) + 1
    order = ["passed", "failed", "error", "crashed", "ignored"]
    return sorted(counts.items(), key=lambda kv: order.index(kv[0]) if kv[0] in order else 99)


def _pills(events):
    return "".join(f'<span class="pill {html.escape(s)}">{n} {html.escape(s)}</span>'
                   for s, n in _counts(events))


def _device_meta(info):
    parts = []
    if info.get("manufacturer"):
        parts.append(info["manufacturer"] + (" emulator" if info.get("emulator") else ""))
    if info.get("model") and info.get("model") != info.get("name"):
        parts.append(info["model"])
    if info.get("android"):
        parts.append(f"Android {info['android']}" + (f" (API {info['sdk']})" if info.get("sdk") else ""))
    parts.append(info["serial"])
    return " · ".join(html.escape(p) for p in parts)


def _device_section(run_dir, dr):
    info, rec, dev_id = dr["info"], dr["recording"], "device-" + safe_name(dr["serial"])
    video_id = "video-" + safe_name(dr["serial"])
    playable = Path(dr.get("playable") or dr["video"])
    src = html.escape(str(playable.relative_to(run_dir)))
    raw = html.escape(str(Path(dr["video"]).relative_to(run_dir)))
    duration = video_duration(playable)

    calibration = ("Home marker at {:.2f} s".format(rec["home_marker_video_s"])
                   if rec.get("t0_source") == "markers" and rec.get("home_marker_video_s") is not None
                   else '<span class="warn">marker not found, using the connection time '
                        '(clips may be off by a second or more)</span>')
    stop = html.escape(str(rec.get("stop_method", "?")))
    if not rec.get("finalized"):
        stop += ' <span class="warn">(file not finalized)</span>'
    if rec.get("scrcpy_died_early"):
        stop += ' <span class="warn">(scrcpy stopped before the tests finished)</span>'
    downloads = f'<a href="{src}" download>{html.escape(playable.name)}</a>'
    if playable != Path(dr["video"]):
        downloads += f' · <a href="{raw}" download>{html.escape(Path(dr["video"]).name)}</a> (original)'

    error = rec.get("instrumentation_error")
    run_error = (f'<p class="warn run-error">Instrumentation failed, so tests may be missing: '
                 f"{html.escape(error)}</p>" if error else "")

    rows = []
    for ev in sorted(dr["events"], key=lambda e: e["start"]):
        cls, _, method = ev["test"].partition("#")
        status = ev["status"]
        title = f"{cls.rsplit('.', 1)[-1]}.{method}"
        actions = []
        if ev.get("clip"):
            clip = html.escape(str(Path(ev["clip"]).relative_to(run_dir)))
            clip_len = ev["clip_end"] - ev["clip_start"]
            actions.append(f'<a href="{clip}" data-clip data-title="{html.escape(title)}">Play</a>')
            # Saves the clip file instead of opening it.
            actions.append(f'<span><a href="{clip}" download>Download</a> '
                           f'<span class="muted">({clip_len:.1f} s)</span></span>')
        actions.append(
            f'<a href="{src}#t={ev["clip_start"]:.1f},{ev["clip_end"]:.1f}" data-seek '
            f'data-video="{video_id}" data-start="{ev["clip_start"]}" data-end="{ev["clip_end"]}">'
            "In recording</a>")
        stack = ev.get("stack", "").strip()
        # The trace opens in a dialog: inline, long lines made the table scroll sideways.
        details = (f'<button type="button" class="stack-btn" data-stack data-title="{html.escape(title)}">'
                   f"Stack trace</button><template>{html.escape(stack[:20000])}</template>"
                   if stack and status in FAILED_STATUSES else "")
        rows.append(
            f"<tr><td><div>{html.escape(method)}</div>"
            f'<div class="test-class">{html.escape(cls)}</div>{details}</td>'
            f'<td><span class="pill {html.escape(status)}">{html.escape(status)}</span></td>'
            f'<td class="num">{ev["end"] - ev["start"]:.1f} s</td>'
            f'<td class="num">{ev["clip_start"]:.1f}–{ev["clip_end"]:.1f} s</td>'
            f'<td class="actions">{"".join(actions)}</td></tr>')

    return _render(
        "device.html", dev_id=dev_id, video_id=video_id, name=html.escape(info["name"]),
        meta=_device_meta(info), pills=_pills(dr["events"]), run_error=run_error, src=src,
        length=f"{duration:.1f} s" if duration else "unknown", test_count=len(dr["events"]),
        calibration=calibration, stop=stop, downloads=downloads, rows="".join(rows))


def write_report(run_dir, device_results, mode=""):
    flat = []
    for dr in device_results:
        for ev in dr["events"]:
            flat.append({"device": dr["serial"], "model": dr["info"].get("name"),
                         "test": ev["test"], "status": ev["status"],
                         "start": ev["start"], "end": ev["end"],
                         "clip_start": ev["clip_start"], "clip_end": ev["clip_end"],
                         "clip": str(Path(ev["clip"]).relative_to(run_dir)) if ev.get("clip") else None})
    (run_dir / "results.json").write_text(json.dumps(flat, indent=2), encoding="utf-8")

    cards = []
    for dr in device_results:
        failed = _device_failed(dr)
        cards.append(
            f'<li><a class="device-card{" has-failures" if failed else ""}" '
            f'href="#device-{safe_name(dr["serial"])}">'
            f'<div class="device-name">{html.escape(dr["info"]["name"])}</div>'
            f'<div class="device-meta">{_device_meta(dr["info"])}</div>'
            f'<div class="counts">{_pills(dr["events"])}</div>'
            + ('<div class="warn">Instrumentation failed</div>'
               if dr["recording"].get("instrumentation_error") else "")
            + "</a></li>")
    all_events = [ev for dr in device_results for ev in dr["events"]]
    n_failed = sum(1 for ev in all_events if ev["status"] in FAILED_STATUSES)
    n_broken = sum(1 for dr in device_results if dr["recording"].get("instrumentation_error"))
    summary = (f"{len(device_results)} device{'s' if len(device_results) != 1 else ''} · "
               f"{len(all_events)} test results · "
               + (f'<span class="warn">{n_failed} failed</span>' if n_failed else "no failed tests")
               + (f' · <span class="warn">instrumentation failed on {n_broken} '
                  f"device{'s' if n_broken != 1 else ''}</span>" if n_broken else "")
               + (f" · {html.escape(mode)}" if mode else ""))

    page = _render(
        "report.html", run_name=html.escape(run_dir.name), run_dir=html.escape(str(run_dir)),
        css=_css("common.css", "report.css"), js=_template("report.js"), summary=summary,
        device_cards="".join(cards),
        device_sections="".join(_device_section(run_dir, dr) for dr in device_results))
    (run_dir / "report.html").write_text(page, encoding="utf-8")
    return flat


def load_run(run_dir):
    """Device results of a finished (or interrupted) run, read back from its files."""
    results = []
    for dev_dir in sorted(p for p in run_dir.iterdir() if (p / "events.json").exists()):
        def read(name, default):
            f = dev_dir / name
            return json.loads(f.read_text(encoding="utf-8")) if f.exists() else default
        serial = read("device.json", {}).get("serial", dev_dir.name)
        info = {"serial": serial, "name": serial, **read("device.json", {})}
        results.append({"serial": serial, "info": info, "dir": dev_dir, "video": dev_dir / "run.mkv",
                        "events": read("events.json", []), "recording": read("recording.json", {})})
    return results


def write_run_meta(run_dir, mode=None, finished=False):
    """run.json: start time (with timezone, so Docker's UTC clock shows correctly), mode
    and, once the report is written, the finish time."""
    f = run_dir / "run.json"
    if finished and not f.exists():
        return  # a run from before run.json existed: don't invent a start time
    meta = json.loads(f.read_text(encoding="utf-8")) if f.exists() else {}
    now = datetime.now().astimezone().isoformat(timespec="seconds")
    meta.setdefault("started", now)
    if mode:
        meta["mode"] = mode
    if finished:
        meta["finished"] = now
    f.write_text(json.dumps(meta, indent=2), encoding="utf-8")


def _run_summary(run_dir):
    """One run as plain data for runs.json."""
    meta_file = run_dir / "run.json"
    meta = json.loads(meta_file.read_text(encoding="utf-8")) if meta_file.exists() else {}
    if not meta.get("started"):  # older runs: the folder name is the start time (no timezone)
        m = re.fullmatch(r"run-(\d{8})-(\d{6})", run_dir.name)
        if m:
            meta["started"] = datetime.strptime("".join(m.groups()), "%Y%m%d%H%M%S").isoformat()
    devices = load_run(run_dir)
    has_report = (run_dir / "report.html").exists()
    durations = [max(e["end"] for e in dr["events"]) - min(e["start"] for e in dr["events"])
                 for dr in devices if dr["events"]]
    warnings = []
    for dr in devices:
        rec, name = dr["recording"], dr["info"]["name"]
        if rec.get("t0_source") == "connect":
            warnings.append(f"{name}: timing marker not found")
        if rec.get("scrcpy_died_early"):
            warnings.append(f"{name}: scrcpy stopped early")
        elif rec and not rec.get("finalized"):
            warnings.append(f"{name}: recording not finalized")
        if rec.get("instrumentation_error"):
            first_line = rec["instrumentation_error"].splitlines()[0]
            warnings.append(f"{name}: instrumentation failed ({first_line})")
    # run.json without "finished" and no report: the run is still going, or it was stopped.
    unfinished = (run_dir / "run.json").exists() and not meta.get("finished") and not has_report
    if unfinished:
        warnings.append("in progress, or stopped before it finished")
    elif not devices:
        warnings.append("no test results: the run stopped before any device finished")
    elif not has_report:
        warnings.append("no report: rebuild it with --report-only")
    counts = {}
    for dr in devices:
        for ev in dr["events"]:
            counts[ev["status"]] = counts.get(ev["status"], 0) + 1
    return {
        "name": run_dir.name,
        "started": meta.get("started"),
        "mode": meta.get("mode"),
        "report": f"{run_dir.name}/report.html" if has_report else None,
        "devices": [{"name": dr["info"]["name"], "failed": _device_failed(dr)}
                    for dr in devices],
        "counts": counts,
        "duration": round(max(durations), 1) if durations else None,
        "warnings": warnings,
        "_devices": devices,
    }


def runs_overview(root):
    """Everything the overview page shows, read from the recordings folder on each request."""
    runs = [_run_summary(d) for d in sorted(Path(root).glob("run-*"), reverse=True) if d.is_dir()]
    per_test = {}
    for r in runs:
        for dr in r.pop("_devices"):
            for ev in dr["events"]:
                if ev["status"] == "ignored":
                    continue
                t = per_test.setdefault(ev["test"], {"test": ev["test"], "runs": 0, "failed": 0, "where": {}})
                t["runs"] += 1
                if ev["status"] in FAILED_STATUSES:
                    t["failed"] += 1
                    t["where"][dr["info"]["name"]] = t["where"].get(dr["info"]["name"], 0) + 1
                    if "last_failed" not in t:  # runs are newest first: the first failure is the last
                        t["last_failed"] = {
                            "started": r["started"], "run": r["name"], "device": dr["info"]["name"],
                            # Straight to that device's recording and tests in the run's report.
                            "report": (f'{r["report"]}#device-{safe_name(dr["serial"])}'
                                       if r["report"] else None)}
    unstable = sorted((t for t in per_test.values() if t["failed"]),
                      key=lambda t: (-t["failed"] / t["runs"], t["test"]))
    return {"runs": runs, "unstable": unstable,
            "devices": len({d["name"] for r in runs for d in r["devices"]})}


def write_index(root):
    """recordings/index.html: a fixed page that loads runs.json from the server, which builds
    it from the recordings folder on every request. Written only when missing or outdated."""
    page = _render("index.html", css=_css("common.css", "index.css"), js=_template("index.js"))
    out = Path(root) / "index.html"
    if not out.exists() or out.read_text(encoding="utf-8") != page:
        out.write_text(page, encoding="utf-8")
    return out
