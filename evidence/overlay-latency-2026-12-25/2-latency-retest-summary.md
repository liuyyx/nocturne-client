# P14.2 延迟复测（2026-12-25，修复后）

方法：`./client.sh --overlay`，进入已有世界；xdotool 保持右 Shift 显示覆盖界面；对 “Name tags” 复选框执行 110 次点击（间隔 190ms）。`latency.jsonl` 行数=110（仅 `id=names`，revision 连续，无菜单回放/启动请求，无巨大 ms）。

| 环境 | count | p50_ms | p95_ms | max_ms | pass | 原始数据 |
|---|---|---|---|---|---|---|
| 软件 GL（llvmpipe） | 110 | 117 | 219 | 251 | false | `latency-retest-soft.jsonl` / `latency-retest-soft.json` |
| 硬件 GL（RTX 5060，prime-run） | 110 | 110 | 204 | 212 | false | `latency-retest-hw.jsonl` / `latency-retest-hw.json` |

- 硬件 GL 可用：隔离桌面内 `prime-run glxinfo -B` 显示 NVIDIA GeForce RTX 5060 Laptop GPU；game.log `GL info: Renderer: NVIDIA GeForce RTX 5060 Laptop GPU/PCIe/SSE2`。
- 两种环境 `frameMs` 步长中位数均约 200-215ms（约 5fps），延迟被游戏渲染/呈现帧间隔主导；覆盖模式下游戏窗口失焦（niri 合成器为 software renderer），并非 GUI 焦点或 request/ack 卡顿。
- 修复有效：不再出现菜单回放/启动请求造成的超大延迟记录，count 与操作数一致（110）。
- 日志无异常栈（`game-hw.log` 0 命中）。
