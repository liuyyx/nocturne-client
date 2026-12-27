#!/usr/bin/env python3
"""Nocturne R0 assembly manifest resolver.

Stdlib-only CLI for the single manually maintained probe/targets.json manifest.
All paths in the manifest and output are repo-relative unless noted.
"""
import argparse
import json
import re
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
DEFAULT_MANIFEST = Path(__file__).resolve().parent / "targets.json"

ALLOWED_STATUSES = ("ready", "product", "probe_only", "blocked", "inventory_only")
ALLOWED_MODULES = ("Hud", "World", "KillAura", "Scaffold", "Stealer", "InvManager")
ALLOWED_MODES = ("product", "probe")
ALLOWED_LOADERS = ("fabric", "forge")
TOKEN_PREFIXES = ("cache:", "mapped:", "runtime:")
KEY_RE = re.compile(r"^(fabric|forge):.+$")


class TargetError(Exception):
    pass


def _no_duplicate_keys(pairs):
    result = {}
    for key, value in pairs:
        if key in result:
            raise TargetError(f"duplicate provider/key: {key}")
        result[key] = value
    return result


def load_manifest(path=DEFAULT_MANIFEST):
    try:
        text = Path(path).read_text(encoding="utf8")
    except OSError as error:
        raise TargetError(f"cannot read manifest {path}: {error}")
    try:
        data = json.loads(text, object_pairs_hook=_no_duplicate_keys)
    except TargetError:
        raise
    except json.JSONDecodeError as error:
        raise TargetError(f"invalid JSON in {path}: {error}")
    if not isinstance(data, dict):
        raise TargetError("manifest root must be an object")
    return data


def _targets(data):
    targets = data.get("targets")
    if not isinstance(targets, dict) or not targets:
        raise TargetError("manifest requires non-empty targets object")
    return targets


def _groups(data):
    groups = data.get("source_groups")
    if not isinstance(groups, dict):
        raise TargetError("manifest requires source_groups object")
    for name, files in groups.items():
        if not isinstance(name, str) or not isinstance(files, list):
            raise TargetError(f"invalid source group: {name}")
        if any(not isinstance(item, str) for item in files):
            raise TargetError(f"invalid source group files: {name}")
        seen = set()
        for item in files:
            if item in seen:
                raise TargetError(f"source_groups.{name}: duplicate file: {item}")
            seen.add(item)
    return groups


def _norm(rel):
    return Path(rel).as_posix().lstrip("./")


def _file_exists(root, rel):
    try:
        return (Path(root) / rel).is_file()
    except OSError:
        return False


def _dir_exists(root, rel):
    try:
        return (Path(root) / rel).is_dir()
    except OSError:
        return False


def version_of(key):
    return key.split(":", 1)[1]


def jdk_bin(jdk):
    return f"/usr/lib/jvm/java-{jdk}-openjdk/bin"


def bindings_for(target):
    modules = target.get("modules") or []
    bindings_dir = target.get("bindings_dir")
    if not modules or not bindings_dir:
        return []
    loader = target.get("loader")
    suffix = "Bindings" if loader == "fabric" else "Overlay"
    return [f"{bindings_dir}/{module}{suffix}.java" for module in modules]


def source_list(target, data):
    groups = _groups(data)
    files = []
    if target.get("entry"):
        files.append(target["entry"])
    for group in target.get("source_groups") or []:
        if group not in groups:
            raise TargetError(f"unknown source group: {group}")
        files.extend(groups[group])
    files.extend(bindings_for(target))
    files.extend(target.get("extra_sources") or [])
    seen = set()
    for file in files:
        if file in seen:
            raise TargetError(f"duplicate source provider: {file}")
        seen.add(file)
    return sorted(files)


def _resolution_impl(target):
    resolution = target.get("resolution")
    if isinstance(resolution, dict):
        return resolution.get("implementation")
    return None


