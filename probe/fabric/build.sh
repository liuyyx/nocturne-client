#!/usr/bin/env bash
set -euo pipefail
# Java must decode non-ASCII source paths even in a clean shell.
# 空环境中也按 UTF-8 解析源码路径。
export LC_ALL=C.UTF-8
cache=$(realpath "$1")
version=$(basename "$cache")
src=$(dirname "$(realpath "$0")")
root=$(cd "$src/../.." && pwd)
work=$(mktemp -d)
trap 'rm -rf "$work"' EXIT
mkdir "$work/classes"
python3 -B "$src/../targets.py" build-input "fabric:$version" > "$work/target.json"
jdk=$(jq -r '.jdk_bin' "$work/target.json")
major=$(jq -r '.release' "$work/target.json")
cp=$(<"$cache/classpath")
api_mode=$(jq -r '.version_data.fabric_api.mode' "$work/target.json")
if [[ $api_mode == mods_glob ]]; then
    cp="$cache/mods/*:$cp"
    modules=$(jq -r '.version_data.fabric_api.modules | map("\"" + . + "\":\"*\"") | join(",")' "$work/target.json")
else
    modules=''
    while IFS= read -r module; do
        [[ -n $module ]] || continue
        entry=$(unzip -Z1 "$cache/fabric-api.jar" "META-INF/jars/$module-*.jar" 2>/dev/null || true)
        if [[ -n $entry ]]; then
            unzip -p "$cache/fabric-api.jar" "$entry" > "$work/$module.jar"
            cp="$work/$module.jar:$cp"
            if [[ -z $modules ]]; then
                modules="\"$module\":\"*\""
            else
                modules+=",\"$module\":\"*\""
            fi
        fi
    done < <(jq -r '.version_data.fabric_api.modules[]' "$work/target.json")
fi
mapped_jar=$(jq -r '.version_data.mapped_jar // empty' "$work/target.json")
if [[ -n $mapped_jar ]]; then
    # Use the game jar produced locally by Fabric Loader on the baseline run.
    mapped=${2:?Supply the baseline game directory}
    cp="$mapped/$mapped_jar:$cp"
fi
mapfile -t rel_sources < <(jq -r '.sources[]' "$work/target.json")
sources=()
for source in "${rel_sources[@]}"; do
    sources+=("$root/$source")
done
mixins=''
mixins_config=$(jq -r '.version_data.mixins // empty' "$work/target.json")
if [[ -n $mixins_config ]]; then
    cp "$root/$mixins_config" "$work/classes/nocturne.mixins.json"
    mixins='"mixins":["nocturne.mixins.json"],'
fi
depends="\"minecraft\":\"=$version\""
if [[ -n $modules ]]; then
    depends+=",$modules"
fi
cat > "$work/classes/fabric.mod.json" <<JSON
{"schemaVersion":1,"id":"nocturneprobe","version":"0.1.0","environment":"client",
$mixins"entrypoints":{"client":["nocturne.Host"]},"depends":{$depends}}
JSON
"$jdk/javac" --release "$major" -proc:none -d "$work/classes" -cp "$cp" "${sources[@]}"
"$jdk/jar" cf "$cache/probe.jar" -C "$work/classes" .
