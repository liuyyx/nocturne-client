#!/usr/bin/env bash
# Run only inside the isolated Niri desktop. Keep the game directory separate.
set -euo pipefail
root=$(realpath "${1:-${FORGE_ROOT:-$HOME/.cache/nocturne-forge-1.9.4}}")
jdk=${JAVA8_HOME:-/usr/lib/jvm/java-8-openjdk}/bin
work=$(mktemp -d)
echo "Test instance: $work"
[[ -r $root/classpath && -d $root/natives && -d $root/assets ]] || {
    echo "Run prepare.py on $root first" >&2
    exit 1
}
if [[ -n ${TEST_SAVE:-} ]]; then
    mkdir "$work/saves"
    cp -R "$TEST_SAVE" "$work/saves/Reference"
fi
printf 'guiScale:%s\nfov:%s\nmaxFps:260\nenableVsync:false\npauseOnLostFocus:false\n' \
    "${PROBE_GUI_SCALE:-2}" "${PROBE_FOV:-0.0}" > "$work/options.txt"
cp=$(<"$root/classpath")
src=$(dirname "$(realpath "$0")")
mkdir "$work/classes" "$work/mods"
"$jdk/javac" -proc:none -encoding UTF-8 -cp "$cp" -d "$work/classes" \
    "$src/Probe.java" "$src/../Markers.java" "$src/../ReferenceProjection.java" \
    "$src/../FrameLog.java" "$src/../config/CameraView.java" "$src/../forge189/Settings.java"
printf '[{"modid":"nocturneprobe","name":"Nocturne Probe","version":"0.1","mcversion":"1.9.4","clientSideOnly":true}]\n' \
    > "$work/classes/mcmod.info"
"$jdk/jar" cf "$work/mods/probe.jar" -C "$work/classes" .
cd "$work"
exec prime-run "$jdk/java" -Xmx2G -Djava.library.path="$root/natives" -cp "$cp" \
  net.minecraft.launchwrapper.Launch --username NocturneTest \
  --version 1.9.4-forge-12.17.0.2317-1.9.4 --gameDir "$work" \
  --assetsDir "$root/assets" --assetIndex 1.9 --uuid 00000000000030008000000000000001 \
  --accessToken 0 --userType legacy \
  --tweakClass net.minecraftforge.fml.common.launcher.FMLTweaker --versionType Forge \
  --width "${PROBE_WIDTH:-960}" --height "${PROBE_HEIGHT:-600}"
