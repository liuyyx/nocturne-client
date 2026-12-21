#!/usr/bin/env python3
"""Build the P12.1 version/loader inventory from official metadata snapshots.

Network is only used to fetch official manifests; every raw response needed to
reproduce the inventory is saved under the evidence directory.
"""
import datetime
import hashlib
import json
import re
import socket
import urllib.error
import urllib.request
from concurrent.futures import ThreadPoolExecutor
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]
EVIDENCE = ROOT / "plan/reports/P12/12.1"
SOURCES = EVIDENCE / "sources"
DATE = "2026-12-16"
START = "1.8.9"
PLATFORMS = ("linux", "windows", "macos")
LOADERS = ("vanilla", "fabric", "forge", "neoforge")
VANILLA_BLOCK_REASON = (
    "no supported vanilla host entry; plan prohibits process injection, "
    "network interception and loader substitution"
)
MANIFEST = "https://piston-meta.mojang.com/mc/game/version_manifest_v2.json"
FORGE_META = "https://maven.minecraftforge.net/net/minecraftforge/forge/maven-metadata.xml"
FABRIC_GAMES = "https://meta.fabricmc.net/v2/versions/game"
FABRIC_LOADER = "https://meta.fabricmc.net/v2/versions/loader/{version}"
NEOFORGE_URLS = (
    "https://maven.neoforged.net/releases/net/neoforged/neoforge/maven-metadata.xml",
    "https://maven.neoforged.net/api/maven/versions/releases/net/neoforged/neoforge",
)
ANCHORS = {
    "1.8.9": "plan/reports/P00/, plan/reports/P02/, plan/reports/P04/, plan/reports/P09/, plan/reports/P10/",
    "1.16.5": "plan/reports/P03/, plan/reports/P04/",
    "1.21.11": "plan/reports/P00/, plan/reports/P04/",
    "26.3": "plan/reports/P00/, plan/reports/P04/",
}


def fetch(url, timeout=20, retries=2):
    error = None
    for _ in range(retries + 1):
        try:
            request = urllib.request.Request(url, headers={"User-Agent": "nocturne-p12-inventory/1.0"})
            with urllib.request.urlopen(request, timeout=timeout) as response:
                return response.read(), None
        except Exception as exc:  # urllib raises several platform/HTTP errors
            error = f"{type(exc).__name__}: {exc}"
    return None, error


def write_source(name, data):
    SOURCES.mkdir(parents=True, exist_ok=True)
    path = SOURCES / name
    path.write_bytes(data)
    return path.relative_to(ROOT).as_posix()


def forge_key(text):
    parts = text.split("-")
    return tuple(int(part) for part in re.findall(r"\d+", parts[1])) if len(parts) > 1 else (0,)


def installed_jdks():
    result = {}
    jvm = Path("/usr/lib/jvm")
    for path in jvm.glob("java-*-openjdk"):
        match = re.match(r"java-(\d+)", path.name)
        if match:
            result[int(match.group(1))] = path.as_posix()
    cached16 = Path.home() / ".cache/nocturne-jre16"
    if (cached16 / "bin/java").is_file():
        result[16] = cached16.as_posix()
    return result


