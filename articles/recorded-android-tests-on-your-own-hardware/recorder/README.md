# Recorded Android tests on your own hardware

Runs Android instrumentation tests on the devices connected to your machine, records each device's screen with [scrcpy](https://github.com/Genymobile/scrcpy), cuts a video clip per test with ffmpeg and writes an HTML report. The sample app in [`../ToDoApp`](../ToDoApp/README.md) has 39 Compose UI tests to try it with.

The commands below run from this `recorder/` folder. From the repository root, use `python3 recorder/record_tests.py` and `docker compose -f recorder/docker-compose.yml`.

## Files

| File | What it does |
|---|---|
| `record_tests.py` | The command line tool: finds devices, wakes and prepares them, records with scrcpy, runs the tests with `am instrument`, finds the timing markers in the video and cuts clips. |
| `report.py` | Writes `report.html` and `results.json` for a run, and the data behind the overview page (`recordings/index.html`). Reads only saved files, so it needs no devices, adb or scrcpy. |
| `server.py` | `--serve`: a localhost server for the `recordings` folder. Answers byte-range requests so videos can seek and download links work, and builds `runs.json` for the overview on every request. |
| `templates/` | The pages' HTML, CSS and JS (see below). |
| `Dockerfile` | Optional image with adb, scrcpy and ffmpeg. Builds natively for the host (arm64 on Apple Silicon); the scrcpy client is compiled in a first stage. |
| `docker-compose.yml` | Two services: `recorder` runs tests against the host's adb server, `viewer` serves the reports in the background. Both mount `./recordings`, the scripts and the templates. |
| `.dockerignore` | Sends only the scripts and templates to the image build. |
| `ToDoApp/` | Sample Jetpack Compose app with the instrumented test suite. |

Keep `record_tests.py`, `report.py`, `server.py` and `templates/` in the same folder. The script imports the other two from its own folder, so it can be run from anywhere.

### Templates

| File | Used for |
|---|---|
| `common.css` | Colors (light and dark), layout, tables and status pills shared by both pages |
| `report.html`, `report.css`, `report.js` | A run's report: device list, recordings, clip player, stack trace dialog |
| `device.html` | One device's section in the report |
| `index.html`, `index.css`, `index.js` | The overview of all runs, loaded from `runs.json` and refreshed every 10 seconds |

Placeholders use Python's `string.Template` syntax (`${name}`). The CSS and JS are inlined when a report is written, so every run folder is self-contained and opens without the templates.

## Requirements

- Python 3.8 or newer (standard library only)
- `adb`, `scrcpy` (2.5 or newer, tested with 5.0), `ffmpeg` and `ffprobe` on your PATH
- Or Docker, which provides all of them

Tested on macOS, natively and in Docker (Debian Linux). It has a code path for Windows, but we haven't tested it there.

## Usage

Install the app and its tests on every connected device first. The script does not install anything:

```bash
(cd ../ToDoApp && ./gradlew :app:installDebug :app:installDebugAndroidTest)
```

Run the suite and record it:

```bash
python3 record_tests.py \
    --instrument com.ignitgroup.todoapp.test/com.ignitgroup.todoapp.HiltTestRunner \
    --prepare \
    --clips failed
```

| Option | Meaning |
|---|---|
| `--instrument PKG/RUNNER` | Test package and runner (required unless `--serve` or `--report-only`) |
| `--serials S1 S2` | Use only these devices (default: all connected) |
| `--shard` | Split the suite across devices instead of running all of it on each |
| `--class CLASS[#method]` | Run one class or test |
| `--clips failed\|all\|none` | Which tests get a clip |
| `--jobs N` | Clips cut in parallel, across all devices (default: half the CPU cores) |
| `--pad SECONDS` | Padding around clips; never runs into the neighbouring test |
| `--prepare` | Dismiss the lock screen and turn off animations (the screen is woken on every run anyway) |
| `--extra KEY=VALUE` | Extra instrumentation argument, e.g. `--extra package=com.ignitgroup.todoapp.tests` |
| `--scrcpy-arg ARG` | Extra scrcpy argument, e.g. `--scrcpy-arg=--max-size=1280` |
| `--serve [DIR]` | Serve the report on localhost: after this run, or for an existing run or the whole `recordings` folder |
| `--report-only DIR` | Rebuild the clips and report of an existing run without devices |

Browse every run with working downloads and video seeking:

```bash
python3 record_tests.py --serve recordings
```

## Output

Results land in `recordings/` next to the script (change it with `--out`):

```
recordings/
  index.html                # every run, plus tests that failed at least once
  run-<timestamp>/
    report.html
    results.json
    run.json                # start time, mode, finished
    <serial>/
      run.mkv               # one recording for the whole run
      run.mp4               # the same video, remuxed so browsers can play it
      device.json           # model, manufacturer, Android version
      events.json           # test start/end times on the video timeline
      recording.json        # how the recording went
      clips/                # one .mp4 per test
```

## Docker

The devices stay on the host; the container uses the host's adb server (`adb start-server`, or Android Studio's):

```bash
# Once: the viewer serves every run at http://127.0.0.1:8000/index.html in the background
docker compose up -d viewer

# Record a run; it shows up in the viewer
docker compose run --rm recorder \
    --instrument com.ignitgroup.todoapp.test/com.ignitgroup.todoapp.HiltTestRunner --prepare
```

Recordings are written to `recordings/` on the host, so they survive removed containers and Docker restarts. The viewer starts again by itself when Docker restarts (`restart: unless-stopped`); stop it with `docker compose stop viewer`. Run folders are named in your local time: the containers get the host's `/etc/localtime` (on Windows, remove that line from `docker-compose.yml`). The scripts and templates are mounted from this folder, so editing them doesn't need an image rebuild. Rebuild (`docker compose build`) after changing the `Dockerfile` or to bake new files into the image.
