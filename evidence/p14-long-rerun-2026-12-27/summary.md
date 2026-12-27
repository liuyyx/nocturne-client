# P14.3 清理后长稳复测（Forge 1.8.9 产品模式，2026-12-27）

## 环境与场景
- 独立临时目录 `/tmp/p14-long-rerun/{state,game}`（未污染原 `/tmp/nocturne-prod` 与旧证据）；存档复制自 `/tmp/nocturne-prod/game/saves/save-source`；state 配置复制自产品 state（`gui.conf` 基线 sha256 `8939a72c69a9a9ca30ca0e3ea8c5a0dad7c562f739eb163c803805c3149b3b17`）。
- 当前产品 `probe.jar`（`probe/forge189/run.sh --product` 自动构建）+ `gui/target/debug/nocturne-gui --overlay`，硬件 GL（prime-run）；`NOCTURNE_FRAMES=<evidence>/frames.jsonl`；`NOCTURNE_FIXTURE` 未设。
- 进入世界后通过聊天命令固定场景：`/tp NocturneTest -58.5 69.62 289.5 159.6 -18.75`、`/time set 6000`、`/weather clear`、`/difficulty 0`（世界内生效；循环中未再发送命令）。固定第一人称静止；随世界时间/重进朝向轻微漂移属原场景限制。
- 预热 60s 后采基线；循环 60 分钟（3600s）按原节奏（每 180s：world_reentry→+50s gui_batch→+110s gui_reconnect；后 10 次仅 world_reentry 每 180s）；循环结束静置 60s 后采最终样本；资源每 30s 采样（`resources.jsonl` 122 行：1 baseline +120 loop +1 final）。

## 事件计数
| 事件 | 计划 | 成功 | 备注 |
|---|---|---|---|
| 世界进出 | 20 | **20/20** | Esc→Save and Quit→Singleplayer→同存档进入；单次 8.5–8.7s（leave ~3.0s, enter ~5.5s） |
| GUI 切换（Name tags 点击） | 100（10×10） | **10/10 批修正后通过** | 见下方“偏差说明”：循环内 10 批点错坐标（0 次切换）；循环后以正确坐标 (378,93) 补做 10×10，每批 `latency_delta=10`（共 +100，latency 275→375）、sha 不变，`events_gui_fix.jsonl` 10/10 ok |
| GUI↔游戏 IPC 重连 | 10 | **10/10 功能成功** | 每次新 PID 存活、runtime 新 session、ack 收敛 active、覆盖界面可显示；原始事件中 4 次 `frames_ok=false` 系 FrameLog 64KB 缓冲未 flush 的文件大小假阴性，按相邻采样 frame_count 均增长 +1155~1391 帧 |

- 偏差说明：循环内 `gui_batch_1..10` 使用旧坐标 (140,101)，当前 GUI 布局 Name tags 复选框位于 (378,93)，实际未切换（`latency.jsonl` 循环内无 names 额外请求）；事件记录仅校验了 overlay_shown+sha。循环结束后立即补做 10 批×10 次正确点击，逐批验证 latency 行 +10、gui.conf sha 不变（`events_gui_fix.jsonl`）。因此 100 次 GUI 切换为“功能已验证、但未在 60 分钟循环内交错执行”，是本次主要方法偏差。

## 资源对比（预热后基线 vs 循环 60 分钟 + 静置 60s 后）
| 指标 | 基线 | 最终 | 变化 | 阈值/判断 |
|---|---|---|---|---|
| RSS | 1,362,552 KB (1330 MB) | 1,808,264 KB (1766 MB) | **+445,712 KB / +32.71%** | **>15% 超阈值**（峰值 2,275,704 KB @t≈3300s，静置后回落至 1808 MB） |
| 线程 | 57 | 97 | **+40 / +70.18%** | 持续增长未回落 |
| FD | 181 | 181 | 0% | 稳定 |
| GPU 显存 | 482 MB | 517 MB | +35 MB / +7.26% | <15%；循环前段 458–466MB，t≈3300s 后 517MB 平台 |
| GPU 利用率 | 12% | 11% | — | 稳定（循环内 8–12%） |
| CPU | — | 186.5% | — | 循环内约 182–195%，稳定 |
| gui.conf sha | `8939a72c69a9…` | 同基线 | 0 变化 | 122/122 样本一致，最终 sha 与基线一致，无配置损坏 |

