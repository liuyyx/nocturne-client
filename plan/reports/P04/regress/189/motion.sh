#!/usr/bin/env bash
# Run inside the isolated desktop. Each sweep reverses at a fixed amplitude.
# 在隔离桌面运行，每段按固定幅度往返并急停换向。
set -euo pipefail
pointer=${1:?virtual pointer path}
trap 'xdotool keyup a d 2>/dev/null || true' EXIT

# Ten seconds of uniform motion, then six fast-turn segments.
# 先匀速十秒，再执行六组快转、横移、跳跃和视角切换。
"$pointer" 5000 4 400 10
"$pointer" 5000 4 400 10
"$pointer" 5000 30 600 5
xdotool keydown a
"$pointer" 5000 30 600 5
xdotool keyup a
xdotool key space
"$pointer" 5000 30 600 5
xdotool key F5
"$pointer" 5000 30 600 5
xdotool key F5
xdotool keydown d
"$pointer" 5000 30 600 5
xdotool keyup d
"$pointer" 5000 30 600 5
