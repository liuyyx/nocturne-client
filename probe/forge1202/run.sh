#!/usr/bin/env bash
# Run only inside the isolated Niri desktop. Keep the game directory separate.
set -euo pipefail
root=$(realpath "${1:-${FORGE_ROOT:-$HOME/.cache/nocturne-forge-1.20.2}}")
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
    "${PROBE_GUI_SCALE:-2}" "${PROBE_FOV:-70.0}" > "$work/options.txt"
cp=$(<"$root/classpath")
libdir="$root/install/libraries"
src=$(dirname "$(realpath "$0")")
host=$src
if [[ -f $src/adapter ]]; then host=$(dirname "$src")/$(<"$src/adapter"); fi
mkdir "$work/classes" "$work/mods" "$work/classes/META-INF"
compile_cp="$cp:$libdir/net/minecraftforge/javafmllanguage/1.20.2-48.1.0/javafmllanguage-1.20.2-48.1.0.jar:$libdir/net/minecraftforge/fmlcore/1.20.2-48.1.0/fmlcore-1.20.2-48.1.0.jar:$libdir/net/minecraftforge/mclanguage/1.20.2-48.1.0/mclanguage-1.20.2-48.1.0.jar"
"$javac" --release 17 -proc:none -encoding UTF-8 -cp "$compile_cp" -d "$work/classes" \
    "$host/Probe.java" "$src/../Markers.java" "$src/../ReferenceProjection.java" \
    "$src/../FrameLog.java" "$src/../config/CameraView.java" "$src/../forge189/Settings.java"
cat > "$work/classes/META-INF/mods.toml" <<'TOML'
modLoader="javafml"
loaderVersion="[48,)"
license="All rights reserved"
[[mods]]
modId="nocturneprobe"
version="0.1"
displayName="Nocturne Probe"
description="P00 probe"
[[dependencies.nocturneprobe]]
modId="forge"
mandatory=true
versionRange="[48,)"
ordering="NONE"
side="CLIENT"
[[dependencies.nocturneprobe]]
modId="minecraft"
mandatory=true
versionRange="[1.20.2]"
ordering="NONE"
side="CLIENT"
TOML
printf '{"pack":{"description":"Nocturne Probe","pack_format":18}}\n' > "$work/classes/pack.mcmeta"
"$jar" cf "$work/mods/probe.jar" -C "$work/classes" .
cd "$work"
mp="$libdir/net/minecraftforge/bootstrap/1.2.0/bootstrap-1.2.0.jar"
mp="$mp:$libdir/net/minecraftforge/securemodules/2.2.3/securemodules-2.2.3.jar"
mp="$mp:$libdir/net/minecraftforge/unsafe/0.9.2/unsafe-0.9.2.jar"
mp="$mp:$libdir/org/ow2/asm/asm/9.6/asm-9.6.jar"
mp="$mp:$libdir/org/ow2/asm/asm-tree/9.6/asm-tree-9.6.jar"
mp="$mp:$libdir/org/ow2/asm/asm-util/9.6/asm-util-9.6.jar"
mp="$mp:$libdir/org/ow2/asm/asm-commons/9.6/asm-commons-9.6.jar"
mp="$mp:$libdir/org/ow2/asm/asm-analysis/9.6/asm-analysis-9.6.jar"
mp="$mp:$libdir/net/minecraftforge/JarJarFileSystems/0.3.19/JarJarFileSystems-0.3.19.jar"
mp="$mp:$libdir/com/google/guava/guava/32.1.2-jre/guava-32.1.2-jre.jar"
mp="$mp:$libdir/com/google/guava/failureaccess/1.0.1/failureaccess-1.0.1.jar"
exec prime-run "$java17" -Xmx2G \
  -Djava.library.path="$root/natives" -Dorg.lwjgl.librarypath="$root/natives" \
  -Dlog4j2.formatMsgNoLookups=true   -Djava.net.preferIPv4Stack=true \
  -DignoreList=JarJarFileSystems-,asm-,asm-analysis-,asm-commons-,asm-tree-,asm-util-,bootstrap-,client-extra-,failureaccess-,fmlcore-,forge-,guava-,javafmllanguage-,lowcodelanguage-,mclanguage-,securemodules-,unsafe-,1.20.2-forge-48.1.0.jar \
  -DmergeModules=jna-5.10.0.jar,jna-platform-5.10.0.jar \
  -DlibraryDirectory="$libdir" \
  -p "$mp" --add-modules ALL-MODULE-PATH \
  --add-exports jdk.naming.dns/com.sun.jndi.dns=java.naming \
  -cp "$cp" net.minecraftforge.bootstrap.BootstrapLauncher \
  --username NocturneTest   --version 1.20.2-forge-48.1.0 --gameDir "$work" \
  --assetsDir "$root/assets" --assetIndex 8 --uuid 00000000000030008000000000000001 \
  --accessToken 0 --userType legacy \
  --launchTarget forge_client --fml.forgeVersion 48.1.0 --fml.mcVersion 1.20.2 \
  --fml.forgeGroup net.minecraftforge --fml.mcpVersion 20230921.100330 \
  --width "${PROBE_WIDTH:-960}" --height "${PROBE_HEIGHT:-600}"
