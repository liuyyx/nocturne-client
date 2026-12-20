#!/usr/bin/env python3
"""Prepare launch classpath/natives from an installed Forge 26.1.1 cache."""
import hashlib
import json
import shutil
import sys
import zipfile
from pathlib import Path

VERSION = "26.1.1"
FORGE = "63.0.2"


def allowed(lib):
    rules = lib.get("rules")
    if not rules:
        return True
    ok = False
    for rule in rules:
        os_name = rule.get("os", {}).get("name")
        if os_name is None or os_name == "linux":
            ok = rule.get("action") == "allow"
    return ok


def verify(path, sha1):
    digest = hashlib.sha1(path.read_bytes()).hexdigest()
    if digest != sha1:
        raise SystemExit(f"SHA-1 mismatch: {path} expected {sha1} got {digest}")


def main():
    root = Path(sys.argv[1] if len(sys.argv) > 1 else "~/.cache/nocturne-forge-26.1").expanduser().resolve()
    versions = root / "install" / "versions"
    base = json.loads((versions / VERSION / f"{VERSION}.json").read_text())
    child_id = f"{VERSION}-forge-{FORGE}"
    child = json.loads((versions / child_id / f"{child_id}.json").read_text())
    libs = root / "install" / "libraries"
    official = versions / VERSION / f"{VERSION}.jar"
    forged = libs / "net" / "minecraftforge" / "forge" / f"{VERSION}-{FORGE}" / f"forge-{VERSION}-{FORGE}-client.jar"
    universal = libs / "net" / "minecraftforge" / "forge" / f"{VERSION}-{FORGE}" / f"forge-{VERSION}-{FORGE}-universal.jar"
    for path in (official, forged, universal):
        if not path.is_file():
            raise SystemExit(f"Missing processed client jar: {path}")
    verify(official, base["downloads"]["client"]["sha1"])
    for lib in child["libraries"]:
        if lib["name"].split(":")[:2] == ["net.minecraftforge", "forge"]:
            artifact = lib.get("downloads", {}).get("artifact", {})
            if artifact.get("sha1"):
                verify(libs / artifact["path"], artifact["sha1"])
    # Forge 26.1 uses ForgeBootstrap 2.x: patched game jar plus all declared libraries on classpath.
    cp = [str(forged)]
    seen = set()
    for lib in child["libraries"] + base["libraries"]:
        if not allowed(lib):
            continue
        name = lib["name"]
        ga = ":".join(name.split(":")[:2])
        if ga in seen:
            continue
        seen.add(ga)
        if ":natives-" in name:
            continue
        artifact = lib.get("downloads", {}).get("artifact")
        if not artifact:
            continue
        jar = libs / artifact["path"]
        if not jar.is_file():
            raise SystemExit(f"Missing library: {jar}")
        verify(jar, artifact["sha1"])
        cp.append(str(jar))
    natives_dir = root / "natives"
    shutil.rmtree(natives_dir, ignore_errors=True)
    natives_dir.mkdir(parents=True)
    for lib in child["libraries"] + base["libraries"]:
        if not allowed(lib):
            continue
        classifier = None
        if lib["name"].endswith(":natives-linux"):
            classifier = lib.get("downloads", {}).get("artifact")
        if not classifier:
            continue
        jar = libs / classifier["path"]
        if not jar.is_file():
            raise SystemExit(f"Missing natives: {jar}")
        verify(jar, classifier["sha1"])
        with zipfile.ZipFile(jar) as archive:
            for info in archive.infolist():
                if info.is_dir() or not info.filename.endswith((".so", ".dll", ".dylib")):
                    continue
                target = natives_dir / Path(info.filename).name
                with archive.open(info) as src, target.open("wb") as dst:
                    shutil.copyfileobj(src, dst)
    assets_index = root / "assets" / "indexes" / f"{base['assetIndex']['id']}.json"
    if not assets_index.is_file():
        raise SystemExit(f"Missing asset index: {assets_index}")
    verify(assets_index, base["assetIndex"]["sha1"])
    objects = json.loads(assets_index.read_text())["objects"]
    checked = set()
    for name, obj in objects.items():
        hash_value = obj["hash"]
        if hash_value in checked:
            continue
        checked.add(hash_value)
        path = root / "assets" / "objects" / hash_value[:2] / hash_value
        if not path.is_file():
            raise SystemExit(f"Missing asset object: {name}")
        verify(path, hash_value)
    (root / "classpath").write_text(":".join(cp))
    print(f"classpath entries: {len(cp)}; natives: {len(list(natives_dir.iterdir()))}; assets: {len(objects)} verified ({len(checked)} unique)")


if __name__ == "__main__":
    main()
