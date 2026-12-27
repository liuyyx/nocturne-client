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
host_version=$(basename "$host_dir")
bindings_dir="$host_dir"
if [[ $host_version == 26.4 ]]; then
    bindings_dir="$src/26.3"
fi
host="$host_dir/Host.java"
overlay_source() {
    local name=$1
    case "$host_version:$name" in
        26.4:WorldOverlay|26.4:HudOverlay|26.4:KillAuraOverlay|26.4:ScaffoldOverlay|26.4:StealerOverlay|26.4:InvManagerOverlay)
            ;;
        1.14.4:WorldOverlay|1.14.4:HudOverlay|1.14.4:KillAuraOverlay|1.14.4:ScaffoldOverlay|1.14.4:StealerOverlay|1.14.4:InvManagerOverlay|1.15.2:WorldOverlay|1.15.2:HudOverlay|1.15.2:KillAuraOverlay|1.15.2:ScaffoldOverlay|1.15.2:StealerOverlay|1.15.2:InvManagerOverlay|1.16.5:WorldOverlay|1.16.5:HudOverlay|1.16.5:KillAuraOverlay|1.16.5:ScaffoldOverlay|1.16.5:StealerOverlay|1.16.5:InvManagerOverlay|1.18.1:WorldOverlay|1.18.1:HudOverlay|1.18.1:KillAuraOverlay|1.18.1:ScaffoldOverlay|1.18.1:StealerOverlay|1.18.1:InvManagerOverlay|1.19.2:WorldOverlay|1.19.2:HudOverlay|1.19.2:KillAuraOverlay|1.19.2:ScaffoldOverlay|1.19.2:StealerOverlay|1.19.2:InvManagerOverlay|1.19.4:WorldOverlay|1.19.4:HudOverlay|1.19.4:KillAuraOverlay|1.19.4:ScaffoldOverlay|1.19.4:StealerOverlay|1.19.4:InvManagerOverlay|1.20.6:WorldOverlay|26.3:HudOverlay|26.3:WorldOverlay)
            ;;
        *)
            if [[ -f $host_dir/$name.java ]]; then
                echo "$host_dir/$name.java"
            fi ;;
    esac
}
extra_src=()
hud_src=()
world_src=()
host_src=()
combat_src=()
scaffold_src=()
stealer_src=()
invmanager_src=()
hud_source=$(overlay_source HudOverlay)
if [[ -n $hud_source ]]; then
    extra_src+=("$hud_source")
fi
if [[ -n $hud_source || -f $bindings_dir/HudBindings.java ]]; then
    hud_src=("$src/../hud/ArrayListHud.java" "$src/../hud/HudLayout.java"
        "$src/../hud/InventoryHud.java" "$src/../hud/KeybindHud.java"
        "$src/../hud/KeystrokesHud.java" "$src/../hud/NotificationHud.java"
        "$src/../hud/PotionHud.java" "$src/../hud/TargetHud.java")
fi
world_source=$(overlay_source WorldOverlay)
if [[ -n $world_source ]]; then
    extra_src+=("$world_source")
fi
if [[ -n $world_source || -f $bindings_dir/WorldBindings.java ]]; then
    world_src=("$src/../world/Esp2D.java" "$src/../world/NameTagStyle.java"
        "$src/../world/Trajectory.java" "$src/../world/VisibleOres.java"
        "$src/../world/OreCatalog.java")
fi
if [[ -f $bindings_dir/WorldBindings.java || -f $bindings_dir/HudBindings.java || -f $bindings_dir/KillAuraBindings.java || -f $bindings_dir/ScaffoldBindings.java || -f $bindings_dir/StealerBindings.java || -f $bindings_dir/InvManagerBindings.java ]]; then
    host_src=("$src/../host/WorldCapabilities.java" "$src/../host/WorldPresenter.java"
        "$src/../host/HudCapabilities.java" "$src/../host/HudPresenter.java"
        "$src/../host/KillAuraCapabilities.java" "$src/../host/KillAuraPresenter.java"
        "$src/../host/ScaffoldCapabilities.java" "$src/../host/ScaffoldPresenter.java"
        "$src/../host/StealerCapabilities.java" "$src/../host/StealerPresenter.java"
        "$src/../host/InvManagerCapabilities.java" "$src/../host/InvManagerPresenter.java"
        "$src/../host/OverlayController.java" "$src/../host/OverlayKeyCodes.java"
        "$src/../host/OverlayFocusGuard.java")
