#!/usr/bin/env python3
"""Explicitly local, user-visible card signing pilot; no NextID token or PIN over HTTP."""
from http.server import BaseHTTPRequestHandler, HTTPServer
from pathlib import Path
from tempfile import TemporaryDirectory
import hashlib
import os
import re
import subprocess
import sys
from urllib.parse import unquote, urlsplit

LOCAL_ORIGIN = "http://nextlife.localhost"

def remote_origin(value):
    if not value:
        return None
    p = urlsplit(value)
    if (p.scheme != "https" or not p.hostname or "." not in p.hostname or p.hostname.endswith(".localhost")
            or p.username or p.password or p.path or p.query or p.fragment or p.netloc != p.netloc.lower()
            or value != f"https://{p.netloc}"):
        raise ValueError("NEXTAPPROVE_HTTPS_ORIGIN must be an exact HTTPS origin without a path")
    return value

REMOTE_ORIGIN = remote_origin(os.environ.get("NEXTAPPROVE_HTTPS_ORIGIN"))
PORT = 48761
ROOT = Path(__file__).resolve().parent

class Bridge(BaseHTTPRequestHandler):
    def log_message(self, *args):
        pass

    def allowed(self):
        origin = self.headers.get("Origin")
        if self.headers.get("Host") != f"127.0.0.1:{PORT}" or not origin:
            return False
        if origin == LOCAL_ORIGIN:
            return self.path in ("/v1/status","/v1/sign-sample","/v1/sign-frame")
        return origin == REMOTE_ORIGIN and self.path in ("/v1/status","/v1/sign-frame")

    def reply(self, status, body=b"", pdf=False):
        self.send_response(status)
        if self.allowed():
            self.send_header("Access-Control-Allow-Origin", self.headers.get("Origin"))
            self.send_header("Vary", "Origin")
        self.send_header("Cache-Control", "no-store")
        self.send_header("X-Content-Type-Options", "nosniff")
        self.send_header("Content-Type", "application/pdf" if pdf else "text/plain; charset=utf-8")
        self.send_header("Content-Length", str(len(body)))
        self.end_headers()
        if body:
            self.wfile.write(body)

    def do_GET(self):
        if not self.allowed() or self.path != "/v1/status":
            return self.reply(403)
        return self.reply(204)

    def do_OPTIONS(self):
        if not self.allowed() or self.headers.get("Access-Control-Request-Method") != "POST":
            return self.reply(403)
        self.send_response(204)
        self.send_header("Access-Control-Allow-Origin", self.headers.get("Origin"))
        self.send_header("Vary", "Origin")
        self.send_header("Access-Control-Allow-Methods", "POST")
        self.send_header("Access-Control-Allow-Headers", "content-type,x-nextapprove-pdf-sha256,x-nextapprove-seal-bytes,x-nextapprove-label,x-nextapprove-lang")
        self.send_header("Access-Control-Allow-Private-Network", "true")
        self.end_headers()

    def do_POST(self):
        if not self.allowed() or self.path=="/v1/status":
            return self.reply(403)
        frame = self.path == "/v1/sign-frame"
        digest = self.headers.get("X-NextApprove-PDF-SHA256", "")
        length = self.headers.get("Content-Length", "")
        seal_size = self.headers.get("X-NextApprove-Seal-Bytes", "0")
        encoded_label = self.headers.get("X-NextApprove-Label", "")
        lang = self.headers.get("X-NextApprove-Lang", "tr")
        if lang not in {"tr","en","de","ar","ku","es","ja","zh-CN","fr","ru"}:
            return self.reply(400)
        if (self.headers.get("Content-Type") not in ("application/pdf", "application/octet-stream")
                or self.headers.get("Transfer-Encoding") or not re.fullmatch(r"[a-f0-9]{64}", digest)
                or not re.fullmatch(r"[0-9]{1,7}", length) or not re.fullmatch(r"[0-9]{1,6}", seal_size)
                or len(encoded_label)>600 or not 0 <= int(seal_size) <= 524288
                or (frame and int(seal_size)!=0)
                or not 5 <= int(length)-int(seal_size) <= (9_000_000 if frame else 5_000_000)):
            return self.reply(400)
        try:
            label = unquote(encoded_label, errors="strict").strip()
        except UnicodeError:
            return self.reply(400)
        if len(label)>48 or any(not(c.isalnum() or c in " .,&()_-") for c in label):
            return self.reply(400)
        self.connection.settimeout(10)
        pdf = self.rfile.read(int(length)-int(seal_size))
        seal = self.rfile.read(int(seal_size))
        if len(seal)!=int(seal_size) or (seal and not seal.startswith(b"\x89PNG\r\n\x1a\n")):
            return self.reply(400)
        if not pdf.startswith(b"%PDF-") or hashlib.sha256(pdf).hexdigest() != digest:
            return self.reply(422)
        with TemporaryDirectory(prefix="nextapprove-card-") as tmp:
            directory = Path(tmp)
            config, original, signed = (directory / n for n in ("akis.cfg", "NextApprove-Test.pdf", "imzali.pdf"))
            config.write_text('name = NextApproveLocalCard\nlibrary = "/usr/local/lib/libakisp11.dylib"\n')
            original.write_bytes(pdf)
            custom = directory / "seal.png"
            if seal:
                custom.write_bytes(seal)
            target = ROOT / "target"
            cp = str(target / "nextapproval-device-0.1.0-SNAPSHOT.jar") + ":" + (target / "classpath.txt").read_text().strip()
            try:
                mode = "sign-frame" if frame else "sign-window"
                args = [] if frame else [label] + ([str(custom)] if seal else [])
                outcome = subprocess.run([sys.argv[1], "-Dapple.awt.application.name=NextApprove", "-Dnextapprove.language="+lang, "-cp", cp,
                    "org.hcc.nextapproval.device.LocalCardSigner", mode, str(config), str(original), str(signed)] + args,
                    stdout=subprocess.DEVNULL, stderr=subprocess.DEVNULL, timeout=180)
            except (OSError, subprocess.TimeoutExpired):
                return self.reply(504)
            if outcome.returncode != 0:
                return self.reply(422)
            if not signed.is_file():
                return self.reply(409)
            return self.reply(200, signed.read_bytes(), pdf=True)

if __name__ == "__main__":
    if len(sys.argv) != 2 or not Path(sys.argv[1]).is_file():
        sys.exit("Java yolu gerekli.")
    with HTTPServer(("127.0.0.1", PORT), Bridge) as server:
        server.serve_forever()
