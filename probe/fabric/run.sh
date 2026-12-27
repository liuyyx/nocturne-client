#!/usr/bin/env bash
set -euo pipefail
cache=$(realpath "$1")
version=$(basename "$cache")
src=$(dirname "$(realpath "$0")")
python3 -B "$src/../targets.py" validate "fabric:$version" >/dev/null
major=$(jq -r .javaVersion.majorVersion "$cache/game.json")
assets=$(jq -r .assetIndex.id "$cache/game.json")
java=${PROBE_JAVA:-}
if [[ -z $java ]]; then
    if [[ $major == 16 && -x $HOME/.cache/nocturne-jre16/bin/java ]]; then
        java=$HOME/.cache/nocturne-jre16/bin/java
    else
        java=/usr/lib/jvm/java-$major-openjdk/bin/java
    fi
fi
work=$(mktemp -d)
echo "Test instance: $work"
mkdir "$work/mods"
cp "$cache/fabric-api.jar" "$work/mods/"
if [[ -n ${TEST_SAVE:-} ]]; then
    mkdir "$work/saves"
    cp -R "$TEST_SAVE" "$work/saves/Reference"
fi
if [[ -n ${PROBE_JAR:-} ]]; then cp "$PROBE_JAR" "$work/mods/"; fi
if [[ -n ${PROBE_GUI_SCALE:-} || ${PROBE_UNLIMITED:-0} == 1 ]]; then
    {
        if [[ -n ${PROBE_GUI_SCALE:-} ]]; then printf 'guiScale:%s\n' "$PROBE_GUI_SCALE"; fi
        if [[ ${PROBE_UNLIMITED:-0} == 1 ]]; then printf 'maxFps:0\nvsync:false\n'; fi
    } > "$work/options.txt"
fi
if [[ -n ${PROBE_FOV:-} && -f $work/options.txt ]]; then
    printf 'fov:%s\n' "$PROBE_FOV" >> "$work/options.txt"
fi
cd "$work"
quickplay=()
if [[ -n ${PROBE_QUICKPLAY:-} ]]; then
    quickplay=(--quickPlaySingleplayer Reference)
fi
exec prime-run "$java" -Xmx3G -cp "$(<"$cache/classpath")" net.fabricmc.loader.impl.launch.knot.KnotClient \
    --username NocturneTest --version "$version" --gameDir "$work" --assetsDir "$cache/assets" \
    --assetIndex "$assets" --uuid 00000000000030008000000000000001 --accessToken 0 --versionType release \
    "${quickplay[@]}" --width 960 --height 600
