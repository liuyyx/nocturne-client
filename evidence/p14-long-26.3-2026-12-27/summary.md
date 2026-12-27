# P14.3 Fabric 26.3 替代锚点 60 分钟长稳（2026-12-27）

## 结论
**FAIL** — 26.3 操作全部完成且无崩溃/死锁/卡输入/配置损坏，但资源与功能门槛未过，当前**不能作为 P14.3 Linux 替代锚点**：
- RSS **1,658 MB → 3,470 MB（+109.27%）**，远超 15% 阈值；G1 堆提交扩到 2.95 GB（used 1.86 GB），无 Full GC，需进一步分配证据/无 Probe 对照复测。
- 线程 **78 → 107（+37.18%）**；结束时 `jcmd Thread.print` 有 **40 个 `Netty Local IO #0..#39`** 线程，证实 Fabric 26.3 同样存在世界重进后的 Netty 本地 IO 线程未回收累积（与 Forge 1.8.9 同类上游问题）。
- 功能缺口：26.3 Host 未实现 Right Shift overlay-key 轮询（见偏差），物理右 Shift 不能唤起覆盖界面；Fabric Host 未调用 `Settings.logLatency`，无 `latency.jsonl`。

## 环境与场景
- 26.3 缓存 + 当前共享 `probe.jar`（sha256 `bf8ae0d3581ebdce396f93db11af60c4732ec09f429866b257a8de8a93efea8e`，190301B）+ 既有 `/tmp/p14-263/save`（临时工作目录升级副本）+ `gui/target/debug/nocturne-gui --overlay`；未设 `NOCTURNE_FRAMES`/`NOCTURNE_FIXTURE`。
- 临时 state `/tmp/p14-long-263/state`；进入世界后固定 P00 室内场景（0.5, 4.0, 0.5，第一人称静止，Right/Left 盔甲架，Name Tags 开启）。新进程进入世界后预热 ≥60s 再采基线。
- 循环 3600s：每 180s 执行 `world_reentry`（前 10 批再加 `+50s gui_batch`、`+110s gui_reconnect`）；循环后静置 60s 采最终样本。资源每 30s 采样，共 121 行（baseline 1 + loop 119 + final 1；3600s 边界样本未采）。

## 事件计数
| 事件 | 计划 | 成功 | 说明 |
|---|---|---|---|
| 世界进出 | 20 | **20/20** | Esc→Save and Quit to Title→Singleplayer→同存档进入；单次 6.87–11.97s（均值 8.5s），每次确认暂停日志、标题就绪、入世日志、无死亡、ack 正常 |
| GUI 切换（Name tags） | 100（10×10） | **100/100** | 每批 10 次点击，revision 连续 +1、值 false/true 交替、最终 names=true；100/100 ack 收敛；10/10 批 `gui.conf` sha 不变 |
| GUI↔游戏 IPC 重连 | 10 | **10/10** | 每次新 PID、runtime 新 session、25 项设置重发后 ack 收敛 0.0–0.1s、覆盖界面显示/隐藏正常、sha 不变 |

- `events.jsonl` 40 条全部 `ok=true`；无失败事件。
- `gui.conf` baseline/final sha256：`d6a443a4718ecb614d1133bc5f0efd567e151f0fbde3768fb28372ee405c7885`；121/121 样本 sha 前缀 `d6a443a4718e` 一致，配置无损坏。

## 偏差与未覆盖项
1. **物理右 Shift 未验证（Host 缺口）**：`probe/fabric/26.3/Host.java` 无 overlay-key 轮询，也未调用 `settings.overlay()`（仅 Forge `Probe.java` 调用；缓存 `probe.jar` 的 `javap nocturne.Host` 同样无）。实测按 Right Shift 不弹出覆盖界面。为继续验证 GUI/IPC，改用共享桥 `hold` 文件 `open/closed` 注入，并在 X11 `:3` 保持 Shift 状态以通过 GUI shift guard；GUI 显示/隐藏/点击/重连均由该方式验证。替代锚点若需真实右 Shift，需补 Fabric Host overlay-key 支持。
2. **无 latency.jsonl**：Fabric Host 未调用 `Settings.logLatency`，state 下不存在 `latency.jsonl`；每批改为验证 ack 收敛与 sha。`events.jsonl` 中 `ack_ms`（中位 341ms，P95 373ms）包含合成输入的 move 150ms + hold 80ms + wait 80ms，**不是产品延迟**，不可与 Forge `latency.jsonl` 直接比较。
3. 未做无 Probe 原版 26.3 对照；未做逐版本/逐次重进的内存剖析；资源仅单次 60 分钟样本；GPU 为共享 `nvidia-smi` 采样（基线 VRAM 偏高）。

