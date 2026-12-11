# Runs record_tests.py with adb, scrcpy and ffmpeg. The devices stay on the host:
# the container talks to the host's adb server (see docker-compose.yml).
#
# Builds natively for the host's architecture (arm64 on Apple Silicon, amd64 elsewhere).
# scrcpy has no Linux arm64 release, so its client is compiled here, together with the
# official prebuilt scrcpy server. adb and ffmpeg come from Debian. Under amd64 emulation
# ffmpeg was ~20x slower at cutting clips.

ARG SCRCPY_VERSION=5.0

# --- Stage 1: compile the scrcpy client -------------------------------------------------
FROM debian:trixie-slim AS scrcpy-build
ARG SCRCPY_VERSION
ARG SCRCPY_SRC_SHA256=a431f6ed9e63629938464bbfe92b022d6dddf09d7e1d52758b3fc5b52d4c4b03
ARG SCRCPY_SERVER_SHA256=26cbc9ad0aced6c2282455bef4fb43462605c1f8758c74b4ab1dbf818c229daa

RUN apt-get update \
    && apt-get install -y --no-install-recommends \
        ca-certificates curl gcc libc6-dev pkg-config meson ninja-build \
        libsdl3-dev libavcodec-dev libavdevice-dev libavformat-dev libavutil-dev \
        libswresample-dev \
    && rm -rf /var/lib/apt/lists/*

WORKDIR /src
RUN curl -fsSL -o scrcpy.tar.gz \
        "https://github.com/Genymobile/scrcpy/archive/refs/tags/v${SCRCPY_VERSION}.tar.gz" \
    && echo "${SCRCPY_SRC_SHA256}  scrcpy.tar.gz" | sha256sum -c - \
    && tar -xzf scrcpy.tar.gz --strip-components=1 \
    && curl -fsSL -o /src/scrcpy-server \
        "https://github.com/Genymobile/scrcpy/releases/download/v${SCRCPY_VERSION}/scrcpy-server-v${SCRCPY_VERSION}" \
    && echo "${SCRCPY_SERVER_SHA256}  /src/scrcpy-server" | sha256sum -c -

# Recording only: no USB/HID, V4L2 or VA-API features needed. The server is the
# official prebuilt one (building it would need the Android SDK).
RUN meson setup build --buildtype=release --strip -Db_lto=true \
        -Dcompile_server=false -Dprebuilt_server=/src/scrcpy-server -Dportable=true \
        -Dusb=false -Dv4l2=false -Dvaapi=false \
    && ninja -C build \
    && mkdir /opt/scrcpy \
    && cp build/app/scrcpy /src/scrcpy-server /opt/scrcpy/

# --- Stage 2: runtime -------------------------------------------------------------------
FROM python:3.12-slim-trixie

RUN apt-get update \
    && apt-get install -y --no-install-recommends ffmpeg adb libsdl3-0 \
    && rm -rf /var/lib/apt/lists/*

COPY --from=scrcpy-build /opt/scrcpy /opt/scrcpy
# ADB: a portable scrcpy looks for adb next to itself unless told otherwise.
ENV PATH="/opt/scrcpy:${PATH}" \
    ADB=/usr/bin/adb \
    PYTHONUNBUFFERED=1

WORKDIR /app
COPY record_tests.py report.py server.py ./
COPY templates/ templates/

ENTRYPOINT ["python3", "record_tests.py"]
CMD ["--help"]