fi
if [[ -f $bindings_dir/WorldBindings.java ]]; then
    extra_src+=("$bindings_dir/WorldBindings.java")
fi
if [[ -f $bindings_dir/HudBindings.java ]]; then
    extra_src+=("$bindings_dir/HudBindings.java")
fi
if [[ -f $bindings_dir/KillAuraBindings.java ]]; then
    extra_src+=("$bindings_dir/KillAuraBindings.java")
fi
killaura_source=$(overlay_source KillAuraOverlay)
if [[ $host_version == 1.20.6 || $host_version == 1.21.1 || $host_version == 1.21.11 || $host_version == 26.3 || $host_version == 26.4 ]]; then
    killaura_source=''
fi
if [[ -n $killaura_source ]]; then
    extra_src+=("$killaura_source")
fi
if [[ -n $killaura_source || -f $bindings_dir/KillAuraBindings.java ]]; then
    combat_src=("$src/../combat/KillAura.java")
fi
scaffold_source=$(overlay_source ScaffoldOverlay)
if [[ $host_version == 1.20.6 || $host_version == 1.21.1 || $host_version == 1.21.11 || $host_version == 26.3 || $host_version == 26.4 ]]; then
    scaffold_source=''
fi
if [[ -n $scaffold_source ]]; then
    extra_src+=("$scaffold_source")
fi
if [[ -n $scaffold_source || -f $bindings_dir/ScaffoldBindings.java ]]; then
    scaffold_src=("$src/../movement/Scaffold.java")
fi
if [[ -f $bindings_dir/ScaffoldBindings.java ]]; then
    extra_src+=("$bindings_dir/ScaffoldBindings.java")
fi
stealer_source=$(overlay_source StealerOverlay)
if [[ $host_version == 1.20.6 || $host_version == 1.21.1 || $host_version == 1.21.11 || $host_version == 26.3 || $host_version == 26.4 ]]; then
    stealer_source=''
fi
if [[ -n $stealer_source ]]; then
    extra_src+=("$stealer_source")
fi
if [[ -n $stealer_source || -f $bindings_dir/StealerBindings.java ]]; then
    stealer_src=("$src/../player/Stealer.java")
fi
if [[ -f $bindings_dir/StealerBindings.java ]]; then
    extra_src+=("$bindings_dir/StealerBindings.java")
fi
invmanager_source=$(overlay_source InvManagerOverlay)
if [[ $host_version == 1.20.6 || $host_version == 1.21.1 || $host_version == 1.21.11 || $host_version == 26.3 || $host_version == 26.4 ]]; then
    invmanager_source=''
fi
if [[ -n $invmanager_source ]]; then
    extra_src+=("$invmanager_source")
fi
if [[ -n $invmanager_source || -f $bindings_dir/InvManagerBindings.java ]]; then
    invmanager_src=("$src/../player/InvManager.java")
fi
if [[ -f $bindings_dir/InvManagerBindings.java ]]; then
    extra_src+=("$bindings_dir/InvManagerBindings.java")
fi
mixin_src=()
if [[ -f $host_dir/HudMixin.java ]]; then
    mixin_src=("$host_dir/HudMixin.java")
fi
"$jdk/javac" --release "$major" -proc:none -d "$work/classes" -cp "$cp" \
    "$src/../Markers.java" "$src/../ReferenceProjection.java" "$src/../FrameLog.java" \
    "$src/../OverlayKey.java" "$src/../config/CameraView.java" "$src/../forge189/Settings.java" \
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
