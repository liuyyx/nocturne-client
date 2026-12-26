#!/usr/bin/env bash
set -euo pipefail
# Java must decode non-ASCII source paths even in a clean shell.
# 空环境中也按 UTF-8 解析源码路径。
export LC_ALL=C.UTF-8
cache=$(realpath "$1")
version=$(basename "$cache")
src=$(dirname "$(realpath "$0")")
major=$(jq -r .javaVersion.majorVersion "$cache/game.json")
jdk=/usr/lib/jvm/java-25-openjdk/bin
work=$(mktemp -d)
trap 'rm -rf "$work"' EXIT
mkdir "$work/classes"
cp=$(<"$cache/classpath")
if [[ $version == 1.16.5 ]]; then
    cp="$cache/mods/*:$cp"
    modules='"fabric-rendering-v1":"*","fabric-lifecycle-events-v1":"*"'
else
    modules=''
    for module in fabric-rendering-v1 fabric-lifecycle-events-v1 fabric-api-base; do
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
    done
fi
if [[ -f $src/$version/intermediary ]]; then
    # Use the game jar produced locally by Fabric Loader on the baseline run.
    mapped=${2:?Supply the baseline game directory}
    cp="$mapped/.fabric/remappedJars/minecraft-$version-0.20.1/client-intermediary.jar:$cp"
fi
host_dir="$src/$version"
if [[ -f $src/$version/adapter ]]; then
    host_dir="$src/$(<"$src/$version/adapter")"
fi
host="$host_dir/Host.java"
extra_src=()
hud_src=()
world_src=()
host_src=()
combat_src=()
scaffold_src=()
stealer_src=()
invmanager_src=()
if [[ -f $host_dir/HudOverlay.java ]]; then
    extra_src+=("$host_dir/HudOverlay.java")
    hud_src=("$src/../hud/ArrayListHud.java" "$src/../hud/HudLayout.java"
        "$src/../hud/InventoryHud.java" "$src/../hud/KeybindHud.java"
        "$src/../hud/KeystrokesHud.java" "$src/../hud/NotificationHud.java"
        "$src/../hud/PotionHud.java" "$src/../hud/TargetHud.java")
fi
if [[ -f $host_dir/WorldOverlay.java ]]; then
    extra_src+=("$host_dir/WorldOverlay.java")
fi
if [[ -f $host_dir/WorldOverlay.java || -f $host_dir/WorldBindings.java ]]; then
    world_src=("$src/../world/Esp2D.java" "$src/../world/NameTagStyle.java"
        "$src/../world/Trajectory.java" "$src/../world/VisibleOres.java"
        "$src/../world/OreCatalog.java")
fi
if [[ -f $host_dir/WorldBindings.java ]]; then
    extra_src+=("$host_dir/WorldBindings.java")
    host_src=("$src/../host/WorldCapabilities.java" "$src/../host/WorldPresenter.java")
fi
if [[ -f $host_dir/KillAuraOverlay.java ]]; then
    extra_src+=("$host_dir/KillAuraOverlay.java")
    combat_src=("$src/../combat/KillAura.java")
fi
if [[ -f $host_dir/ScaffoldOverlay.java ]]; then
    extra_src+=("$host_dir/ScaffoldOverlay.java")
    scaffold_src=("$src/../movement/Scaffold.java")
fi
if [[ -f $host_dir/StealerOverlay.java ]]; then
    extra_src+=("$host_dir/StealerOverlay.java")
    stealer_src=("$src/../player/Stealer.java")
fi
if [[ -f $host_dir/InvManagerOverlay.java ]]; then
    extra_src+=("$host_dir/InvManagerOverlay.java")
    invmanager_src=("$src/../player/InvManager.java")
fi
mixin_src=()
if [[ -f $host_dir/HudMixin.java ]]; then
    mixin_src=("$host_dir/HudMixin.java")
fi
"$jdk/javac" --release "$major" -proc:none -d "$work/classes" -cp "$cp" \
    "$src/../Markers.java" "$src/../ReferenceProjection.java" "$src/../FrameLog.java" \
    "$src/../config/CameraView.java" "$src/../forge189/Settings.java" \
    "$host" "${extra_src[@]}" "${hud_src[@]}" "${world_src[@]}" "${host_src[@]}" "${combat_src[@]}" "${scaffold_src[@]}" "${stealer_src[@]}" "${invmanager_src[@]}" "${mixin_src[@]}"
mixins=''
if [[ -f $host_dir/mixins.json ]]; then
    cp "$host_dir/mixins.json" "$work/classes/nocturne.mixins.json"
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
"$jdk/jar" cf "$cache/probe.jar" -C "$work/classes" .
