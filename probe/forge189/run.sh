#!/usr/bin/env bash
# Run only inside the isolated Niri desktop. Keep the game directory separate.
set -euo pipefail
mc=${MC_ROOT:-$HOME/.minecraft}
version=$mc/versions/1.8.9-Forge
jdk=${JAVA8_HOME:-/usr/lib/jvm/java-8-openjdk}/bin
work=$(mktemp -d)
echo "Test instance: $work"
[[ -r $version/1.8.9-Forge.json ]] || { echo "Set MC_ROOT to the offline .minecraft directory" >&2; exit 1; }
mapfile -t libs < <(jq -r '.libraries[] | select(.natives == null and (.name | contains("2.9.2-nightly") | not)) | .name | split(":") | "\(.[0]|gsub("\\.";"/"))/\(.[1])/\(.[2])/\(.[1])-\(.[2]).jar"' "$version/1.8.9-Forge.json")
cp=$version/1.8.9-Forge.jar
for lib in "${libs[@]}"; do
    [[ -f $mc/libraries/$lib ]] || { echo "Missing $lib" >&2; exit 1; }
    cp+=":$mc/libraries/$lib"
done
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
if [[ ${1:-} == --markers ]]; then
    src=$(dirname "$0")
    mkdir "$work/classes" "$work/mods"
    "$jdk/javac" -proc:none -cp "$cp" -d "$work/classes" "$src/Probe.java" "$src/Settings.java" \
      "$src/HudOverlay.java" "$src/WorldOverlay.java" "$src/KillAuraOverlay.java" \
 "$src/ScaffoldOverlay.java" "$src/StealerOverlay.java" "$src/InvManagerOverlay.java" "$src/../hud/"*.java \
 "$src/../world/"*.java \
 "$src/../Markers.java" "$src/../ReferenceProjection.java" "$src/../FrameLog.java" \
 "$src/../config/CameraView.java" "$src/../combat/"*.java "$src/../movement/"*.java \
 "$src/../player/"*.java
    "$jdk/jar" cf "$work/mods/probe.jar" -C "$work/classes" .
fi
cd "$work"
wrapper=()
if [[ ${NOCTURNE_SOFTWARE_GL:-0} == 1 ]]; then
    wrapper=(env LIBGL_ALWAYS_SOFTWARE=1)
else
    wrapper=(prime-run)
fi
exec "${wrapper[@]}" "$jdk/java" -Xmx2G -Djava.library.path="$version/natives-linux-x86_64" -cp "$cp" \
  net.minecraft.launchwrapper.Launch --username NocturneTest --version 1.8.9 --gameDir "$work" \
  --assetsDir "$mc/assets" --assetIndex 1.8 --uuid 00000000000030008000000000000001 \
  --accessToken 0 --userProperties '{}' --userType legacy \
  --tweakClass net.minecraftforge.fml.common.launcher.FMLTweaker --width "${PROBE_WIDTH:-960}" --height "${PROBE_HEIGHT:-600}"