def _check_resolution(key, target, targets, errors):
    impl = _resolution_impl(target)
    if not isinstance(impl, str) or not impl:
        errors.append(f"{key}: resolution.implementation must name a target")
        return
    if impl not in targets:
        errors.append(f"{key}: unknown resolution target {impl}")
        return
    impl_target = targets[impl]
    if impl_target.get("loader") != target.get("loader"):
        errors.append(f"{key}: resolution crosses loader ({target.get('loader')} -> {impl_target.get('loader')})")
    if impl != key:
        impl_res = _resolution_impl(impl_target)
        if impl_res != impl:
            errors.append(
                f"{key}: alias chain/cycle rejected: {key} -> {impl} -> {impl_res}; "
                "resolution must point directly to an implementation root"
            )
        if target.get("status") in ("ready", "product", "probe_only"):
            for field in ("entry", "bindings_dir", "modules", "source_groups", "extra_sources"):
                if target.get(field) != impl_target.get(field):
                    errors.append(
                        f"{key}: alias field {field} differs from implementation {impl}; "
                        "aliases must repeat the implementation source wiring"
                    )
            target_mixins = (target.get("version_data") or {}).get("mixins")
            impl_mixins = (impl_target.get("version_data") or {}).get("mixins")
            if target_mixins != impl_mixins:
                errors.append(f"{key}: alias mixins differs from implementation {impl}")


def _check_version_data(key, target, root, errors, check_files):
    vd = target.get("version_data")
    if not isinstance(vd, dict):
        errors.append(f"{key}: version_data must be an object")
        return
    intermediary = vd.get("intermediary")
    mapped_jar = vd.get("mapped_jar")
    if intermediary is not None and not isinstance(intermediary, str):
        errors.append(f"{key}: version_data.intermediary must be string or null")
    if mapped_jar is not None and not isinstance(mapped_jar, str):
        errors.append(f"{key}: version_data.mapped_jar must be string or null")
    if isinstance(intermediary, str) and not isinstance(mapped_jar, str):
        errors.append(f"{key}: mapped_jar required when intermediary is present")
    if intermediary is None and isinstance(mapped_jar, str):
        errors.append(f"{key}: mapped_jar set without intermediary")
    for field in ("intermediary", "mixins", "adapter"):
        value = vd.get(field)
        if value is not None and not isinstance(value, str):
            errors.append(f"{key}: version_data.{field} must be string or null")
        elif check_files and isinstance(value, str) and not _file_exists(root, value):
            errors.append(f"{key}: missing version_data.{field} file: {value}")
    api = vd.get("fabric_api")
    if target.get("loader") == "fabric" and check_files:
        if not isinstance(api, dict):
            errors.append(f"{key}: Fabric target requires version_data.fabric_api")
        else:
            if api.get("mode") not in ("mods_glob", "extract"):
                errors.append(f"{key}: invalid fabric_api.mode: {api.get('mode')}")
            if not isinstance(api.get("modules"), list) or any(
                not isinstance(item, str) for item in api["modules"]
            ):
                errors.append(f"{key}: fabric_api.modules must be a string list")
    if check_files and isinstance(vd.get("adapter"), str):
        adapter = vd["adapter"]
        impl = _resolution_impl(target)
        impl_target = _targets_cache_get(target, impl)
        if impl_target is not None and _file_exists(root, adapter):
            actual = (Path(root) / adapter).read_text(encoding="utf8").strip()
            expected = Path(impl_target.get("version_dir", "")).name
            if target.get("loader") == "fabric" and actual != expected:
                errors.append(
                    f"{key}: adapter chain/mismatch: {adapter} contains {actual!r}, "
                    f"expected direct implementation {expected!r}"
                )
            elif target.get("loader") == "forge" and actual != expected:
                errors.append(
                    f"{key}: adapter chain/mismatch: {adapter} contains {actual!r}, "
                    f"expected direct implementation {expected!r}"
                )


_TARGETS_CTX = {}


def _targets_cache_get(target, impl):
    targets = _TARGETS_CTX.get("targets", {})
    return targets.get(impl)


