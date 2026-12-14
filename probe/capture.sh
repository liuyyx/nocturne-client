#!/bin/sh
# Native Minecraft screenshots: each input is queued separately; no sleeps on the game thread.
set -eu
count=${1:?frame count}
interval_ms=${2:-12}
i=0
while [ "$i" -lt "$count" ]; do
    xdotool key F2
    i=$((i + 1))
    sleep "0.$(printf '%03d' "$interval_ms")"
done
