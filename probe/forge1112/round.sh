#!/usr/bin/env bash
# 在隔离桌面内运行，先确认游戏已聚焦并按 F8 归位。
# Run inside the isolated desktop after focusing the game and resetting with F8.
set -euo pipefail
probe=$(realpath "$(dirname "$0")/..")
work=$(realpath "$1")
output=$2
mkdir -p "$output"
cd "$output"
log=$work/frames.jsonl
trap 'echo "round failed at line $LINENO" >&2' ERR
focus=$(xdotool getwindowfocus getwindowname)
case $focus in
    *Minecraft*1.11.2*) printf '%s\n' "$focus" > focus.txt ;;
    *) echo "unexpected focus: $focus" >&2; exit 1 ;;
esac
tail -c 8192 "$log" | jq -Rsc -e 'split("\n") | map(fromjson?) | last |
    .viewport[0] >= 900 and .cameraView == "FIRST_PERSON" and .camera[3:] == [0,0]
    and any(.targets[]; .label == "Hidden" and (.visible | not) and .measured == null)
    and ([.targets[] | select(.visible and .measured != null)] | length) == 2'
cc -O2 "$probe/tools/x11_relative_motion.c" -o "$work/motion" -lXtst -lX11 -lm
start=$(stat -c %s "$log")
xdotool key F2
(sleep 15; "$probe/capture.sh" 18 18) &
capture=$!
sleep 5
sed 's/30 400/30 600/g' "$probe/motion.sh" > "$work/sweep.sh"
bash "$work/sweep.sh" "$work/motion"
wait "$capture"
end=$(stat -c %s "$log")
# 缓冲区边界可能截断两行。只保留完整帧。
# The two buffer boundaries can cut through records.
dd if="$log" bs=1M iflag=skip_bytes,count_bytes skip="$start" count=$((end-start)) status=none \
    | sed '1d;$d' > frames.jsonl
cp -r "$work/screenshots" . 2>/dev/null || true
sha256sum "$work"/mods/*.jar > build.sha256
for fault in previous-camera offset-8; do
    python3 -B "$probe/score_frame_log.py" frames.jsonl --fault "$fault" > "$fault.json"
    jq -e '.pass == false' "$fault.json"
done
python3 -B "$probe/score_frame_log.py" frames.jsonl > normal.json
jq -e '.pass == true' normal.json
