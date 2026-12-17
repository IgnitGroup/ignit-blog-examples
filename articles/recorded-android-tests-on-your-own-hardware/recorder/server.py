"""
server.py - serves the recordings folder on localhost for the report and overview pages.

Used by record_tests.py --serve. Answers byte-range requests (video seeking) and builds
runs.json (the overview's data) from the recordings folder on every request.
"""
import json
import os
import re
from pathlib import Path

from report import runs_overview, write_index


def serve(run_dir, port=8000, page="report.html"):
    """Serves run_dir on localhost with byte-range support. Browsers ignore the
    `download` attribute on file:// pages, and video seeking needs range requests,
    which Python's built-in http.server does not answer.

    A single run is served from its recordings folder, so the report's "All runs" link
    (../index.html) and the other runs stay reachable."""
    run_dir = Path(run_dir)
    if page == "report.html" and run_dir.parent.is_dir():
        write_index(run_dir.parent)
        page = f"{run_dir.name}/report.html"
        run_dir = run_dir.parent
    import http.server
    import webbrowser
    from functools import partial

    served_root = Path(run_dir)

    class RangeHandler(http.server.SimpleHTTPRequestHandler):
        def do_GET(self):
            if self.path.split("?", 1)[0] == "/runs.json":  # built on every request
                body = json.dumps(runs_overview(served_root)).encode("utf-8")
                self.send_response(200)
                self.send_header("Content-Type", "application/json")
                self.send_header("Cache-Control", "no-store")
                self.send_header("Content-Length", str(len(body)))
                self.end_headers()
                try:
                    self.wfile.write(body)
                except (BrokenPipeError, ConnectionResetError):
                    pass
                return
            super().do_GET()

        def send_head(self):
            self._remaining = None
            rng = re.fullmatch(r"bytes=(\d*)-(\d*)", self.headers.get("Range", ""))
            path = Path(self.translate_path(self.path))
            if not rng or not path.is_file():
                return super().send_head()
            size = path.stat().st_size
            if rng.group(1):
                start = int(rng.group(1))
                end = min(int(rng.group(2)), size - 1) if rng.group(2) else size - 1
            else:  # "bytes=-N": the last N bytes
                start, end = max(0, size - int(rng.group(2) or 0)), size - 1
            if start > end or start >= size:
                self.send_error(416)
                return None
            f = open(path, "rb")
            f.seek(start)
            self.send_response(206)
            self.send_header("Content-Type", self.guess_type(str(path)))
            self.send_header("Content-Range", f"bytes {start}-{end}/{size}")
            self.send_header("Content-Length", str(end - start + 1))
            self.end_headers()
            self._remaining = end - start + 1
            return f

        def copyfile(self, source, outputfile):
            # Browsers close video connections mid-transfer all the time (seeking, replacing
            # a range request, probing before a download). That is not an error.
            try:
                remaining = getattr(self, "_remaining", None)
                if remaining is None:
                    return super().copyfile(source, outputfile)
                while remaining > 0:
                    chunk = source.read(min(64 * 1024, remaining))
                    if not chunk:
                        break
                    outputfile.write(chunk)
                    remaining -= len(chunk)
            except (BrokenPipeError, ConnectionResetError):
                self.close_connection = True

        def end_headers(self):
            self.send_header("Accept-Ranges", "bytes")  # tells the browser it can seek
            super().end_headers()

        def log_message(self, *args):
            pass

    handler = partial(RangeHandler, directory=str(run_dir))
    # Localhost only by default. In Docker, SERVE_BIND=0.0.0.0 lets the published port reach
    # the server; docker-compose.yml publishes it on the host's localhost only.
    bind = os.environ.get("SERVE_BIND", "127.0.0.1")
    for p in (port, 0):  # fall back to any free port
        try:
            server = http.server.ThreadingHTTPServer((bind, p), handler)
            break
        except OSError:
            continue
    base = f"http://127.0.0.1:{server.server_address[1]}"
    url = f"{base}/{page}"
    print(f"Serving {run_dir} (Ctrl+C to stop)")
    if page != "index.html":
        print(f"  Report:   {url}")
    if (Path(run_dir) / "index.html").exists():
        print(f"  All runs: {base}/index.html")
    webbrowser.open(url)
    try:
        server.serve_forever()
    except KeyboardInterrupt:
        pass
    finally:
        server.server_close()
