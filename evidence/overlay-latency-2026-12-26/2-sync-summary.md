# P14.2 延迟复测（Settings.synchronize 拆分轮询后，2026-12-26）

环境：`./client.sh --overlay`（硬件 GL/prime-run），state/game 复用 `/tmp/nocturne-prod`；进入已有世界（HUD 开启），按住右 Shift 显示覆盖 GUI（Dropdown 外观）。

## 结果
- 110 次 Name tags 复选框操作（间隔 190ms）：`latency.jsonl` 恰好 **110 行**（`id=names`，revision 28–137 连续，无菜单回放/启动请求，无巨大 ms）。
- `python3 -B probe/benchmark.py --latency /tmp/nocturne-prod/state/latency.jsonl`（`latency-sync-summary.json`）：
```json
{"count": 110, "p50_ms": 13, "p95_ms": 25, "max_ms": 27, "pass": true}
```
  min 2ms，110/110 ≤50ms；**PASS（count≥100 且 P95=25ms≤50ms）**。
- 覆盖模式帧率：`frames.jsonl` 尾部 150 帧帧步长中位数 **15.82ms（约 63.2fps）**，维持修复后的高帧率。
- 恢复：释放右 Shift 后 GUI 隐藏、Minecraft 重新聚焦；`options.txt` 保持 `maxFps:120 / enableVsync:true / pauseOnLostFocus:true`；`game.log` 无 `world tick/render unavailable`、`product trajectory read failed`、异常栈。

## 证据
`evidence/overlay-latency-2026-12-26/latency-sync.jsonl`、`latency-sync-summary.json`、`sync-launch.log`、`sync-gui.log`。