def _check_target(key, target, data, root, errors, targets, check_files):
    _TARGETS_CTX["targets"] = targets
    if not isinstance(key, str) or not KEY_RE.match(key):
        errors.append(f"invalid target key: {key!r}")
        return
    if not isinstance(target, dict):
        errors.append(f"{key}: target must be an object")
        return
    required = (
        "loader", "version_dir", "resolution", "status", "entry", "bindings_dir",
        "modules", "source_groups", "extra_sources", "jdk", "release",
        "version_data", "modes", "requires", "cache_inputs", "real_device",
    )
    for field in required:
        if field not in target:
            errors.append(f"{key}: missing field {field}")
    loader = target.get("loader")
    if loader not in ALLOWED_LOADERS:
        errors.append(f"{key}: invalid loader {loader!r}")
    elif key.split(":", 1)[0] != loader:
        errors.append(f"{key}: loader {loader!r} does not match target prefix")
    version_dir = target.get("version_dir")
    if not isinstance(version_dir, str) or not version_dir:
        errors.append(f"{key}: version_dir must be a non-empty string")
    status = target.get("status")
    if status not in ALLOWED_STATUSES:
        errors.append(f"{key}: invalid status {status!r}; allowed: {', '.join(ALLOWED_STATUSES)}")
    modes = target.get("modes")
    if not isinstance(modes, list) or any(mode not in ALLOWED_MODES for mode in modes):
        errors.append(f"{key}: modes must be a subset of {ALLOWED_MODES}")
        modes = []
    modules = target.get("modules")
    if not isinstance(modules, list) or any(module not in ALLOWED_MODULES for module in modules):
        errors.append(f"{key}: modules must be a subset of {ALLOWED_MODULES}")
        modules = []
    if len(modules) != len(set(modules)):
        errors.append(f"{key}: duplicate module provider in modules")
    groups = target.get("source_groups")
    if not isinstance(groups, list) or any(not isinstance(group, str) for group in groups):
        errors.append(f"{key}: source_groups must be a string list")
        groups = []
    known_groups = _groups(data)
    seen_groups = set()
    for group in groups:
        if group in seen_groups:
            errors.append(f"{key}: duplicate source_group provider/name: {group}")
        seen_groups.add(group)
        if group not in known_groups:
            errors.append(f"{key}: unknown source group {group}")
    extra = target.get("extra_sources")
    if not isinstance(extra, list) or any(not isinstance(item, str) for item in extra):
        errors.append(f"{key}: extra_sources must be a string list")
        extra = []
    jdk = target.get("jdk")
    release = target.get("release")
    if not isinstance(jdk, int) or isinstance(jdk, bool) or jdk <= 0:
        errors.append(f"{key}: jdk must be a positive integer")
    if not isinstance(release, int) or isinstance(release, bool) or release <= 0:
        errors.append(f"{key}: release must be a positive integer")
    requires = target.get("requires")
    if not isinstance(requires, list) or any(not isinstance(item, str) for item in requires):
        errors.append(f"{key}: requires must be a string list")
        requires = []
    cache_inputs = target.get("cache_inputs")
    if not isinstance(cache_inputs, list) or any(not isinstance(item, str) for item in cache_inputs):
        errors.append(f"{key}: cache_inputs must be a string list")
    real_device = target.get("real_device")
    if not isinstance(real_device, dict):
        errors.append(f"{key}: real_device must be an object")
    else:
        if not isinstance(real_device.get("verified"), bool):
            errors.append(f"{key}: real_device.verified must be boolean")
        notes = real_device.get("notes")
        if not isinstance(notes, str) or not notes.strip():
            errors.append(f"{key}: real_device.notes must explain verification state")
        elif real_device.get("verified") is False and not notes.strip():
            errors.append(f"{key}: unverified target requires real_device.notes")
    reason = target.get("reason")
    if status in ("probe_only", "blocked", "inventory_only"):
        if not isinstance(reason, str) or not reason.strip():
            errors.append(f"{key}: status {status} requires non-empty reason")
    elif reason is not None and not isinstance(reason, str):
        errors.append(f"{key}: reason must be string or null")
    if status in ("ready", "product"):
        if not ("product" in modes and "probe" in modes):
            errors.append(f"{key}: ready/product modes must include product and probe")
        if not modules:
            errors.append(f"{key}: ready/product target requires at least one module")
    elif status == "probe_only":
        if "probe" not in modes or "product" in modes:
            errors.append(f"{key}: probe_only modes must include probe and exclude product")
    elif status in ("blocked", "inventory_only"):
        if modes:
            errors.append(f"{key}: {status} modes must be empty")
    _check_resolution(key, target, targets, errors)
    _check_version_data(
        key, target, root, errors,
        check_files and status in ("ready", "product", "probe_only"),
    )
    if not check_files:
        return
    if status in ("ready", "product", "probe_only"):
        if not isinstance(version_dir, str) or not _dir_exists(root, version_dir):
            errors.append(f"{key}: missing version_dir: {version_dir}")
        entry = target.get("entry")
        if not isinstance(entry, str) or not _file_exists(root, entry):
            errors.append(f"{key}: missing entry file: {entry}")
        bindings_dir = target.get("bindings_dir")
        if modules:
            if not isinstance(bindings_dir, str) or not _dir_exists(root, bindings_dir):
                errors.append(f"{key}: missing bindings_dir: {bindings_dir}")
            else:
                for binding in bindings_for(target):
                    if not _file_exists(root, binding):
                        errors.append(f"{key}: missing binding file: {binding}")
        try:
            target_sources = source_list(target, data)
        except TargetError as error:
            errors.append(f"{key}: {error}")
            target_sources = []
        for source in target_sources:
            if not _file_exists(root, source):
                errors.append(f"{key}: missing source file: {source}")
        for req in requires:
            if req.startswith(TOKEN_PREFIXES):
                continue
            if not _file_exists(root, req):
                errors.append(f"{key}: missing required file: {req}")
    else:
        # blocked/inventory_only may omit source files but still validate declared
        # group names and logical metadata above; existing declared files are not required.
        try:
            target_sources = source_list(target, data)
        except TargetError as error:
            errors.append(f"{key}: {error}")
            target_sources = []
        for source in target_sources:
            if isinstance(source, str) and not _file_exists(root, source):
                # Missing source is explicitly allowed for blocked/inventory.
                continue


