#!/usr/bin/env python3
"""Dorong isi folder ini ke cabang pengumpulan-mingguan SAJA.

Hari pengumpulan biasa (aturan Lutfi 15-16 Desember 2026): build dan
rilis APK hanya pada paket mingguan. Workflow berjalan hanya pada main,
jadi mendorong cabang ini tidak memicu build dan tidak menerbitkan
Release. Skrip ini menolak cabang lain, terutama main.
Memakai token tersimpan custom.github-token (surrogate); token tidak
pernah terlihat dan tidak dicetak.
"""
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
CABANG = "pengumpulan-mingguan"
ROOT = pathlib.Path(__file__).resolve().parent.parent
PESAN = sys.argv[1] if len(sys.argv) > 1 else \
    "PLA v1: pengumpulan harian bank soal (tanpa build, paket mingguan)"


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
    add_surrogate_to_request(req, "custom.github-token",
                             allowed_hosts=["api.github.com"])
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
    assert CABANG != "main"
    # Induk: cabang pengumpulan bila sudah ada, kalau belum dari main.
    status, ref = api("GET", f"/repos/{OWNER}/{REPO}/git/ref/heads/{CABANG}")
    cabang_baru = status == 404
    if cabang_baru:
        status, ref = api("GET", f"/repos/{OWNER}/{REPO}/git/ref/heads/main")
    if status != 200:
        print("gagal membaca ref induk:", status, ref.get("message"))
        sys.exit(1)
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
            print("gagal blob", rel, status, blob.get("message"))
            sys.exit(1)
        entri.append({"path": rel, "mode": "100644", "type": "blob",
                      "sha": blob["sha"]})
    print(f"{len(entri)} berkas")
    status, tree = api("POST", f"/repos/{OWNER}/{REPO}/git/trees",
                       {"tree": entri})
    if status not in (200, 201):
        print("gagal tree", status, tree.get("message"))
        sys.exit(1)
    status, commit = api("POST", f"/repos/{OWNER}/{REPO}/git/commits", {
        "message": PESAN, "tree": tree["sha"], "parents": [induk]})
    if status not in (200, 201):
        print("gagal commit", status, commit.get("message"))
        sys.exit(1)
    if cabang_baru:
        status, hasil = api("POST", f"/repos/{OWNER}/{REPO}/git/refs", {
            "ref": f"refs/heads/{CABANG}", "sha": commit["sha"]})
    else:
        status, hasil = api(
            "PATCH", f"/repos/{OWNER}/{REPO}/git/refs/heads/{CABANG}",
            {"sha": commit["sha"], "force": False})
    print(f"update {CABANG}:", status, hasil.get("message", "ok"))
    if status not in (200, 201):
        sys.exit(1)
    print("commit:", commit["sha"][:12])


if __name__ == "__main__":
    main()
