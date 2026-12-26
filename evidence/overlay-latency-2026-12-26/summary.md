# P14.2 覆盖模式帧率修复复测（2026-12-26）

环境：`./client.sh --overlay`（硬件 GL/prime-run，未设 `NOCTURNE_SOFTWARE_GL=1`），state/game 复用 `/tmp/nocturne-prod`；进入已有世界，白天、和平难度、第一人称静止。

## 覆盖模式帧率
- 修复前：覆盖打开约 5fps / 200ms 帧步长。
- 修复后：按住右 Shift 显示覆盖 GUI 并点击一次后，读取 `/tmp/nocturne-prod/game/frames.jsonl` 尾部 200 帧：**帧步长中位数 19.85ms（约 50.4fps）**；`frames.jsonl` 持续增长。
- 关闭覆盖后普通聚焦窗口：**帧步长中位数 19.32ms（约 51.8fps）**，未受负面影响。
- 恢复验证：覆盖前后 `options.txt` 均保持 `maxFps:120`、`enableVsync:true`、`pauseOnLostFocus:true`（修复为内存设置，关闭/退出恢复；文件未被改写）。日志无 `world tick/render unavailable`、`product trajectory read failed`、异常栈；仅 FML 签名/Twitch/OpenAL 无声卡环境 ERROR。

## 延迟统计（110 次 Name tags 复选框操作，间隔 190ms）
`latency.jsonl`：111 行（1 次前置点击 + 110 次操作，均为 `id=names`，revision 28–138 连续，无菜单回放/启动请求，无巨大 ms）。

`python3 -B probe/benchmark.py --latency /tmp/nocturne-prod/state/latency.jsonl`（`latency-summary.json`）：
```json
{"count": 111, "p50_ms": 118, "p95_ms": 198, "max_ms": 218, "pass": false}
```
仅 110 次操作：n=110，min 7ms，P50 118ms，P95 198ms，max 218ms，≤50ms 24 次。
- **FAIL（p95 198ms > 50ms）**；count 满足 ≥100。
- 分析：覆盖帧率已修复（50fps），但延迟行 `frameMs` 步长中位数仍为 **201ms**，与 `Settings.synchronize` 每 200ms 轮询一次 request 的节奏一致；延迟主要受 request/ack 200ms 同步周期限制，而非游戏渲染帧率。

## 证据
`evidence/overlay-latency-2026-12-26/latency.jsonl`、`latency-summary.json`、`frames.jsonl`、`launch.log`、`gui.log`。
