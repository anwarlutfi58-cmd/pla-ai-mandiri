#!/usr/bin/env python3
"""Dorong isi folder ini ke repo GitHub pla-ai-mandiri dalam satu commit.
Memakai token tersimpan custom.github-token (surrogate); token tidak
pernah terlihat dan tidak dicetak. Secret kunci PLA sudah terpasang di
repo dan tidak disentuh skrip ini."""
import base64
import json
import pathlib
import sys
import urllib.error
import urllib.request

sys.path.insert(0, "/opt/muse/skills/custom-connector-setup/bin")
from dynamic_credentials import add_surrogate_to_request

OWNER = "anwarlutfi58-cmd"
REPO = "pla-ai-mandiri"
ROOT = pathlib.Path(__file__).resolve().parent.parent
PESAN = sys.argv[1] if len(sys.argv) > 1 else "PLA v1: perluasan kemampuan menjawab pertanyaan"


class NoRedirect(urllib.request.HTTPRedirectHandler):
    def redirect_request(self, *args):
        raise RuntimeError("redirect refused")


def api(method, path, body=None):
    req = urllib.request.Request(
        f"https://api.github.com{path}",
        data=json.dumps(body).encode() if body is not None else None,
        method=method,
        headers={"Accept": "application/vnd.github+json",
                 "Content-Type": "application/json"})
    add_surrogate_to_request(req, "custom.github-token", allowed_hosts=["api.github.com"])
    opener = urllib.request.build_opener(NoRedirect())
    try:
        with opener.open(req, timeout=120) as resp:
            raw = resp.read()
            return resp.status, (json.loads(raw) if raw else {})
    except urllib.error.HTTPError as e:
        raw = e.read()
        try:
            return e.code, json.loads(raw)
        except Exception:
            return e.code, {"message": raw[:200].decode(errors="replace")}


def main():
    status, ref = api("GET", f"/repos/{OWNER}/{REPO}/git/ref/heads/main")
    if status != 200:
        print("gagal membaca main:", status, ref.get("message")); sys.exit(1)
    induk = ref["object"]["sha"]
    berkas = sorted(p for p in ROOT.rglob("*")
                    if p.is_file() and ".git" not in p.parts
                    and "__pycache__" not in p.parts)
    entri = []
    for p in berkas:
        rel = p.relative_to(ROOT).as_posix()
        status, blob = api("POST", f"/repos/{OWNER}/{REPO}/git/blobs", {
            "content": base64.b64encode(p.read_bytes()).decode(),
            "encoding": "base64"})
        if status not in (200, 201):
            print("gagal blob", rel, status, blob.get("message")); sys.exit(1)
        entri.append({"path": rel, "mode": "100644", "type": "blob", "sha": blob["sha"]})
    print(f"{len(entri)} berkas")
    status, tree = api("POST", f"/repos/{OWNER}/{REPO}/git/trees", {"tree": entri})
    if status not in (200, 201):
        print("gagal tree", status, tree.get("message")); sys.exit(1)
    status, commit = api("POST", f"/repos/{OWNER}/{REPO}/git/commits", {
        "message": PESAN, "tree": tree["sha"], "parents": [induk]})
    if status not in (200, 201):
        print("gagal commit", status, commit.get("message")); sys.exit(1)
    status, hasil = api("PATCH", f"/repos/{OWNER}/{REPO}/git/refs/heads/main",
                        {"sha": commit["sha"], "force": False})
    print("update main:", status, hasil.get("message", "ok"))
    if status != 200:
        sys.exit(1)
    print("commit:", commit["sha"][:12])


if __name__ == "__main__":
    main()
