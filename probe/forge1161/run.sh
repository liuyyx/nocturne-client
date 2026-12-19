#!/usr/bin/env bash
# Run only inside the isolated Niri desktop. Keep the game directory separate.
set -euo pipefail
root=$(realpath "${1:-${FORGE_ROOT:-$HOME/.cache/nocturne-forge-1.16.1}}")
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
host=$src
if [[ -f $src/adapter ]]; then host=$(dirname "$src")/$(<"$src/adapter"); fi
mkdir "$work/classes" "$work/mods" "$work/classes/META-INF"
"$jdk/javac" -proc:none -encoding UTF-8 -cp "$cp" -d "$work/classes" \
    "$host/Probe.java" "$src/../Markers.java" "$src/../ReferenceProjection.java" \
    "$src/../FrameLog.java" "$src/../config/CameraView.java" "$src/../forge189/Settings.java"
cat > "$work/classes/META-INF/mods.toml" <<'TOML'
modLoader="javafml"
loaderVersion="[32,)"
license="All rights reserved"
[[mods]]
modId="nocturneprobe"
version="0.1"
displayName="Nocturne Probe"
description="P00 probe"
[[dependencies.nocturneprobe]]
modId="forge"
mandatory=true
versionRange="[32,)"
ordering="NONE"
side="CLIENT"
[[dependencies.nocturneprobe]]
modId="minecraft"
mandatory=true
versionRange="[1.16.1]"
ordering="NONE"
side="CLIENT"
TOML
printf '{"pack":{"description":"Nocturne Probe","pack_format":4}}\n' > "$work/classes/pack.mcmeta"
"$jdk/jar" cf "$work/mods/probe.jar" -C "$work/classes" .
cd "$work"
exec prime-run "$jdk/java" -Xmx2G -Djava.library.path="$root/natives" \
  -Dorg.lwjgl.librarypath="$root/natives" -Dlog4j2.formatMsgNoLookups=true -cp "$cp" \
  cpw.mods.modlauncher.Launcher --username NocturneTest \
  --version 1.16.1-forge-32.0.108 --gameDir "$work" \
  --assetsDir "$root/assets" --assetIndex 1.16 --uuid 00000000000030008000000000000001 \
  --accessToken 0 --userType legacy \
  --launchTarget fmlclient --fml.forgeVersion 32.0.108 --fml.mcVersion 1.16.1 \
  --fml.forgeGroup net.minecraftforge --fml.mcpVersion 20200625.160719 \
  --width "${PROBE_WIDTH:-960}" --height "${PROBE_HEIGHT:-600}"
