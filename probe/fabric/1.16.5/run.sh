#!/usr/bin/env bash
set -euo pipefail
# Java 与资源路径需在空环境按 UTF-8 解析。
# Decode non-ASCII paths even from a clean shell.
export LC_ALL=C.UTF-8
cache=$(realpath "$1")
work=$(mktemp -d)
echo "Test instance: $work"
mkdir -p "$work/mods" "$work/saves"
cp "$cache"/mods/*.jar "$work/mods/"
if [[ -n ${TEST_SAVE:-} ]]; then
    cp -R "$TEST_SAVE" "$work/saves/Reference"
fi
if [[ -n ${PROBE_JAR:-} ]]; then
    cp "$PROBE_JAR" "$work/mods/"
fi
printf 'guiScale:%s\nfov:%s\nmaxFps:260\nenableVsync:false\npauseOnLostFocus:false\n' \
    "${PROBE_GUI_SCALE:-2}" "${PROBE_FOV:-0.0}" > "$work/options.txt"
cd "$work"
quickplay=()
if [[ -n ${PROBE_QUICKPLAY:-} ]]; then
    quickplay=(--quickPlaySingleplayer Reference)
fi
exec prime-run /usr/lib/jvm/java-8-openjdk/bin/java -Xmx3G -Dlog4j2.formatMsgNoLookups=true \
    -cp "$(<"$cache/classpath")" net.fabricmc.loader.impl.launch.knot.KnotClient \
    --username NocturneTest --version 1.16.5 --gameDir "$work" --assetsDir "$cache/assets" \
    --assetIndex 1.16 --uuid 00000000000030008000000000000001 --accessToken 0 --versionType release \
    "${quickplay[@]}" --width 960 --height 600
