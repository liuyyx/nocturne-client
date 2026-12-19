#!/usr/bin/env bash
# Run only inside the isolated Niri desktop. Keep the game directory separate.
set -euo pipefail
root=$(realpath "${1:-${FORGE_ROOT:-$HOME/.cache/nocturne-forge-1.18.2}}")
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
host=$src
if [[ -f $src/adapter ]]; then host=$(dirname "$src")/$(<"$src/adapter"); fi
mkdir "$work/classes" "$work/mods" "$work/classes/META-INF"
compile_cp="$cp:$libdir/net/minecraftforge/javafmllanguage/1.18.2-40.3.12/javafmllanguage-1.18.2-40.3.12.jar:$libdir/net/minecraftforge/fmlcore/1.18.2-40.3.12/fmlcore-1.18.2-40.3.12.jar:$libdir/net/minecraftforge/mclanguage/1.18.2-40.3.12/mclanguage-1.18.2-40.3.12.jar"
"$javac" --release 17 -proc:none -encoding UTF-8 -cp "$compile_cp" -d "$work/classes" \
    "$host/Probe.java" "$src/../Markers.java" "$src/../ReferenceProjection.java" \
    "$src/../FrameLog.java" "$src/../config/CameraView.java" "$src/../forge189/Settings.java"
cat > "$work/classes/META-INF/mods.toml" <<'TOML'
modLoader="javafml"
loaderVersion="[40,)"
license="All rights reserved"
[[mods]]
modId="nocturneprobe"
version="0.1"
displayName="Nocturne Probe"
description="P00 probe"
[[dependencies.nocturneprobe]]
modId="forge"
mandatory=true
versionRange="[40,)"
ordering="NONE"
side="CLIENT"
[[dependencies.nocturneprobe]]
modId="minecraft"
mandatory=true
versionRange="[1.18.2]"
ordering="NONE"
side="CLIENT"
TOML
printf '{"pack":{"description":"Nocturne Probe","pack_format":7}}\n' > "$work/classes/pack.mcmeta"
"$jar" cf "$work/mods/probe.jar" -C "$work/classes" .
cd "$work"
mp="$libdir/cpw/mods/bootstraplauncher/1.0.0/bootstraplauncher-1.0.0.jar"
mp="$mp:$libdir/cpw/mods/securejarhandler/1.0.8/securejarhandler-1.0.8.jar"
mp="$mp:$libdir/org/ow2/asm/asm-commons/9.7.1/asm-commons-9.7.1.jar"
mp="$mp:$libdir/org/ow2/asm/asm-util/9.7.1/asm-util-9.7.1.jar"
mp="$mp:$libdir/org/ow2/asm/asm-analysis/9.7.1/asm-analysis-9.7.1.jar"
mp="$mp:$libdir/org/ow2/asm/asm-tree/9.7.1/asm-tree-9.7.1.jar"
mp="$mp:$libdir/org/ow2/asm/asm/9.7.1/asm-9.7.1.jar"
mp="$mp:$libdir/net/minecraftforge/JarJarFileSystems/0.3.19/JarJarFileSystems-0.3.19.jar"
exec prime-run "$java17" -Xmx2G \
  -Djava.library.path="$root/natives" -Dorg.lwjgl.librarypath="$root/natives" \
  -Dlog4j2.formatMsgNoLookups=true   -Djava.net.preferIPv4Stack=true \
  -DignoreList=bootstraplauncher,securejarhandler,asm-commons,asm-util,asm-analysis,asm-tree,asm,JarJarFileSystems,client-extra,fmlcore,javafmllanguage,lowcodelanguage,mclanguage,forge-,1.18.2-forge-40.3.12.jar \
  -DmergeModules=jna-5.12.1.jar,jna-platform-5.12.1.jar,java-objc-bridge-1.0.0.jar \
  -DlibraryDirectory="$libdir" \
  -p "$mp" --add-modules ALL-MODULE-PATH \
  --add-opens java.base/java.util.jar=cpw.mods.securejarhandler \
  --add-opens java.base/java.lang.invoke=cpw.mods.securejarhandler \
  --add-exports java.base/sun.security.util=cpw.mods.securejarhandler \
  --add-exports jdk.naming.dns/com.sun.jndi.dns=java.naming \
  -cp "$cp" cpw.mods.bootstraplauncher.BootstrapLauncher \
  --username NocturneTest   --version 1.18.2-forge-40.3.12 --gameDir "$work" \
  --assetsDir "$root/assets" --assetIndex 1.18 --uuid 00000000000030008000000000000001 \
  --accessToken 0 --userType legacy \
  --launchTarget forgeclient --fml.forgeVersion 40.3.12 --fml.mcVersion 1.18.2 \
  --fml.forgeGroup net.minecraftforge --fml.mcpVersion 20220404.173914 \
  --width "${PROBE_WIDTH:-960}" --height "${PROBE_HEIGHT:-600}"
