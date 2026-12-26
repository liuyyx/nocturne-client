# P14.3 长稳测试（Forge 1.8.9 产品模式，2026-12-26）

## 环境与场景
- 产品模式 `./client.sh --overlay`，硬件 GL（prime-run，RTX 5060），state/game 复用 `/tmp/nocturne-prod`；已有存档 `save-source`。
- 备份：`level.dat.bak`（原始存档 level.dat）；测试前将玩家位置/朝向写回固定值 `[-58.5, 69.62, 289.5, yaw 159.6, pitch -18.75]`；`/time set 6000`、`/weather clear`、`/difficulty 0`（09:41 设置，世界内生效；循环中未再发送聊天命令）。
- 固定第一人称静止，不移动角色；60 分钟循环中世界时间自然推进（未逐次重置白天），且重进世界时鼠标捕获导致朝向轻微漂移：位置全程不变，最终朝向 yaw≈159.0、pitch≈+6.6（基线 159.6/-18.75），属场景限制。
- 采样：每 30s 记录 Java 进程 RSS/线程/FD/CPU、nvidia-smi GPU/显存、frames 计数、latency 行数、gui.conf sha；`resources.jsonl` 共 126 样本。

## 循环完成计数（全部成功）
- **GUI 切换 100 次**：10 批 ×10 次 Name tags 点击（间隔 190ms，覆盖界面按住右 Shift 显示），10/10 批成功，单批约 3.8s。
- **世界 20 次**：Esc → Save and Quit to Title → Singleplayer → 同一存档进入，20/20 成功，单次 10.2–11.1s（离开约 5.0s，进入约 5.7–6.1s）。
- **GUI↔游戏 IPC 重连 10 次**：kill `nocturne-gui --overlay` 后用同一 state 重启 GUI；每次新 PID 存活、覆盖界面可显示、游戏继续渲染、ack 更新（设置重放），10/10 成功，单次约 4.6–4.8s。
- 事件记录：`events.jsonl`（20 world_reentry、10 gui_batch、10 gui_reconnect，全部 `ok=true`）。

## 起始/结束资源对比（预热 60s 后基线 vs 循环结束静置 60s 后）
| 指标 | 起始 | 结束 | 增长 |
|---|---|---|---|
| RSS | 1587 MB (1,625,028 KB) | 2249 MB (2,303,272 KB) | **+41.74%** |
| 线程 | 62 | 100 | **+61.29%** |
| FD | 181 | 181 | 0% |
| GPU 显存 | 456 MB | 531 MB | **+16.45%** |
| GPU 利用率 | 5% | 10% | — |
| CPU | 196.3% | 192.5% | — |

轨迹：RSS 1587→2005 MB（前 8 分钟）→2133（20min）→2249（结束），仍在缓慢上升未完全平台；线程 62→71→78→91→93→95→100 持续增长；显存 456→525（前 8min）→531–533 后基本平台；FD 稳定 179–181；`gui.conf` sha 在 GUI 重连瞬间短暂切换（8939…）后恢复原值（1feff0…），无配置损坏。

## 增长原因证据
- `jcmd Thread.print`：共 98 线程，其中 **Netty 47 个**（`Netty Local Client IO #1..#22`、`Netty Server IO #1..#23` 等），约每次世界重进新增 2 个未回收的 Netty IO 线程 → 线程增长 62→100 的直接原因。
- `jcmd GC.heap_info` / `jstat -gc`：Young 651 MB（used 150MB）+ Old 730 MB（used 442MB）已提交约 1381 MB，Metaspace 51 MB；RSS 增长包含 JVM 堆提交扩张及 Netty 线程/direct buffer 原生内存，未在结束时回落。
- 结论：**FAIL**（RSS 增长 41.74% > 15% 阈值；线程持续增长且未回收；显存 +16.45% 后平台）。窗口/订阅/FD 稳定，配置未损坏，崩溃/死锁/卡输入/异常栈 0（`game.log`/`launch.log` 无异常，`gui.log` 0 字节）。
- 限制：场景朝向漂移、昼夜未逐次重置；1.8.9 锚点未做原游戏对照；Netty 线程泄漏与堆扩张未修复（按要求不改源码）。

## 证据
`resources.jsonl`、`events.jsonl`、`frames.jsonl`、`game.log`、`gui.log`、`launch.log`、`threads.txt`、`level.dat.bak`、`summary.md`。
