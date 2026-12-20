#!/usr/bin/env bash
# Run only inside the isolated Niri desktop. Keep the game directory separate.
set -euo pipefail
root=$(realpath "${1:-${FORGE_ROOT:-$HOME/.cache/nocturne-forge-1.21.11}}")
java21=${JAVA21_HOME:-/usr/lib/jvm/java-21-openjdk}/bin/java
javac=${JAVAC21:-/usr/lib/jvm/java-25-openjdk/bin/javac}
jar=${JAR21:-/usr/lib/jvm/java-25-openjdk/bin/jar}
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
    "${PROBE_GUI_SCALE:-2}" "${PROBE_FOV:-70.0}" > "$work/options.txt"
cp=$(<"$root/classpath")
libdir="$root/install/libraries"
src=$(dirname "$(realpath "$0")")
host=$src
if [[ -f $src/adapter ]]; then host=$(dirname "$src")/$(<"$src/adapter"); fi
mkdir "$work/classes" "$work/mods" "$work/classes/META-INF"
compile_cp="$cp:$libdir/net/minecraftforge/javafmllanguage/1.21.11-61.2.5/javafmllanguage-1.21.11-61.2.5.jar:$libdir/net/minecraftforge/fmlcore/1.21.11-61.2.5/fmlcore-1.21.11-61.2.5.jar:$libdir/net/minecraftforge/mclanguage/1.21.11-61.2.5/mclanguage-1.21.11-61.2.5.jar"
"$javac" --release 21 -proc:none -encoding UTF-8 -cp "$compile_cp" -d "$work/classes" \
    "$host/Probe.java" "$src/../Markers.java" "$src/../ReferenceProjection.java" \
    "$src/../FrameLog.java" "$src/../config/CameraView.java" "$src/../forge189/Settings.java"
cat > "$work/classes/META-INF/mods.toml" <<'TOML'
modLoader="javafml"
loaderVersion="[61,)"
license="All rights reserved"
[[mods]]
modId="nocturneprobe"
version="0.1"
displayName="Nocturne Probe"
description="P00 probe"
[[dependencies.nocturneprobe]]
modId="forge"
mandatory=true
versionRange="[61,)"
ordering="NONE"
side="CLIENT"
[[dependencies.nocturneprobe]]
modId="minecraft"
mandatory=true
versionRange="[1.21.11]"
ordering="NONE"
side="CLIENT"
TOML
printf '{"pack":{"description":"Nocturne Probe","min_format":75,"max_format":75}}\n' > "$work/classes/pack.mcmeta"
"$jar" cf "$work/mods/probe.jar" -C "$work/classes" .
cd "$work"
exec prime-run "$java21" -Xmx2G \
  -Djava.library.path="$root/natives" -Dorg.lwjgl.librarypath="$root/natives" \
  -Dlog4j2.formatMsgNoLookups=true -Djava.net.preferIPv4Stack=true \
  -DlibraryDirectory="$libdir" \
  -cp "$cp" net.minecraftforge.bootstrap.ForgeBootstrap \
  --launchTarget forge_client \
  --username NocturneTest --version 1.21.11-forge-61.2.5 --gameDir "$work" \
  --assetsDir "$root/assets" --assetIndex 29 --uuid 00000000000030008000000000000001 \
  --accessToken 0 --userType legacy \
  --width "${PROBE_WIDTH:-960}" --height "${PROBE_HEIGHT:-600}"