def _check_duplicates(targets, errors):
    providers = {}
    impl_entries = {}
    for key, target in targets.items():
        if not isinstance(target, dict):
            continue
        version_dir = target.get("version_dir")
        if isinstance(version_dir, str):
            if version_dir in providers:
                errors.append(
                    f"duplicate provider version_dir {version_dir}: {providers[version_dir]} and {key}"
                )
            else:
                providers[version_dir] = key
        if _resolution_impl(target) == key:
            entry = target.get("entry")
            if isinstance(entry, str):
                if entry in impl_entries:
                    errors.append(
                        f"duplicate provider entry {entry}: {impl_entries[entry]} and {key}"
                    )
                else:
                    impl_entries[entry] = key


def validate_manifest(data, root=ROOT, only=None):
    errors = []
    root = Path(root)
    if "schema_version" not in data:
        errors.append("missing schema_version")
    if not isinstance(data.get("schema"), (dict, str)) or not data.get("schema"):
        errors.append("manifest requires self-contained schema description")
    try:
        targets = _targets(data)
        groups = _groups(data)
    except TargetError as error:
        return [str(error)]
    _check_duplicates(targets, errors)
    for name, files in groups.items():
        for rel in files:
            if not _file_exists(root, rel):
                errors.append(f"source_groups.{name}: missing file: {rel}")
    if only is not None:
        if only not in targets:
            return errors + [f"unknown target: {only}"]
        keys = [only]
    else:
        keys = sorted(targets)
    for key in keys:
        target = targets[key]
        _check_target(key, target, data, root, errors, targets, True)
        # Also validate the direct implementation's wiring when validating an alias.
        if isinstance(target, dict):
            impl = _resolution_impl(target)
            if impl != key and impl in targets:
                _check_resolution(key, target, targets, errors)
    # Deduplicate while preserving order.
    seen = set()
    result = []
    for error in errors:
        if error not in seen:
            seen.add(error)
            result.append(error)
    return result


