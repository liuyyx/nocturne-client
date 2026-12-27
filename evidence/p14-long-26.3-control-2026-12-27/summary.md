# P14.3 Fabric 26.3 无 Probe 对照（2026-12-27）

## 结论
**无 Probe 的 Fabric 26.3 同样出现 Netty Local IO 线程累积与资源增长**：10 次世界重进后 `Netty Local IO` **3 → 33（+30，约 3 个/次）**，线程 **72 → 103（+43.06%）**，RSS **2,971 → 3,423 MB（+15.20%）**。因此该累积属于 **Fabric/Minecraft 26.3 集成服务器/Netty 上游行为，不是 Probe 引入**；Probe 长稳中 40 个 `Netty Local IO` 与上游行为一致。Probe 长稳 RSS +109.27% 与本次 +15.20% 幅度不同（基线/重进次数/GUI 周期不同），但无 Probe 已复现增长方向与 Netty 线程分类。

## 环境与方法
- 备份并临时移出 `~/.cache/nocturne-fabric-p00/26.3/probe.jar`（sha256 `bf8ae0d3581ebdce396f93db11af60c4732ec09f429866b257a8de8a93efea8e`）；同 26.3 缓存、同 `/tmp/p14-263/save` 副本、同流程进入世界；`mods.txt` 仅 `fabric-api.jar`，`launch.log` 无 `nocturneprobe`。
- 无 GUI/无 `NOCTURNE_STATE`/无 Probe mod；进入世界后预热 60s 采基线，连续 10 次 Esc→Save and Quit to Title→Singleplayer→同存档进入，每次确认暂停/离世/入世日志与聚焦；结束后静置 60s 采最终样本。
- 10/10 重进成功，单次 9.79–10.31s（均值约 9.97s）；`joined the game` 11 次（初始 1 + 10）、`Stopping server` 10 次、`Saving and pausing game` 10 次；死亡 0、`world tick/render unavailable` 0、FATAL 0。
- 结束后已恢复原 `probe.jar` 并校验 sha256 `bf8ae0d3581ebdce396f93db11af60c4732ec09f429866b257a8de8a93efea8e`；关闭游戏并停止隔离桌面。

## 资源对比（60s 预热基线 vs 10 次重进 + 静置 60s）
| 指标 | 基线 | 最终 | 变化 |
|---|---|---|---|
| RSS | 3,042,288 KB（2,971 MB） | 3,504,724 KB（3,423 MB） | **+462,436 KB / +15.20%** |
| 线程 | 72 | 103 | **+31 / +43.06%** |
| Netty Local IO | 3（#0–#2） | 33（#0–#32） | **+30（约 3 个/次重进）** |
| FD | 244 | 245 | +1（采样 244–247） |
| G1 堆 committed | 1,796,096 KB | 2,107,392 KB | +311,296 KB |
| G1 堆 used | 1,621,784 KB | 1,508,654 KB | −113,130 KB |
| YGC / CGC / FGC | 69 / 40 / 0 | 135 / 74 / 0 | FGC 始终 0 |
| VRAM | 899 MB | 1,058 MB | +159 MB（首进后 1,056–1,058 平台） |

- 逐次重进 RSS：3,235,672（1）→3,303,880（2）→3,310,016（3）→3,323,216（4）→3,332,024（5）→3,385,668（6）→3,392,268（7）→3,416,044（8）→3,433,140（9）→3,478,908 KB（10）→3,504,724（final）。
- 线程基线 67 命名（Netty 3），最终 96 命名（Netty 33）；无 Probe 专属线程。FD 基本稳定（+1，采样波动 3）。
- 与 Probe 长稳对比：无 Probe 10 次重进已出现 **Netty +30** 与 RSS +15.20%；Probe 20 次循环重进 + 预检/GUI 重连后为 Netty 40、RSS +109.27%（基线 1,658 MB、final 3,470 MB）。两者最终 RSS 均约 3.4–3.5 GB，说明工作集/堆增长与 Netty 线程累积均可在无 Probe 环境发生；Probe 是否额外放大 RSS 需等量重进（20 次）对照才能定量拆分，但 Netty 累积与线程增长明确不是 Probe 引入。

## 证据
`evidence/p14-long-26.3-control-2026-12-27/`：
`summary.md`、`events.jsonl`（10 条重进）、`samples.jsonl`（baseline + 10 重进 + final）、`threads-baseline.txt`、`threads-final.txt`、`netty-counts.txt`、`heap-baseline.txt`、`heap-final.txt`、`jstat-baseline.txt`、`jstat-final.txt`、`class-histogram-final.txt`、`launch.log`、`mods.txt`、`probe-backup-hashes.txt`、`probe-restore-hashes.txt`、`runner.log`、`final.png`。