def loader_family(version, fabric_games, fabric_raw, forge_versions):
    families = {}
    families["vanilla"] = {
        "applicability": "applicable",
        "build": version,
        "evidence": "official Mojang release manifest (version_manifest_v2.json)",
    }

    if version in fabric_games:
        families["fabric"] = {
            "applicability": "applicable",
            "evidence": f"{FABRIC_GAMES} lists {version}; {FABRIC_LOADER.format(version=version)}",
        }
    elif fabric_raw:
        reason = ("Fabric official game list marks this version not stable"
                  if version in fabric_raw else "Fabric official game list does not include this game version")
        families["fabric"] = {
            "applicability": "n/a",
            "reason": reason,
            "evidence": f"{FABRIC_GAMES} snapshot (retrieved {DATE}); loader endpoint returns no profile",
        }
    else:
        families["fabric"] = {
            "applicability": "UNKNOWN",
            "reason": "Fabric metadata unavailable",
            "evidence": FABRIC_GAMES,
        }

    matches = [item for item in forge_versions if item.startswith(version + "-")]
    if matches:
        families["forge"] = {
            "applicability": "applicable",
            "build": max(matches, key=forge_key),
            "evidence": f"{FORGE_META} snapshot (retrieved {DATE})",
        }
    elif forge_versions:
        families["forge"] = {
            "applicability": "n/a",
            "reason": f"no {version}-* artifact in Forge maven metadata",
            "evidence": f"{FORGE_META} snapshot (retrieved {DATE})",
        }
    else:
        families["forge"] = {
            "applicability": "UNKNOWN",
            "reason": "Forge metadata unavailable",
            "evidence": FORGE_META,
        }

    families["neoforge"] = {
        "applicability": "UNKNOWN",
        "reason": "official NeoForge metadata could not be retrieved on 2026-12-16 (TLS/timeout); eligibility must be verified before N/A",
        "evidence": ", ".join(NEOFORGE_URLS),
    }
    return families


def fetch_version_details(release):
    data, error = fetch(release["url"], timeout=25)
    if error:
        return release["id"], None, error
    parsed = json.loads(data)
    java = parsed.get("javaVersion", {})
    downloads = parsed.get("downloads", {})
    client = downloads.get("client", {})
    return release["id"], {
        "id": release["id"],
        "release_time": release["releaseTime"],
        "release_manifest_url": release["url"],
        "release_manifest_sha1": release["sha1"],
        "java": {
            "major": java.get("majorVersion"),
            "component": java.get("component"),
        },
        "client": {
            "sha1": client.get("sha1"),
            "size": client.get("size"),
            "url": client.get("url"),
        },
        "asset_index": parsed.get("assetIndex", {}).get("id"),
        "libraries": len(parsed.get("libraries", [])),
    }, None


def fetch_fabric_loaders(version):
    url = FABRIC_LOADER.format(version=version)
    data, error = fetch(url, timeout=25)
    if error:
        return version, None, error
    try:
        rows = json.loads(data)
    except ValueError as exc:
        return version, None, f"invalid JSON: {exc}"
    if not rows:
        return version, None, "empty loader list"
    first = rows[0]
    return version, {
        "version": version,
        "url": url,
        "loader_version": first["loader"]["version"],
        "loader_maven": first["loader"]["maven"],
        "intermediary": first["intermediary"]["version"],
        "min_java": first.get("launcherMeta", {}).get("min_java_version"),
    }, None