def resolve_target(data, key, root=ROOT):
    targets = _targets(data)
    if key not in targets:
        raise TargetError(f"unknown target: {key}")
    target = targets[key]
    impl = _resolution_impl(target)
    if impl not in targets:
        raise TargetError(f"{key}: unknown resolution target {impl}")
    if impl != key and _resolution_impl(targets[impl]) != impl:
        raise TargetError(f"{key}: alias chain/cycle rejected")
    return {
        "target": key,
        "loader": target.get("loader"),
        "version": version_of(key),
        "version_dir": target.get("version_dir"),
        "status": target.get("status"),
        "resolution": target.get("resolution"),
        "implementation": impl,
        "entry": target.get("entry"),
        "bindings_dir": target.get("bindings_dir"),
        "bindings": bindings_for(target),
        "modules": target.get("modules") or [],
        "source_groups": target.get("source_groups") or [],
        "extra_sources": target.get("extra_sources") or [],
        "sources": source_list(target, data),
        "jdk": target.get("jdk"),
        "jdk_bin": jdk_bin(target.get("jdk")),
        "release": target.get("release"),
        "version_data": target.get("version_data"),
        "modes": target.get("modes") or [],
        "requires": target.get("requires") or [],
        "cache_inputs": target.get("cache_inputs") or [],
        "reason": target.get("reason"),
        "real_device": target.get("real_device"),
    }


def build_input(data, key, root=ROOT):
    resolved = resolve_target(data, key, root)
    if resolved["status"] not in ("ready", "product", "probe_only"):
        raise TargetError(f"{key}: status {resolved['status']} is not buildable")
    if not resolved["sources"]:
        raise TargetError(f"{key}: no sources to build")
    for source in resolved["sources"]:
        if not _file_exists(root, source):
            raise TargetError(f"{key}: missing source file: {source}")
    vd = resolved["version_data"] or {}
    resolved.update({
        "buildable": True,
        "mixins_config": vd.get("mixins"),
        "fabric_api": vd.get("fabric_api"),
        "intermediary": vd.get("intermediary"),
        "mapped_jar": vd.get("mapped_jar"),
    })
    return resolved


def _query_path(query, root):
    raw = Path(query)
    if raw.is_absolute():
        try:
            rel = raw.resolve().relative_to(Path(root).resolve())
            text = rel.as_posix()
        except ValueError:
            text = raw.as_posix()
    else:
        text = raw.as_posix()
    text = text.lstrip("./")
    if text == "":
        text = "."
    return text


def _target_inputs(key, target, data, root, targets):
    files = set()
    version_dir = target.get("version_dir")
    if isinstance(version_dir, str):
        path = Path(root) / version_dir
        if path.is_dir():
            for item in path.rglob("*"):
                if item.is_file():
                    files.add(item.relative_to(root).as_posix())
        else:
            files.add(_norm(version_dir))
    try:
        files.update(source_list(target, data))
    except TargetError:
        pass
    vd = target.get("version_data") or {}
    if isinstance(vd, dict):
        for field in ("intermediary", "mixins", "adapter"):
            value = vd.get(field)
            if isinstance(value, str):
                files.add(_norm(value))
    for req in target.get("requires") or []:
        if isinstance(req, str) and not req.startswith(TOKEN_PREFIXES):
            files.add(_norm(req))
    impl = _resolution_impl(target)
    if isinstance(impl, str) and impl in targets and impl != key:
        impl_target = targets[impl]
        try:
            files.update(source_list(impl_target, data))
        except TargetError:
            pass
        impl_vd = impl_target.get("version_data") or {}
        if isinstance(impl_vd.get("mixins"), str):
            files.add(_norm(impl_vd["mixins"]))
    return files


def affected_targets(data, query, root=ROOT):
    targets = _targets(data)
    q = _query_path(query, root)
    query_path = Path(root) / q
    is_dir = query_path.is_dir() or str(query).endswith("/") or q == "."
    result = []
    for key in sorted(targets):
        target = targets[key]
        if not isinstance(target, dict):
            continue
        files = _target_inputs(key, target, data, root, targets)
        matched = False
        for item in files:
            if q == ".":
                matched = True
                break
            if is_dir:
                if item == q or item.startswith(q.rstrip("/") + "/"):
                    matched = True
                    break
            elif item == q:
                matched = True
                break
        if matched:
            result.append(key)
    return result