- 轨迹：RSS 1330→1918MB（5min）→2010（10min）→2080（20min）→2118（35min）→2176（40min）→2276（55min）→1808MB（最终静置）；线程 57→63→70→78→85→89→94→97；显存 482→460（早期回落）→464–466 平台→517（末段）；FD 恒 181。
- 结束 `jcmd Thread.print`：95 个命名线程，其中 **Netty 46 个**（`Netty Server IO #1..#24` 24 + `Netty Local Client IO #1..#22` 22）；其余含 GC task 15、Chunk Batcher 2、Server thread 1、**Nocturne settings 1**、Nocturne/Probe/Overlay 无持续增长线程。线程增长 +40 与 Netty 线程组规模一致 → 上游 Forge 1.8.9 集成服务器每次世界重进新增未回收 Netty IO 线程（与旧 P14.3 的 47 Netty 线程模式一致）。
- 堆/GC：`jcmd GC.heap_info` Young total 171MB (used 77MB) + Old total 586MB (used 399MB) + Metaspace 53MB；`jstat -gc` 累计 YGC 1627 / YGCT 10.18s，FGC 90 / FGCT 14.32s，GCT 24.50s。RSS 增长包含堆提交/保留、Netty direct buffer 与线程栈原生内存；无 Probe 专属泄漏线程。

## 日志与稳定性
- 崩溃/死锁/卡输入/配置损坏：**0**（20/20 世界进出、10/10 重连、修正 10/10 GUI 批次；覆盖界面可显示/聚焦，输入正常，gui.conf sha 全程稳定）。
- `gui.log` 0 字节；`launch.log` 1736 行 / `game.log` 1735 行，无产品异常栈/panic/FATAL；仅既有 FML 签名提示、OpenAL/flite 无声卡与离线认证告警。`frames.jsonl` 46.6MB，最终 frame_count 159,519。
- 已关闭游戏 Java 与 GUI 进程，隔离桌面 stopped。

## 结论
**FAIL（资源阈值未过；与旧 P14.3 同属上游 Forge 1.8.9 Netty/堆增长限制）**
- RSS 增长 **+32.71%** 超过 15% 阈值；线程 **+70.18%**（57→97）且未回收，`jcmd` 证实主要为 **46 个 Netty 线程**（世界重进累积）；显存 +7.26%（<15%，末段平台）；FD 0 增长；配置 sha 全程稳定；崩溃/死锁/卡输入/配置损坏 0。
- 相比旧 P14.3（RSS +41.74%、线程 62→100、Netty 47、显存 +16.45%），RSS 增幅与显存增幅下降，但线程/Netty 增长模式仍复现，未达到 PASS 门槛；属上游 Forge 1.8.9 集成服务器 Netty 静态线程组未释放 + JVM 堆/原生内存增长，Probe/Overlay 自身无持续增长线程。未做无 Probe 原版 1.8.9 对照（旧证据亦无），建议如需定责补一次无 Probe 60 分钟对照。

## 未覆盖/限制
- 循环内 GUI 切换坐标偏差（循环后补测 100 次，功能通过但未交错在 60 分钟内）；
- 重连 `frames_ok` 受 FrameLog 64KB 缓冲影响（已用 frame_count 增量复核）；
- 未做无 Probe 原版 1.8.9 对照；未做逐进程 CPU/内存细分剖析；世界时间自然推进/朝向轻微漂移；仅硬件 GL prime-run；单次 60 分钟样本。

## 证据
`evidence/p14-long-rerun-2026-12-27/`：`summary.md`、`events.jsonl`（40 条循环事件）、`events_gui_fix.jsonl`（修正 10 批 GUI 切换）、`resources.jsonl`（122 样本）、`frames.jsonl`、`threads.txt`、`heap-info.txt`、`jstat-final.txt`、`latency.jsonl`（375 行）、`gui.log`、`game.log`、`launch.log`、`gui.conf.baseline`、`gui.conf.final`、`gui-conf-sha.txt`、`runner.log`。
