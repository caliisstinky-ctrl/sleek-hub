#!/usr/bin/env python3
"""Sleek Hub crash-log inbox. POST /hub/api/crash (text/plain, <=64KB).
Appends to /opt/sleek/hub-crashes/crashes.log with timestamp; Muse reads
that file over SSH. No auth: body is capped, rate is trivial, content is
only ever read as text by Muse. GET returns count only."""
import os, datetime
from http.server import BaseHTTPRequestHandler, HTTPServer

DIR = "/opt/sleek/hub-crashes"
LOG = os.path.join(DIR, "crashes.log")

class H(BaseHTTPRequestHandler):
    def log_message(self, *a): pass
    def do_GET(self):
        n = 0
        try:
            with open(LOG, "rb") as f: n = f.read().count(b"\n=== CRASH ")
        except FileNotFoundError: pass
        body = ('{"crashes":%d}' % n).encode()
        self.send_response(200); self.send_header("Content-Type", "application/json")
        self.send_header("Content-Length", str(len(body))); self.end_headers()
        self.wfile.write(body)
    def do_POST(self):
        try:
            length = min(int(self.headers.get("Content-Length") or 0), 65536)
            data = self.rfile.read(length) if length > 0 else b""
            if not data:
                self.send_response(400); self.end_headers(); return
            os.makedirs(DIR, exist_ok=True)
            ts = datetime.datetime.now(datetime.timezone.utc).isoformat()
            with open(LOG, "ab") as f:
                f.write(("\n=== CRASH %s ua=%s ===\n" % (ts, self.headers.get("User-Agent", "?")[:120])).encode())
                f.write(data)
                if not data.endswith(b"\n"): f.write(b"\n")
                f.flush(); os.fsync(f.fileno())
            self.send_response(200); self.send_header("Content-Length", "2"); self.end_headers()
            self.wfile.write(b"ok")
        except Exception:
            try: self.send_response(500); self.end_headers()
            except Exception: pass

if __name__ == "__main__":
    HTTPServer(("127.0.0.1", 8093), H).serve_forever()