def cmd_validate(data, root, target=None):
    errors = validate_manifest(data, root, target)
    if errors:
        for error in errors:
            print(error, file=sys.stderr)
        return 1
    count = 1 if target else len(_targets(data))
    print(f"valid: {count} target(s)")
    return 0


def cmd_resolve(data, root, target):
    errors = validate_manifest(data, root, target)
    if errors:
        for error in errors:
            print(error, file=sys.stderr)
        return 1
    print(json.dumps(resolve_target(data, target, root), ensure_ascii=False, indent=2, sort_keys=True))
    return 0


def cmd_list(data, root):
    errors = validate_manifest(data, root)
    if errors:
        for error in errors:
            print(error, file=sys.stderr)
        return 1
    rows = []
    for key in sorted(_targets(data)):
        target = _targets(data)[key]
        rows.append({
            "target": key,
            "loader": target.get("loader"),
            "version": version_of(key),
            "status": target.get("status"),
            "resolution": _resolution_impl(target),
            "real_device_verified": (target.get("real_device") or {}).get("verified"),
            "reason": target.get("reason"),
        })
    print(json.dumps({"count": len(rows), "targets": rows}, ensure_ascii=False, indent=2, sort_keys=True))
    return 0


def cmd_affected(data, root, query):
    errors = validate_manifest(data, root)
    if errors:
        for error in errors:
            print(error, file=sys.stderr)
        return 1
    print(json.dumps(affected_targets(data, query, root), ensure_ascii=False, indent=2))
    return 0


def cmd_build_input(data, root, target):
    errors = validate_manifest(data, root, target)
    if errors:
        for error in errors:
            print(error, file=sys.stderr)
        return 1
    print(json.dumps(build_input(data, target, root), ensure_ascii=False, indent=2, sort_keys=True))
    return 0


def _strip_manifest(argv):
    manifest = DEFAULT_MANIFEST
    cleaned = []
    index = 0
    while index < len(argv):
        arg = argv[index]
        if arg == "--manifest":
            if index + 1 >= len(argv):
                raise TargetError("--manifest requires a path")
            manifest = Path(argv[index + 1])
            index += 2
        elif arg.startswith("--manifest="):
            manifest = Path(arg.split("=", 1)[1])
            index += 1
        else:
            cleaned.append(arg)
            index += 1
    return manifest, cleaned


def main(argv=None):
    argv = list(sys.argv[1:] if argv is None else argv)
    try:
        manifest, cleaned = _strip_manifest(argv)
    except TargetError as error:
        print(error, file=sys.stderr)
        return 2
    parser = argparse.ArgumentParser(description="Nocturne R0 target manifest resolver")
    parser.add_argument("--manifest", default=str(manifest), help=argparse.SUPPRESS)
    sub = parser.add_subparsers(dest="command", required=True)
    p_validate = sub.add_parser("validate", help="validate all or one target")
    p_validate.add_argument("target", nargs="?")
    p_validate.add_argument("--all", action="store_true")
    p_resolve = sub.add_parser("resolve", help="resolve a target to final build inputs")
    p_resolve.add_argument("target")
    sub.add_parser("list", help="list targets")
    p_affected = sub.add_parser("affected", help="list targets affected by a path")
    p_affected.add_argument("path")
    p_build = sub.add_parser("build-input", help="emit build input JSON for a target")
    p_build.add_argument("target")
    args = parser.parse_args(cleaned)
    try:
        data = load_manifest(manifest)
        if args.command == "validate":
            if args.all and args.target:
                print("validate accepts either --all or one target, not both", file=sys.stderr)
                return 2
            return cmd_validate(data, ROOT, None if args.all else args.target)
        if args.command == "resolve":
            return cmd_resolve(data, ROOT, args.target)
        if args.command == "list":
            return cmd_list(data, ROOT)
        if args.command == "affected":
            return cmd_affected(data, ROOT, args.path)
        if args.command == "build-input":
            return cmd_build_input(data, ROOT, args.target)
    except TargetError as error:
        print(error, file=sys.stderr)
        return 1
    return 2


if __name__ == "__main__":
    sys.exit(main())
