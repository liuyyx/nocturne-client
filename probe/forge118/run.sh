#!/usr/bin/env bash
# Run only inside the isolated Niri desktop. Keep the game directory separate.
set -euo pipefail
root=$(realpath "${1:-${FORGE_ROOT:-$HOME/.cache/nocturne-forge-1.18}}")
java17=${JAVA17_HOME:-/usr/lib/jvm/java-17-openjdk}/bin/java
javac=${JAVAC17:-/usr/lib/jvm/java-17-openjdk/bin/javac}
jar=${JAR17:-/usr/lib/jvm/java-17-openjdk/bin/jar}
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
libdir="$root/install/libraries"
src=$(dirname "$(realpath "$0")")
mkdir "$work/classes" "$work/mods" "$work/classes/META-INF"
compile_cp="$cp:$libdir/net/minecraftforge/javafmllanguage/1.18-38.0.17/javafmllanguage-1.18-38.0.17.jar:$libdir/net/minecraftforge/fmlcore/1.18-38.0.17/fmlcore-1.18-38.0.17.jar:$libdir/net/minecraftforge/mclanguage/1.18-38.0.17/mclanguage-1.18-38.0.17.jar"
"$javac" --release 17 -proc:none -encoding UTF-8 -cp "$compile_cp" -d "$work/classes" \
    "$src/Probe.java" "$src/../Markers.java" "$src/../ReferenceProjection.java" \
    "$src/../FrameLog.java" "$src/../config/CameraView.java" "$src/../forge189/Settings.java"
cat > "$work/classes/META-INF/mods.toml" <<'TOML'
modLoader="javafml"
loaderVersion="[38,)"
license="All rights reserved"
[[mods]]
modId="nocturneprobe"
version="0.1"
displayName="Nocturne Probe"
description="P00 probe"
[[dependencies.nocturneprobe]]
modId="forge"
mandatory=true
versionRange="[38,)"
ordering="NONE"
side="CLIENT"
[[dependencies.nocturneprobe]]
modId="minecraft"
mandatory=true
versionRange="[1.18]"
ordering="NONE"
side="CLIENT"
TOML
printf '{"pack":{"description":"Nocturne Probe","pack_format":7}}\n' > "$work/classes/pack.mcmeta"
"$jar" cf "$work/mods/probe.jar" -C "$work/classes" .
cd "$work"
mp="$libdir/cpw/mods/bootstraplauncher/0.1.17/bootstraplauncher-0.1.17.jar"
mp="$mp:$libdir/cpw/mods/securejarhandler/0.9.54/securejarhandler-0.9.54.jar"
mp="$mp:$libdir/org/ow2/asm/asm-commons/9.1/asm-commons-9.1.jar"
mp="$mp:$libdir/org/ow2/asm/asm-util/9.1/asm-util-9.1.jar"
mp="$mp:$libdir/org/ow2/asm/asm-analysis/9.1/asm-analysis-9.1.jar"
mp="$mp:$libdir/org/ow2/asm/asm-tree/9.1/asm-tree-9.1.jar"
mp="$mp:$libdir/org/ow2/asm/asm/9.1/asm-9.1.jar"
exec prime-run "$java17" -Xmx2G \
  -Djava.library.path="$root/natives" -Dorg.lwjgl.librarypath="$root/natives" \
  -Dlog4j2.formatMsgNoLookups=true   -Djava.net.preferIPv4Stack=true \
  -DignoreList=bootstraplauncher,securejarhandler,asm-commons,asm-util,asm-analysis,asm-tree,asm,client-extra,fmlcore,javafmllanguage,mclanguage,forge-,1.18-forge-38.0.17.jar \
  -DmergeModules=jna-5.8.0.jar,jna-platform-58.0.jar,java-objc-bridge-1.0.0.jar \
  -DlibraryDirectory="$libdir" \
  -p "$mp" --add-modules ALL-MODULE-PATH \
  --add-opens java.base/java.util.jar=cpw.mods.securejarhandler \
  --add-exports java.base/sun.security.util=cpw.mods.securejarhandler \
  --add-exports jdk.naming.dns/com.sun.jndi.dns=java.naming \
  -cp "$cp" cpw.mods.bootstraplauncher.BootstrapLauncher \
  --username NocturneTest   --version 1.18-forge-38.0.17 --gameDir "$work" \
  --assetsDir "$root/assets" --assetIndex 1.18 --uuid 00000000000030008000000000000001 \
  --accessToken 0 --userType legacy \
  --launchTarget forgeclient --fml.forgeVersion 38.0.17 --fml.mcVersion 1.18 \
  --fml.forgeGroup net.minecraftforge --fml.mcpVersion 20211130.085255 \
  --width "${PROBE_WIDTH:-960}" --height "${PROBE_HEIGHT:-600}"
