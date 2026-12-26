# P14.1 Fabric 1.16.5 锚点 Round2 抖动复测（2026-12-27）

## 环境与配置
- 复用原锚点存档：`/tmp/p14-1165/save`（`level.dat` sha256 `a388e353de524c7d3c8bb0a4648d6bc0337dffd95ffe1a3580a01067bd3f32d1`，副本 `world-level.dat` 同哈希）；当前 `~/.cache/nocturne-fabric-p00/1.16.5/probe.jar`（213439B，sha256 `22257a46a11eba35417c3bf5aea87fa223a09ddab138123ec791a8ff9193963d`；原锚点记录为 22608B 最小 FrameLog 构建，原 jar 未留存）；1.16.5 缓存、Java 8、`prime-run` 硬件 GL、960×600 窗口。
- 场景未改：实际 viewport `[624,372]`、相机 `[-51.5, 82.62, -169.5, yaw 0, pitch 0]`、FOV 70（首帧初始化除外，第 100 帧起一致）；世界 `New World` 出生点树顶，第一人称静止；未执行 F8/时间/难度命令；`NOCTURNE_FIXTURE` 未设。
- 运行：`TEST_SAVE=/tmp/p14-1165/save PROBE_JAR=... NOCTURNE_FRAMES=<evidence>/roundN-frames.jsonl NOCTURNE_SESSION=p14-1165-rerun-rN probe/fabric/1.16.5/run.sh <cache>/1.16.5`；1.16.5 忽略 `--quickPlaySingleplayer`，每轮手动 Singleplayer→Reference→Play Selected World。
- 每轮首帧起 60s 预热 + 120s 采样，`benchmark.py <frames> --warmup 60 --sample 120`；Round2/3 同时采集 `jstat -gc` 与 `/proc/loadavg`，Round3 采集资源（CPU/RSS/GPU/VRAM）。

## 三轮结果（重测）
| 轮次 | 采样帧数 | FPS | P50 ms | P95 ms | P99 ms | max ms | >50ms |
|---|---|---|---|---|---|---|---|
| 1 | 5575 | 44.0 | 22.730 | 26.539 | 28.822 | 53.857 | 1 |
| 2 | 6039 | 48.1 | 20.771 | 25.436 | 27.910 | 49.700 | 0 |
| 3 | 6356 | 54.6 | 18.317 | 26.276 | 29.514 | 52.506 | 5 |

`summary.json`：P95 中位数 **26.276 ms**，最差轮 **26.539 ms**（3 轮）。

## 对比原证据与 Round2 结论
- 原 Round2：P95 24.991ms、P99 64.194ms、max **196.078ms**、**112 帧 >50ms**、FPS 65.1；本次 Round2：P95 25.436ms、P99 27.910ms、max **49.700ms**、**0 帧 >50ms**、FPS 48.1。
- **Round2 严重抖动未复现**：无 112 帧长帧突发，无 ~196ms 尖峰；Round1/3 仅 1/5 帧略超 50ms（max 52.5–53.9ms），远低于原 112 帧/196ms。
- **GC/调度线索（Round2）**：`jstat -gc` 55 次采样（约 110s）：Young GC 8 次、总 YGCT +0.157s、平均暂停 **19.6ms**；**Full GC 0 次**；Old 区 342.4→346.3MB；无 GC 尖峰。宿主 loadavg 采样 95 点：min 3.31 / mean **4.78** / max 5.97（Round3：12 次 Young GC，平均 19.9ms，Full GC 0，loadavg mean 4.14 / max 6.09）。
- **Round3 资源**：RSS 2471–2491MB，CPU max 253.8%，GPU 9%，VRAM 433MB，线程 max 61，FD 197。
- 日志：三轮各 93 行，仅既有 OpenAL/flite 无声卡错误；无产品异常/崩溃/死锁/GC 溢出。
- **基线差异**：本次所有轮次 P50/FPS（18–23ms / 44–55 FPS）低于原锚点 R1/R3（12.7–12.9ms / 75–77 FPS），P95（25–26ms）接近原 Round2 而非原 R1/R3（15–17ms）；与当前 probe.jar 为共享 Presenter Host（213KB vs 原 22.6KB 最小 FrameLog 构建）及宿主 loadavg 4–6 有关，绝对数值不可直接对比。但 Round2 特征性 112 帧/196ms 尾部抖动在本次 3 轮均未出现，且无 Full GC/异常/加载尖峰证据。

## 结论
**PASS（Round2 抖动未复现）**：原 Round2 112 帧 >50ms / max 196ms 在同等场景、同存档、60s+120s×3 轮中未复现；仅见 0–5 帧 ~50–54ms 轻微长帧，GC 无 Full GC（Young 平均 ~20ms），无产品异常。建议通过 P14.1 待查项；若需严格对比原始绝对 FPS/P95，应找回原 22608B 最小 probe.jar 或补做一次无采样器开销的 A/B。

## 未覆盖/限制
- 原 22608B 最小 probe.jar 未留存，未做原 jar/当前 jar 同轮 A/B；本次当前 jar 绝对基线较慢。
- Round1 未采集 jstat/资源（采样器 PID 误指向僵尸 java 进程；仅 Round2/3 GC 与 Round3 资源完整）。
- 未做逐进程/逐核 CPU 剖析与更长时间采样（每轮仅 120s 采样窗口）；仅 `prime-run` 硬件 GL。

## 证据
`evidence/p14-anchor-1.16.5-rerun-2026-12-27/`：`summary.md`、`summary.json`、`round{1,2,3}-frames.jsonl`、`round{1,2,3}-stats.json`、`round{1,2,3}-launch.log`、`round2-jstat.log`、`round3-jstat.log`、`round2-load.log`、`round3-load.log`、`round3-resources.json`、`hashes.txt`、`world-level.dat`。