## 资源对比（基线 vs 循环 60 分钟 + 静置 60s）
| 指标 | 基线 | 最终 | 变化 | 判断 |
|---|---|---|---|---|
| 游戏 RSS | 1,698,128 KB（1,658 MB） | 3,553,728 KB（3,470 MB） | **+1,855,600 KB / +109.27%** | **>15% 阈值，FAIL**；峰值 3,555,512 KB |
| 游戏线程 | 78 | 107 | **+29 / +37.18%** | **FAIL**；循环中 59–114；结束含 **40 个 Netty Local IO** |
| FD | 238 | 238 | 0（范围 238–239） | 稳定 |
| GPU 利用率 | 12% | 30%（末次瞬时） | 均值 17%（6–39%） | — |
| 显存 VRAM | 1,442 MB | 1,047 MB | −395 MB（−27.39%；范围 931–1,495） | 无向上增长（共享 GPU 采样） |
| CPU | — | 119.9%（末次） | 均值 164.2%（92.2–230.3%） | — |
| GUI RSS | 336,812 KB（329 MB） | 550,100 KB（537 MB） | 新 PID（重连重启；首进程 329 MB） | 非同一进程泄漏；线程恒 48 |
| GUI 线程 | 48 | 48 | 0 | 稳定 |

- 轨迹：RSS 1,658 MB（基线）→2,526（5m）→2,925（10m）→3,081（20m）→3,323（30m）→3,390（40m）→3,466（50m）→3,470 MB（final）；线程 78→93（10m）→113（30m）→107（final）。
- 分配证据：最终 `jcmd GC.heap_info` G1 **committed 2,951,168K / used 1,857,237K / reserved 3,145,728K**；`jstat -gc` YGC 241/YGCT 7.88s、**FGC 0**、CGC 148/CGCT 2.13s。`class-histogram.txt` 前 25 类为 DataFixer `Sum/Product/Tag/Func/TypedOptic` 类型图、`byte[]`/`long[]`/`Object[]` 与 `BakedQuad`，未见 Nocturne/Probe 类。RSS 增长包含 JVM 堆扩展与原生/Netty 内存，未做无 Probe 对照，不能全部归因于 Probe。
- 线程分类：最终 107 线程（103 命名 + 4 未命名）中 **Netty Local IO #0..#39 = 40**；其余含 GC/G1 线程 22（GC Thread 15 + G1 7）、Worker-Main 19、Render/Server/Nocturne settings/Sound engine 各 1；无 Nocturne 专属持续增长线程。20 次世界重进后 40 个 Netty 本地 IO 线程未回收，说明 26.3 并非“无 Netty 累积”锚点。

## 日志与稳定性
- 崩溃/死锁/卡输入/配置损坏：**0**；40/40 事件成功；每次入世无死亡（`fell out of the world` 0）。
- `world tick unavailable` 0、`world render unavailable` 0、`product trajectory read failed` 0、FATAL 0。
- `game.log` 1326 行；11 条 ERROR / 37 条 Exception 均为既有离线/资源环境告警：离线认证 401、`Couldn't set icon` 缺失可选资源、narrator flite、OpenAL 无设备、mob spawner 资源缺失、Realms 离线认证；无产品异常栈。
- `gui.log` 1540 字节，仅 MESA-EGL DRI3 软件 XWayland 告警；无 panic。
- 已关闭游戏 Java/GUI 进程并停止隔离桌面。

## 证据
`evidence/p14-long-26.3-2026-12-27/`：
`summary.md`、`analysis.txt`、`details.txt`、`extra.txt`、`runner.log`、`threads.txt`、`heap-info.txt`、`class-histogram.txt`、`jstat-final.txt`、`latency-unavailable.txt`、`gui-conf-sha.txt`、`gui.conf.baseline`、`gui.conf.final`、`game.log`、`gui.log`、`final.png`、`hashes.txt`、`save-level.dat.bak`。

### 证据收尾说明（重要）
- 60 分钟循环结束后，在追加外部延迟测量脚本时误再次导入 `run_263.py`，其模块顶层把完整 `events.jsonl`（40 条含 revision/ack_ms/时长）与完整 `resources.jsonl`（121 条）截断为空；**上述汇总数字均在截断前由脚本实测计算并保存在 `analysis.txt`/`details.txt`/`extra.txt`**。
- 已从 `runner.out` 重建 `runner.log` 与最小 `events.jsonl`（40 条：type/ok/offset_s/wall，均 ok=true）；从 `extra.txt` 重建 14 条里程碑样本 `resources-milestones.jsonl` 并写入 `resources.jsonl`；`threads.txt`、`heap-info.txt`、`class-histogram.txt`、`jstat-final.txt`、`game.log`、`gui.log`、`gui.conf.*`、`gui-conf-sha.txt`、`final.png`、`hashes.txt`、`save-level.dat.bak` 完整未受影响。详见 `evidence-loss-note.txt`。
