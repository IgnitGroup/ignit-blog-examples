# Recorded Android tests on your own hardware

Runs Android UI tests on the phones and emulators connected to your machine, records every device with scrcpy, and cuts a video clip for each test, with an HTML report to watch them in.

| Folder | What it is |
|---|---|
| [`recorder/`](recorder/README.md) | The recording tool (Python): runs the tests, records the devices, cuts the clips, writes the reports. Optional Docker setup. |
| [`ToDoApp/`](ToDoApp/README.md) | A sample Jetpack Compose app with 39 instrumented UI tests to record. |

Quick start, from this folder:

```bash
(cd ToDoApp && ./gradlew :app:installDebug :app:installDebugAndroidTest)
python3 recorder/record_tests.py \
    --instrument com.ignitgroup.todoapp.test/com.ignitgroup.todoapp.HiltTestRunner --prepare
python3 recorder/record_tests.py --serve recorder/recordings
```

You need `adb`, `scrcpy`, `ffmpeg` and `ffprobe` on your PATH, and Python 3.8 or newer. See [`recorder/README.md`](recorder/README.md) for all options and the Docker setup.

With Docker, one script does all of it: installs the app and its tests on every connected device, records the run in a container with a clip for every test, and opens the report from the viewer at http://127.0.0.1:8000. Only `adb` and Docker are needed on the host. Extra arguments go to the recorder:

```bash
./run_tests.sh
./run_tests.sh --shard
```
