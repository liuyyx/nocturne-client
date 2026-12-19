#!/usr/bin/env python3
"""Prepare launch classpath/natives from an installed Forge 1.14.4 cache."""
import hashlib
import json
import shutil
import sys
import zipfile
from pathlib import Path

VERSION = "1.16.4"
FORGE = "35.1.37"
# Forge 35.1.37 ships ModLauncher 8.0.9, which fails on JDK 8u514
# (ManifestEntryVerifier(Manifest) ctor removed); 8.1.3 uses reflection.
MODLAUNCHER_LIB = "cpw.mods:modlauncher:8.0.9"
MODLAUNCHER_OVERRIDE = "modlauncher-8.1.3.jar"
MODLAUNCHER_SHA1 = "6d0bfd78e025a87d43985e30907aa9ecbc51b2d6"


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
    root = Path(sys.argv[1] if len(sys.argv) > 1 else "~/.cache/nocturne-forge-1.16.4").expanduser().resolve()
    versions = root / "install" / "versions"
    base = json.loads((versions / VERSION / f"{VERSION}.json").read_text())
    child_id = f"{VERSION}-forge-{FORGE}"
    child = json.loads((versions / child_id / f"{child_id}.json").read_text())
    libs = root / "install" / "libraries"
    client = libs / "net" / "minecraft" / "client" / "1.16.4-20201102.104115" / "client-1.16.4-20201102.104115-srg.jar"
    forged = libs / "net" / "minecraftforge" / "forge" / "1.16.4-35.1.37" / "forge-1.16.4-35.1.37-client.jar"
    universal = libs / "net" / "minecraftforge" / "forge" / "1.16.4-35.1.37" / "forge-1.16.4-35.1.37-universal.jar"
    extra = libs / "net" / "minecraft" / "client" / "1.16.4-20201102.104115" / "client-1.16.4-20201102.104115-extra.jar"
    for path in (client, forged, universal, extra):
        if not path.is_file():
            raise SystemExit(f"Missing processed client jar: {path}")
    cp = [str(forged), str(client), str(extra), str(universal)]
    seen = set()
    for lib in child["libraries"] + base["libraries"]:
        if not allowed(lib):
            continue
        name = lib["name"]
        if name in seen:
            continue
        seen.add(name)
        artifact = lib.get("downloads", {}).get("artifact")
        if not artifact:
            continue
        if name == MODLAUNCHER_LIB:
            jar = root / MODLAUNCHER_OVERRIDE
            if not jar.is_file():
                raise SystemExit(f"Missing ModLauncher compatibility override: {jar}")
            verify(jar, MODLAUNCHER_SHA1)
        else:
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
        native = lib.get("natives", {}).get("linux")
        classifier = lib.get("downloads", {}).get("classifiers", {}).get(native) if native else None
        if not classifier:
            continue
        jar = libs / classifier["path"]
        if not jar.is_file():
            raise SystemExit(f"Missing natives: {jar}")
        verify(jar, classifier["sha1"])
        with zipfile.ZipFile(jar) as archive:
            for info in archive.infolist():
                if info.is_dir() or info.filename.startswith("META-INF/"):
                    continue
                target = natives_dir / info.filename
                target.parent.mkdir(parents=True, exist_ok=True)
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
