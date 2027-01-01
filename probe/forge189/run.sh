#!/usr/bin/env bash
# Run only inside the isolated Niri desktop. Keep the game directory separate.
set -euo pipefail
src=$(dirname "$0")
python3 -B "$src/../targets.py" validate forge:1.8.9 >/dev/null
mc=${MC_ROOT:-$HOME/.minecraft}
version=$mc/versions/1.8.9-Forge
jdk=${JAVA8_HOME:-/usr/lib/jvm/java-8-openjdk}/bin
mode=${1:-}
rebuild=0
if [[ $mode == --product ]]; then
    shift
    for arg in "$@"; do
        if [[ $arg == --rebuild ]]; then
            rebuild=1
        fi
    done
fi
state=${NOCTURNE_STATE:-${NOCTURNE_GUI_STATE:-$HOME/.nocturne/state}}
[[ -r $version/1.8.9-Forge.json ]] || { echo "Set MC_ROOT to the offline .minecraft directory" >&2; exit 1; }
mapfile -t libs < <(jq -r '.libraries[] | select(.natives == null and (.name | contains("2.9.2-nightly") | not)) | .name | split(":") | "\(.[0]|gsub("\\.";"/"))/\(.[1])/\(.[2])/\(.[1])-\(.[2]).jar"' "$version/1.8.9-Forge.json")
cp=$version/1.8.9-Forge.jar
for lib in "${libs[@]}"; do
    [[ -f $mc/libraries/$lib ]] || { echo "Missing $lib" >&2; exit 1; }
    cp+=":$mc/libraries/$lib"
done
wrapper=()
if [[ ${NOCTURNE_SOFTWARE_GL:-0} == 1 ]]; then
    wrapper=(env LIBGL_ALWAYS_SOFTWARE=1)
else
    wrapper=(prime-run)
fi
if [[ $mode == --product ]]; then
    game=${NOCTURNE_GAME_DIR:-$HOME/.nocturne/game}
    mkdir -p "$game/mods" "$game/saves" "$state"
    game=$(cd "$game" && pwd)
    state=$(cd "$state" && pwd)
    export NOCTURNE_STATE="$state"
    jar="$game/mods/nocturne-probe.jar"
    needs_build=0
    if [[ $rebuild == 1 || ! -f $jar ]]; then
        needs_build=1
    elif [[ -n $(find "$src" "$src/../hud" "$src/../world" "$src/../combat" \
            "$src/../movement" "$src/../player" "$src/../config" "$src/../host" \
            -maxdepth 1 -type f -name '*.java' -newer "$jar" -print -quit) ]] \
            || [[ "$src/../Markers.java" -nt $jar \
            || "$src/../OverlayKey.java" -nt $jar \
            || "$src/../ReferenceProjection.java" -nt $jar \
            || "$src/../FrameLog.java" -nt $jar ]]; then
        needs_build=1
    fi
    if [[ $needs_build == 1 ]]; then
        build=$(mktemp -d "$game/mods/.probe-build.XXXXXX")
        trap 'rm -rf "$build"' EXIT
        mkdir -p "$build/classes"
        "$jdk/javac" -proc:none -cp "$cp" -d "$build/classes" \
          "$src/Probe.java" "$src/Settings.java" "$src/../OverlayKey.java" \
          "$src/HudOverlay.java" "$src/WorldOverlay.java" "$src/KillAuraOverlay.java" \
          "$src/ScaffoldOverlay.java" "$src/StealerOverlay.java" "$src/InvManagerOverlay.java" \
          "$src/InventoryBindings.java" "$src/WorldBindings.java" "$src/HudBindings.java" \
          "$src/ForgeModules.java" "$src/KillAuraBindings.java" \
          "$src/ScaffoldBindings.java" "$src/StealerBindings.java" "$src/InvManagerBindings.java" \
          "$src/../host/NameTagCapabilities.java" "$src/../host/NameTagPresenter.java" \
          "$src/../host/KillAuraCapabilities.java" "$src/../host/KillAuraPresenter.java" \
          "$src/../host/ScaffoldCapabilities.java" "$src/../host/ScaffoldPresenter.java" \
          "$src/../host/StealerCapabilities.java" "$src/../host/StealerPresenter.java" \
          "$src/../host/InvManagerCapabilities.java" "$src/../host/InvManagerPresenter.java" \
          "$src/../host/HudCapabilities.java" "$src/../host/HudPresenter.java" \
          "$src/../host/InventoryCapabilities.java" "$src/../host/InventoryRuntime.java" \
          "$src/../host/InventoryTickRunner.java" "$src/../host/ModuleRuntime.java" \
          "$src/../host/ModuleCatalog.java" \
          "$src/../host/WorldCapabilities.java" "$src/../host/WorldPresenter.java" \
          "$src/../host/ProjectileLifecycle.java" \
          "$src/../hud/"*.java "$src/../world/"*.java \
          "$src/../Markers.java" "$src/../ReferenceProjection.java" "$src/../FrameLog.java" \
          "$src/../config/CameraView.java" "$src/../combat/"*.java "$src/../movement/"*.java \
          "$src/../player/"*.java
        "$jdk/jar" cf "$build/nocturne-probe.jar" -C "$build/classes" .
        mv -f "$build/nocturne-probe.jar" "$jar"
        rm -rf "$build"
        trap - EXIT
        echo "Built probe jar: $jar"
    fi
    if [[ ${NOCTURNE_BUILD_ONLY:-0} == 1 ]]; then
        echo "Probe jar ready: $jar"
        exit 0
    fi
    cd "$game"
    set +e
    "${wrapper[@]}" "$jdk/java" -Xmx2G -Djava.library.path="$version/natives-linux-x86_64" -cp "$cp" \
      net.minecraft.launchwrapper.Launch --username NocturneTest --version 1.8.9 --gameDir "$game" \
      --assetsDir "$mc/assets" --assetIndex 1.8 --uuid 00000000000030008000000000000001 \
      --accessToken 0 --userProperties '{}' --userType legacy \
      --tweakClass net.minecraftforge.fml.common.launcher.FMLTweaker \
      --width "${PROBE_WIDTH:-960}" --height "${PROBE_HEIGHT:-600}" 2>&1 | tee "$state/game.log"
    status=${PIPESTATUS[0]}
    exit "$status"
