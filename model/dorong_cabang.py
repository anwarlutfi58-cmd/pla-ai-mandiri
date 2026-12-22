#!/usr/bin/env python3
"""Dorong berkas tertentu saja ke cabang pengumpulan-mingguan.
Base tree cabang itu dipakai supaya pengumpulan lain tidak tertimpa.
Token tersimpan custom.github-token; tidak terlihat dan tidak dicetak."""
import base64, json, pathlib, sys, urllib.error, urllib.request
sys.path.insert(0, "/opt/muse/skills/custom-connector-setup/bin")
from dynamic_credentials import add_surrogate_to_request
OWNER, REPO, CABANG = "anwarlutfi58-cmd", "pla-ai-mandiri", "pengumpulan-mingguan"
ROOT = pathlib.Path(__file__).resolve().parent.parent
class NoRedirect(urllib.request.HTTPRedirectHandler):
    def redirect_request(self, *args): raise RuntimeError("redirect refused")
def api(method, path, body=None):
    req = urllib.request.Request(f"https://api.github.com{path}",
        data=json.dumps(body).encode() if body is not None else None,
        method=method, headers={"Accept": "application/vnd.github+json",
        "Content-Type": "application/json"})
    add_surrogate_to_request(req, "custom.github-token", allowed_hosts=["api.github.com"])
    try:
        with urllib.request.build_opener(NoRedirect()).open(req, timeout=120) as r:
            raw = r.read(); return r.status, (json.loads(raw) if raw else {})
    except urllib.error.HTTPError as e:
        raw = e.read()
        try: return e.code, json.loads(raw)
        except Exception: return e.code, {"message": raw[:200].decode(errors="replace")}
def main():
    berkas = sys.argv[2:]
    pesan = sys.argv[1] if len(sys.argv) > 1 else "Pengumpulan mingguan PLA v1"
    st, ref = api("GET", f"/repos/{OWNER}/{REPO}/git/ref/heads/{CABANG}")
    if st != 200: print("gagal membaca cabang:", st, ref.get("message")); sys.exit(1)
    induk = ref["object"]["sha"]
    st, commit = api("GET", f"/repos/{OWNER}/{REPO}/git/commits/{induk}")
    base_tree = commit["tree"]["sha"]
    entri = []
    for rel in berkas:
        p = ROOT / rel
        st, blob = api("POST", f"/repos/{OWNER}/{REPO}/git/blobs",
            {"content": base64.b64encode(p.read_bytes()).decode(), "encoding": "base64"})
        if st not in (200, 201): print("gagal blob", rel, st); sys.exit(1)
        entri.append({"path": rel, "mode": "100644", "type": "blob", "sha": blob["sha"]})
    st, tree = api("POST", f"/repos/{OWNER}/{REPO}/git/trees",
        {"base_tree": base_tree, "tree": entri})
    if st not in (200, 201): print("gagal tree", st, tree.get("message")); sys.exit(1)
    st, baru = api("POST", f"/repos/{OWNER}/{REPO}/git/commits",
        {"message": pesan, "tree": tree["sha"], "parents": [induk]})
    if st not in (200, 201): print("gagal commit", st, baru.get("message")); sys.exit(1)
    st, upd = api("PATCH", f"/repos/{OWNER}/{REPO}/git/refs/heads/{CABANG}",
        {"sha": baru["sha"]})
    print("cabang", CABANG, "commit", baru["sha"][:12], "update", st)
if __name__ == "__main__": main()
