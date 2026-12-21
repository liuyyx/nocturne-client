#!/usr/bin/env python3
"""Verify the existing 1.8.9-Forge installation and its 1.8 asset index."""
import hashlib
import json
import sys
from pathlib import Path

def sha1(path):
    return hashlib.sha1(path.read_bytes()).hexdigest()

def main():
    mc = Path(sys.argv[1] if len(sys.argv) > 1 else "~/.minecraft").expanduser().resolve()
    version = mc / "versions" / "1.8.9-Forge"
    meta = json.loads((version / "1.8.9-Forge.json").read_text())
    client = version / "1.8.9-Forge.jar"
    if not client.is_file():
        raise SystemExit(f"Missing client jar: {client}")
    libs = []
    for lib in meta["libraries"]:
        if lib.get("natives") is not None or "2.9.2-nightly" in lib["name"]:
            continue
        group, artifact, ver = lib["name"].split(":")[:3]
        rel = f"{group.replace('.', '/')}/{artifact}/{ver}/{artifact}-{ver}.jar"
        path = mc / "libraries" / rel
        if not path.is_file():
            raise SystemExit(f"Missing library: {path}")
        libs.append(path)
    natives = version / "natives-linux-x86_64"
    if not natives.is_dir() or not any(natives.iterdir()):
        raise SystemExit(f"Missing natives: {natives}")
    index = mc / "assets" / "indexes" / f"{meta['assetIndex']['id']}.json"
    if sha1(index) != meta["assetIndex"]["sha1"]:
        raise SystemExit(f"Asset index SHA-1 mismatch: {index}")
    objects = json.loads(index.read_text())["objects"]
    for name, obj in objects.items():
        path = mc / "assets" / "objects" / obj["hash"][:2] / obj["hash"]
        if not path.is_file() or path.stat().st_size != obj["size"] or sha1(path) != obj["hash"]:
            raise SystemExit(f"Asset mismatch: {name}")
    print(f"classpath entries: {len(libs) + 1}; natives: {len(list(natives.iterdir()))}; "
          f"assets: {len(objects)} verified")

if __name__ == "__main__":
    main()