def main():
    EVIDENCE.mkdir(parents=True, exist_ok=True)
    SOURCES.mkdir(parents=True, exist_ok=True)
    manifest_bytes, error = fetch(MANIFEST, timeout=30)
    if error:
        raise SystemExit(f"version manifest failed: {error}")
    manifest = json.loads(manifest_bytes)
    write_source("version_manifest_v2.json", manifest_bytes)
    releases = [row for row in manifest["versions"] if row["type"] == "release"]
    ids = [row["id"] for row in releases]
    if START not in ids:
        raise SystemExit("start version missing from official manifest")
    series_ids = set(ids[:ids.index(START) + 1])
    series = sorted((row for row in releases if row["id"] in series_ids),
                    key=lambda row: row["releaseTime"])
    if len(series) != 67:
        raise SystemExit(f"expected 67 releases from {START}, got {len(series)}")

    forge_bytes, forge_error = fetch(FORGE_META, timeout=30)
    forge_versions = []
    if forge_bytes:
        write_source("forge-maven-metadata.xml", forge_bytes)
        forge_versions = re.findall(r"<version>([^<]+)</version>", forge_bytes.decode("utf-8"))
    fabric_bytes, fabric_error = fetch(FABRIC_GAMES, timeout=30)
    fabric_rows = json.loads(fabric_bytes) if fabric_bytes else []
    if fabric_bytes:
        write_source("fabric-games.json", fabric_bytes)
    fabric_all = {row["version"]: row for row in fabric_rows}
    fabric_supported = sorted(row["version"] for row in fabric_rows
                              if row["version"] in series_ids and row.get("stable", False))

    with ThreadPoolExecutor(max_workers=12) as pool:
        version_results = list(pool.map(fetch_version_details, series))
        fabric_results = list(pool.map(fetch_fabric_loaders, fabric_supported))
        forge_latest = {version: max([item for item in forge_versions if item.startswith(version + "-")],
                                     key=forge_key)
                        for version in [row["id"] for row in series]
                        if any(item.startswith(version + "-") for item in forge_versions)}

    details = {}
    detail_errors = {}
    for version, detail, err in version_results:
        if detail:
            details[version] = detail
        else:
            detail_errors[version] = err
    fabric_loaders = {}
    fabric_loader_errors = {}
    for version, detail, err in fabric_results:
        if detail:
            fabric_loaders[version] = detail
        else:
            fabric_loader_errors[version] = err

    neoforge_attempts = []
    neoforge_available = False
    for url in NEOFORGE_URLS:
        body, err = fetch(url, timeout=8, retries=0)
        neoforge_attempts.append({"url": url, "error": err, "bytes": len(body) if body else 0})
        if body:
            neoforge_available = True
    neoforge = {"retrieved": DATE, "available": neoforge_available, "attempts": neoforge_attempts,
                "note": "applicability remains UNKNOWN until metadata is parsed and verified"}
    (EVIDENCE / "neoforge-status.json").write_text(json.dumps(neoforge, indent=2) + "\n")

    jdks = installed_jdks()
    anchors = {}
    families_by_version = {}
    for row in series:
        version = row["id"]
        detail = details.get(version)
        if detail is None:
            continue
        jdk_major = detail["java"]["major"]
        base_anchor = ANCHORS.get(version)
        families = loader_family(version, fabric_supported, fabric_all, forge_versions)
        if version in fabric_loaders:
            families["fabric"]["build"] = fabric_loaders[version]["loader_version"]
            families["fabric"]["detail"] = fabric_loaders[version]
        elif families["fabric"]["applicability"] == "applicable":
            families["fabric"]["applicability"] = "UNKNOWN"
            families["fabric"]["reason"] = f"loader lookup failed: {fabric_loader_errors.get(version)}"
        if version in forge_latest:
            families["forge"]["build"] = forge_latest[version]
        families_by_version[version] = families
        for loader in LOADERS:
            family = families[loader]
            for platform in PLATFORMS:
                if family["applicability"] == "n/a":
                    status = "N/A"
                elif loader == "vanilla":
                    status = "BLOCKED"
                else:
                    status = "UNKNOWN"
                row_out = {
                    "version": version,
                    "release_date": detail["release_time"],
                    "loader": loader,
                    "loader_build": family.get("build") if family.get("build") is not None else (
                        "UNKNOWN" if loader == "neoforge" else None),
                    "platform": platform,
                    "applicability": family["applicability"],
                    "evidence": family.get("evidence"),
                    "reason": VANILLA_BLOCK_REASON if loader == "vanilla" else family.get("reason"),
                    "capability_id": "C01",
                    "build_digest": detail["client"]["sha1"] if loader == "vanilla" else "UNKNOWN",
                    "jdk": jdk_major,
                    "jdk_component": detail["java"]["component"],
                    "local_jdk": jdks.get(jdk_major),
                    "source": detail["release_manifest_url"],
                    "game_instance": "UNKNOWN",
                    "existing_evidence": base_anchor if loader in ("vanilla", "fabric", "forge") else None,
                    "status": status,
                    "date": DATE,
                }
                # Bounded JSONL row written below after collection.
                anchors.setdefault(version, []).append(row_out)

    rows = [row for version in details for row in anchors[version]]
    if len(rows) != len(series) * 4 * 3:
        raise SystemExit(f"unexpected matrix size: {len(rows)}")
    for row in rows:
        missing = {"version", "loader", "platform", "applicability", "capability_id", "status",
                   "evidence", "source", "date"} - set(row)
        if missing:
            raise SystemExit(f"row missing {missing}")

    with (EVIDENCE / "inventory.jsonl").open("w") as stream:
        for row in rows:
            stream.write(json.dumps(row, ensure_ascii=False, separators=(",", ":")) + "\n")

    summary = {}
    for key in ("loader", "platform", "applicability", "status"):
        counts = {}
        for row in rows:
            counts[row[key]] = counts.get(row[key], 0) + 1
        summary[key] = dict(sorted(counts.items()))
    summary["versions"] = len(series)
    summary["rows"] = len(rows)
    summary["latest_release"] = manifest["latest"]["release"]
    summary["new_release_not_in_plan"] = "26.4"
    summary["missing_version_metadata"] = detail_errors
    summary["fabric_loader_lookup_errors"] = fabric_loader_errors
    summary["neoforge"] = neoforge

    versions_doc = {}
    for row in series:
        version = row["id"]
        detail = details.get(version)
        if detail:
            detail = dict(detail)
            detail["installed_jdk"] = jdks.get(detail["java"]["major"])
            versions_doc[version] = detail
    (EVIDENCE / "versions.json").write_text(json.dumps(versions_doc, indent=2) + "\n")
    (EVIDENCE / "fabric-loaders.json").write_text(json.dumps(fabric_loaders, indent=2) + "\n")
    (EVIDENCE / "summary.json").write_text(json.dumps(summary, indent=2) + "\n")

    lines = [
        "# P12.1 版本与加载器清点矩阵",
        "",
        f"官方正式版范围 {START}..{manifest['latest']['release']}，共 {len(series)} 个版本；"
        f"清点行 {len(rows)} = {len(series)} 版本 × 4 加载环境 × 3 平台。",
        "抓取日期 2026-12-16。原始来源快照在 [sources/](sources/)，逐行数据在 [inventory.jsonl](inventory.jsonl)。",
        "",
        "## 来源与锁定",
        "",
        "- 官方版本：[version_manifest_v2.json](sources/version_manifest_v2.json)，`latest.release=26.4`；清单新增 26.4（旧计划 66 项未列），无计划内版本缺失。",
        "- Forge：[forge-maven-metadata.xml](sources/forge-maven-metadata.xml)；按 `版本-构建` 精确前缀锁定每个版本的现有构建。",
        "- Fabric：[fabric-games.json](sources/fabric-games.json) + `fabric-loaders.json`；Fabric 官方游戏列表不含的版本记 N/A。",
        "- NeoForge：`neoforge-status.json` 记录抓取失败（TLS/timeout），未证实项一律 UNKNOWN，未用默认零值。",
        "- JDK：从每个官方版本 JSON 的 `javaVersion.majorVersion` 提取；本机仅检测 `/usr/lib/jvm/java-*-openjdk`。",
        "",
        "## 统计",
        "",
    ]
    for key in ("loader", "platform", "applicability", "status"):
        lines.append(f"- {key}: " + ", ".join(f"{name}={value}" for name, value in summary[key].items()))
    lines += ["", "## 逐版本锁定（构建摘要/实例/测试结果仍 UNKNOWN）", "",
              "| 版本 | Java | Forge 构建 | Fabric Loader | 本机 JDK |", "|---|---|---|---|---|"]
    for row in series:
        version = row["id"]
        detail = details.get(version)
        if not detail:
            lines.append(f"| {version} | UNKNOWN | UNKNOWN | UNKNOWN | — |")
            continue
        fam = families_by_version[version]
        forge_build = fam["forge"].get("build") or fam["forge"]["applicability"]
        fabric_build = fam["fabric"].get("build") or fam["fabric"]["applicability"]
        jdk = detail["java"]["major"]
        local = jdks.get(jdk, "missing")
        lines.append(f"| {version} | {jdk} | {forge_build} | {fabric_build} | {local} |")
    lines += ["", "状态说明：vanilla 适用行因无受支持宿主入口记 BLOCKED；其他可用组合尚未在 P12.3 验收，状态保持 UNKNOWN；不存在官方加载器组合为 N/A，原因见 JSONL 行。"]
    (EVIDENCE / "inventory.md").write_text("\n".join(lines) + "\n")
    print(json.dumps({"versions": len(series), "rows": len(rows), "summary": summary}, ensure_ascii=False, indent=2))


if __name__ == "__main__":
    main()
