#!/usr/bin/env bash
# Installs the ToDoApp and its tests on every connected device, records the test run in
# Docker and opens the report.
#
#   ./run_tests.sh                     # full suite, a clip for every test
#   ./run_tests.sh --shard             # extra arguments go to the recorder
#   ./run_tests.sh --class com.ignitgroup.todoapp.tests.TaskListTest
#
# Needs adb and Docker on the host. The devices stay on the host: the container uses the
# host's adb server. Reports are served by the viewer service at http://127.0.0.1:8000.
set -euo pipefail

ROOT="$(cd "$(dirname "$0")" && pwd)"
COMPOSE=(docker compose -f "$ROOT/recorder/docker-compose.yml")
INSTRUMENT="com.ignitgroup.todoapp.test/com.ignitgroup.todoapp.HiltTestRunner"
VIEWER="http://127.0.0.1:8000"

step() { printf '\n==> %s\n' "$*"; }

# The same name the report uses: the AVD name for emulators, otherwise the model.
device_name() {
    local avd model
    avd=$(adb -s "$1" shell getprop ro.boot.qemu.avd_name </dev/null 2>/dev/null | tr -d '\r')
    [ -n "$avd" ] || avd=$(adb -s "$1" shell getprop ro.kernel.qemu.avd_name </dev/null 2>/dev/null | tr -d '\r')
    if [ -n "$avd" ]; then echo "${avd//_/ }"; return; fi
    model=$(adb -s "$1" shell getprop ro.product.model </dev/null 2>/dev/null | tr -d '\r')
    echo "${model:-unknown}"
}

open_url() {
    if command -v open >/dev/null; then open "$1"            # macOS
    elif command -v xdg-open >/dev/null; then xdg-open "$1"  # Linux
    else echo "Open $1"
    fi
}

step "Checking devices"
adb start-server >/dev/null
devices=$(adb devices | awk 'NR > 1 && $2 == "device" { print $1 }')
if [ -z "$devices" ]; then
    echo "ERROR: no devices connected (check adb devices)" >&2
    exit 1
fi
for serial in $devices; do
    echo "$serial - $(device_name "$serial")"
done

step "Installing the app and its tests"
(cd "$ROOT/ToDoApp" && ./gradlew :app:installDebug :app:installDebugAndroidTest)

step "Starting the viewer"
"${COMPOSE[@]}" up -d viewer

step "Recording the tests"
log=$(mktemp)
trap 'rm -f "$log"' EXIT
status=0
# -T: no TTY, so the output can be captured to find the report's URL.
"${COMPOSE[@]}" run --rm -T recorder \
    --instrument "$INSTRUMENT" \
    --prepare \
    --clips all \
    "$@" | tee "$log" || status=$?

report=$(sed -n 's/^Report: *\(http[^ ]*\).*/\1/p' "$log" | tail -n 1)
open_url "${report:-$VIEWER/index.html}"

# The recorder's exit code: non-zero when a test failed or a device's run broke.
exit "$status"