fi
work=$(mktemp -d)
echo "Test instance: $work"
if [[ -n ${TEST_SAVE:-} || -n ${TEST_SAVE2:-} ]]; then
    mkdir -p "$work/saves"
fi
if [[ -n ${TEST_SAVE:-} ]]; then
    cp -R "$TEST_SAVE" "$work/saves/Reference"
fi
if [[ -n ${TEST_SAVE2:-} ]]; then
    cp -R "$TEST_SAVE2" "$work/saves/Reference2"
fi
if [[ ${PROBE_UNLIMITED:-0} == 1 ]]; then
    printf 'maxFps:0\nvsync:false\n' > "$work/options.txt"
fi
if [[ -n ${PROBE_GUI_SCALE:-} ]]; then
    {
        [[ ${PROBE_UNLIMITED:-0} == 1 ]] && printf 'maxFps:0\nvsync:false\n'
        printf 'guiScale:%s\n' "$PROBE_GUI_SCALE"
    } > "$work/options.txt"
fi
if [[ $mode == --markers ]]; then
    mkdir "$work/classes" "$work/mods"
    "$jdk/javac" -proc:none -cp "$cp" -d "$work/classes" "$src/Probe.java" "$src/Settings.java" \
      "$src/../OverlayKey.java" \
      "$src/HudOverlay.java" "$src/WorldOverlay.java" "$src/KillAuraOverlay.java" \
 "$src/ScaffoldOverlay.java" "$src/StealerOverlay.java" "$src/InvManagerOverlay.java" \
 "$src/InventoryBindings.java" "$src/WorldBindings.java" "$src/HudBindings.java" \
 "$src/ForgeModules.java" "$src/KillAuraBindings.java" \
 "$src/ScaffoldBindings.java" "$src/StealerBindings.java" "$src/InvManagerBindings.java" \
 "$src/../host/NameTagCapabilities.java" "$src/../host/NameTagPresenter.java" \
 "$src/../host/KillAuraCapabilities.java" "$src/../host/KillAuraPresenter.java" \
 "$src/../host/ScaffoldCapabilities.java" "$src/../host/ScaffoldPresenter.java" \
 "$src/../host/StealerCapabilities.java" "$src/../host/StealerPresenter.java" \
 "$src/../host/InvManagerCapabilities.java" "$src/../host/InvManagerPresenter.java" \
 "$src/../host/HudCapabilities.java" "$src/../host/HudPresenter.java" \
 "$src/../host/InventoryCapabilities.java" "$src/../host/InventoryRuntime.java" \
 "$src/../host/InventoryTickRunner.java" "$src/../host/ModuleRuntime.java" \
 "$src/../host/ModuleCatalog.java" \
      "$src/../host/WorldCapabilities.java" "$src/../host/WorldPresenter.java" \
      "$src/../host/ProjectileLifecycle.java" \
 "$src/../hud/"*.java \
 "$src/../world/"*.java \
 "$src/../Markers.java" "$src/../ReferenceProjection.java" "$src/../FrameLog.java" \
 "$src/../config/CameraView.java" "$src/../combat/"*.java "$src/../movement/"*.java \
 "$src/../player/"*.java
    "$jdk/jar" cf "$work/mods/probe.jar" -C "$work/classes" .
fi
cd "$work"
exec "${wrapper[@]}" "$jdk/java" -Xmx2G -Djava.library.path="$version/natives-linux-x86_64" -cp "$cp" \
  net.minecraft.launchwrapper.Launch --username NocturneTest --version 1.8.9 --gameDir "$work" \
  --assetsDir "$mc/assets" --assetIndex 1.8 --uuid 00000000000030008000000000000001 \
  --accessToken 0 --userProperties '{}' --userType legacy \
  --tweakClass net.minecraftforge.fml.common.launcher.FMLTweaker --width "${PROBE_WIDTH:-960}" --height "${PROBE_HEIGHT:-600}"
