#!/usr/bin/env python3
"""Preview or apply the sanitized legacy v1 NameTags sample to a v1 settings file."""
import argparse
import json
import math
import os
import sys
from pathlib import Path

SCALE_MIN = 50
SCALE_MAX = 200
DEFAULTS = {"names": True, "nameScale": 100}


def parse_target(text):
    tokens = text.split()
    if not tokens or tokens[0] != "1":
        version = tokens[0] if tokens else "empty"
        raise ValueError(f"Unsupported target configuration version: {version}")
    config = dict(DEFAULTS)
    seen = set()
    index = 1
    while index < len(tokens):
        key = tokens[index]
        if index + 1 >= len(tokens):
            raise ValueError(f"Missing value for {key}")
        value = tokens[index + 1]
        if key in seen:
            raise ValueError(f"Duplicate setting: {key}")
        seen.add(key)
        if key == "names":
            if value not in ("true", "false"):
                raise ValueError(f"Invalid names value: {value}")
            config["names"] = value == "true"
        elif key == "nameScale":
            if not value.isdigit():
                raise ValueError(f"Invalid nameScale value: {value}")
            number = int(value)
            if not SCALE_MIN <= number <= SCALE_MAX:
                raise ValueError(f"nameScale out of range: {value}")
            config["nameScale"] = number
        else:
            raise ValueError(f"Unknown setting ID: {key}")
        index += 2
    return config


def load_target(path):
    if not path.exists():
        return dict(DEFAULTS), False
    return parse_target(path.read_text()), True


def legacy_to_target(document):
    if not isinstance(document, dict):
        raise ValueError("Legacy sample must be a JSON object")
    version = document.get("version")
    if version != 1:
        raise ValueError(f"Unsupported legacy version: {version}")
    modules = document.get("modules")
    if not isinstance(modules, dict):
        raise ValueError("Missing modules object")
    module = modules.get("NameTags")
    if not isinstance(module, dict):
        raise ValueError("Missing modules.NameTags")
    enabled = module.get("enabled")
    if not isinstance(enabled, bool):
        raise ValueError("modules.NameTags.enabled must be boolean")
    values = module.get("values", {})
    if not isinstance(values, dict):
        raise ValueError("modules.NameTags.values must be an object")

    target = {"names": enabled}
    unmapped = []
    unrecognized = []
    recognized_keys = {"enabled", "bind", "values"}
    for key in module:
        if key not in recognized_keys:
            unrecognized.append(("modules.NameTags." + key, module[key]))
    if "bind" in module:
        unmapped.append(("modules.NameTags.bind", module["bind"], "no key-binding setting in P04"))
    for root in document:
        if root not in ("version", "modules"):
            unrecognized.append((root, document[root]))
    for name in modules:
        if name != "NameTags":
            unrecognized.append(("modules." + name, modules[name]))
    for key, value in values.items():
        path = "modules.NameTags.values." + key
        if key == "scale":
            if isinstance(value, bool) or not isinstance(value, (int, float)) or not math.isfinite(value):
                raise ValueError(f"{path} must be a finite number")
            if not 0.25 <= value <= 2.0:
                raise ValueError(f"{path} out of legacy range 0.25..2.0: {value}")
            percent = round(value * 100)
            clamped = min(SCALE_MAX, max(SCALE_MIN, percent))
            target["nameScale"] = clamped
            if clamped != percent:
                unmapped.append((path, value, f"converted {percent}% then clamped to {clamped}%"))
        elif key == "showOwn":
            unmapped.append((path, value, "no target setting"))
        else:
            unrecognized.append((path, value))
    return target, unmapped, unrecognized


def render_value(value):
    return str(value).lower() if isinstance(value, bool) else str(value)


def diff(before, after):
    lines = []
    for key in ("names", "nameScale"):
        if before[key] != after[key]:
            lines.append(f"{key}: {render_value(before[key])} -> {render_value(after[key])}")
    return lines


def render_text(config):
    return f"1\nnames {'true' if config['names'] else 'false'}\nnameScale {config['nameScale']}\n"


def run(legacy_path, state_dir, apply):
    document = json.loads(Path(legacy_path).read_text())
    target, unmapped, unrecognized = legacy_to_target(document)
    settings = Path(state_dir) / "settings"
    before, existed = load_target(settings)
    merged = dict(before)
    merged.update(target)
    changes = diff(before, merged)
    print("Preview" if not apply else "Apply")
    print("mapping: modules.NameTags.enabled -> names")
    print("mapping: modules.NameTags.values.scale -> nameScale (x100, 50..200)")
    for path, value, reason in unmapped:
        print(f"not migrated: {path}={value!r} ({reason})")
    for path, value in unrecognized:
        print(f"unrecognized: {path}={value!r}")
    for line in changes:
        print("change: " + line)
    if not changes:
        print("no changes")
    if apply and changes:
        temporary = settings.with_suffix(".new")
        temporary.write_text(render_text(merged))
        os.replace(temporary, settings)
        print(f"wrote {settings}")
    elif apply:
        print(f"unchanged {settings} (existed={existed})")
    return 0


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument("legacy", type=Path)
    parser.add_argument("state", type=Path)
    group = parser.add_mutually_exclusive_group()
    group.add_argument("--preview", action="store_true")
    group.add_argument("--apply", action="store_true")
    args = parser.parse_args()
    try:
        return run(args.legacy, args.state, args.apply)
    except (OSError, ValueError, json.JSONDecodeError) as error:
        print(f"error: {error}", file=sys.stderr)
        return 1


if __name__ == "__main__":
    sys.exit(main())
