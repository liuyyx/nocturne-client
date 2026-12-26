# P14.3 对照实验：不加载 probe 的 Forge 1.8.9 世界重进（2026-12-26）

## 方法
- 启动命令：`TEST_SAVE=/tmp/nocturne-prod/game/saves/save-source ./probe/forge189/run.sh`（非 `--product` 分支），隔离桌面内执行；临时 gameDir `/tmp/tmp.7zEH9LrEcD`，无 `mods/` 目录、不加载 `nocturne-probe.jar`；标题页显示 `3 mods loaded`（MCP/Forge/FML）。启动日志：`launch.log`（首行 `Test instance: /tmp/tmp.7zEH9LrEcD`）。
- 同一存档（Reference，和平难度/固定位置继承存档），预热 60s 后做 10 次 Esc → Save and Quit to Title → Singleplayer → 同一存档进入；每次约 26.3s。无 probe、无 FrameLog、无 GUI。
- 采样：每 2 次重进后记录 Java 进程 RSS/线程/FD（`/proc/<pid>/status`）与 Netty 线程数（`jcmd Thread.print` 解析线程名），`samples.jsonl`、`threads.txt`、`reentries.jsonl`（10/10 成功）。

## 结果
| 时点 | RSS | 线程 | Netty 线程 | FD |
|---|---|---|---|---|
| baseline | 1,875,120 KB (1831 MB) | 61 | 9 | 179 |
| after 2 | 1,931,612 KB | 69 | 15 | 180 |
| after 4 | 2,008,536 KB | 75 | 21 | 180 |
| after 6 | 2,050,192 KB | 81 | 27 | 180 |
| after 8 | 2,054,816 KB | 87 | 33 | 180 |
| after 10 | 2,063,332 KB (2015 MB) | 91 | 37 | 180 |

- 增长：RSS **+10.04%**（1831→2015 MB），线程 **+49.18%**（61→91），Netty 线程 9→37（+28，约 2.8/次重进），FD 179→180（稳定）。
- 线程名：`Netty Local Client IO #N`、`Netty Server IO #N` 持续累积（与加载 probe 长稳相同）。
- 日志：`launch.log` 523 行，无异常栈/崩溃/OutOfMemory（0 命中）。

## 结论
- **不加载 probe 也出现 Netty 线程随世界重进累积和 RSS 增长**，与加载 probe 长稳结果同量级/同方向（probe 长稳 20 次重进 + GUI/reconnect：线程 62→100、Netty 约 +38、RSS +41.7%；本对照 10 次重进：线程 61→91、Netty +28、RSS +10.0%）。Netty IO 线程泄漏属于 Forge 1.8.9 / Minecraft 上游行为，**不是 probe 引入**；RSS 增长两者均有（堆扩张 + 线程/原生内存），probe 长稳因多 10 次重进、100 次 GUI 操作和 10 次 GUI 重启而幅度更大。

## 证据
`evidence/p14-long-control-2026-12-26/summary.md`、`samples.jsonl`、`threads.txt`、`reentries.jsonl`、`launch.log`、`game.log`。
