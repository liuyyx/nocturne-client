# P14.1 Fabric 1.16.5 旧架构基准（2026-12-27）

## 构建与口径
- 旧架构 jar：`/tmp/nocturne-old-1165/probe.jar`，131518B，sha256 `cb03e991c0ef58163db0b690add488e19f78604dc1905e5f9edf242c46c511b9`。来源：`git archive 796fedbf` 导出 `probe/fabric/1.16.5/{Host,HudOverlay,WorldOverlay,KillAuraOverlay,ScaffoldOverlay,StealerOverlay,InvManagerOverlay}.java` 构建（无 `probe/host` Presenter；临时仅改 `probe/fabric/build.sh` 输出路径避免覆盖缓存 jar）。构建 exit=0，仅 source/target 8 warnings；详见 `oldarch-build-info.txt`、`oldarch-build.log`。**不是**丢失的 12-26 22608B 最小 FrameLog jar。
- 对照当前共享/优化架构：`a32d009a0471e2374c42f8b14f60eaff0f5926f173738bb323792acb42c5547b`，186624B；测后已恢复至 `~/.cache/nocturne-fabric-p00/1.16.5/probe.jar`（见 `hashes.txt`）。优化前共享重测为 `22257a46…` 213439B；原最小 jar 为 22608B。
- 场景/存档同 `p14-anchor-1.16.5-rerun-2026-12-27`：`/tmp/p14-1165/save`（`level.dat` sha256 `a388e353…`）；1.16.5 缓存、Java 8、`prime-run` 硬件 GL、960×600 窗口；`NOCTURNE_FIXTURE` 未设。每轮 `TEST_SAVE=/tmp/p14-1165/save PROBE_JAR=… NOCTURNE_FRAMES=<evidence>/roundN-frames.jsonl NOCTURNE_SESSION=p14-1165-oldarch-roundN`；1.16.5 手动 Singleplayer→Reference→Play Selected World。
- 场景一致：实际 viewport `[624,372]`、相机 `[-51.5, 82.62, -169.5, yaw 0, pitch 0]`、FOV 70（第 100 帧起；首帧初始化除外），三轮一致；存档/场景未改。每轮首帧起 60s 预热 + 120s 采样（`benchmark.py --warmup 60 --sample 120`）；同时采 `jstat -gc` 与 2s 资源样本。

## 三轮结果
| 轮次 | 采样帧数 | FPS | P50 ms | P95 ms | P99 ms | max ms | >50ms |
|---|---|---|---|---|---|---|---|
| 1 | 6823 | 61.1 | 16.374 | **26.509** | 42.549 | 54.947 | 3 |
| 2 | 5604 | 45.0 | 22.239 | **29.288** | 47.428 | 75.377 | 13 |
| 3 | 5739 | 44.7 | 22.369 | **26.425** | 32.090 | 70.930 | 7 |

`summary.json`：P95 中位数 **26.509 ms**，最差轮 **29.288 ms**（3 轮）。

## 对比（旧架构 vs 共享优化 vs 共享优化前重测 vs 原最小 jar）
| 指标 | 旧架构（3 轮） | 共享优化（3 轮） | 共享优化前重测（3 轮） | 原最小 jar（3 轮） |
|---|---|---|---|---|
| P95 中位数 | **26.509 ms** | 26.416 ms | 26.276 ms | 16.770 ms |
| P95 最差轮 | **29.288 ms** | 26.882 ms | 26.539 ms | 24.991 ms |
| 各轮 P95 | 26.509 / 29.288 / 26.425 | 26.100 / 26.416 / 26.882 | 26.539 / 25.436 / 26.276 | 16.770 / 24.991 / 15.298 |
| 各轮 max | 54.95 / 75.38 / 70.93 | 63.73 / 49.91 / 50.68 | 53.86 / 49.70 / 52.51 | 93.71 / 196.08 / 23.70 |
| >50ms | 3 / 13 / 7 | 5 / 0 / 1 | 1 / 0 / 5 | 3 / 112 / 0 |
| FPS | 61.1 / 45.0 / 44.7 | 52.2 / 48.2 / 44.9 | 44.0 / 48.1 / 54.6 | 75.3 / 65.1 / 77.0 |

- **旧架构与共享优化版基本持平**：P95 中位数 26.509ms 较共享优化 26.416ms 高 0.093ms（+0.35%），较优化前共享重测 26.276ms 高 0.233ms（+0.9%）。旧架构最差轮 29.288ms 来自 Round2（13 帧 >50ms、max 75.4ms）；旧架构 Round1/3 P95 26.51/26.42ms 与共享版各轮 26.10–26.88ms 处于同一区间，未见共享 Presenter 架构带来可测 P95 开销。
- **相对原最小 jar 的差距仍在**：旧架构 P95 中位数较原 22608B 最小 jar 16.770ms 高约 **+58.1%**；该差距已存在于未引入共享模块的旧架构构建中，因此不能归因于共享 Presenter/模块化本身；但旧架构 jar 仍为 131518B（Host+旧 Overlay），并非丢失的 22608B 最小 jar，无法做同轮 A/B 归因。
- GC（`jstat -gc`，88/88/89 行）：每轮 Young GC 12–13 次，平均暂停 17.3 / 19.5 / 24.1ms；**Full GC 0 次**；Old 使用 330.1→346.9 / 390.8→393.2 / 339.1→345.0MB。
- 资源（2s 采样，每轮 84 样本）：Round2 RSS 2436–2468MB、线程 59、FD 198、CPU max 223.9%、GPU 13%、VRAM 487MB；Round3 RSS 2402–2427MB、线程 61、FD 198、CPU max 216.8%、GPU 8%、VRAM 487MB。Round1 资源采样器失败（`/proc/1900140/status` FileNotFoundError，进程退出后采样；见 `round1-resources.err`），Round1 仅 `jstat` 完整。
- 日志：仅既有离线 Realms `SignedJWT` 认证失败与 OpenAL `Error starting SoundSystem`（无音频设备）；无产品异常/崩溃/`world tick unavailable`/`world render unavailable`/`product trajectory read failed`。

## 结论
**PASS（旧架构基准完成，未显示共享架构开销）**：旧架构 P95 中位数 26.509ms、最差轮 29.288ms，与共享优化版 26.416/26.882ms 基本持平，未发现共享模块引入额外 P95 开销；相对原最小 jar 16.770ms 的 +58.1% 差距在旧架构构建中已存在，但旧 jar 并非最小 jar，不能据此做最终归因。Round2 长帧（13 帧 >50ms）与 max 75ms 为单轮波动，无 Full GC、无产品异常。

## 未覆盖/限制
- 丢失的 22608B 最小 jar 未留存，未做旧架构/当前 jar/最小 jar 同轮 A/B；旧架构为 131518B pre-shared 构建（非最小 jar）。
- Round1 资源（RSS/CPU/GPU）采样缺失，仅 jstat 完整；Round2/3 资源完整。
- 未同步记录宿主 loadavg；仅 3 轮 ×120s 采样、`prime-run` 硬件 GL。

## 证据
`evidence/p14-anchor-1.16.5-oldarch-2026-12-27/`：`summary.md`、`summary.json`、`round{1,2,3}-frames.jsonl`、`round{1,2,3}-stats.json`、`round{1,2,3}-jstat.log`、`round{2,3}-resources.json`、`round1-resources.err`、`round{1,2,3}-launch.log`、`round{1,2,3}-end-epoch.txt`、`runner.log`、`hashes.txt`、`oldarch-build-info.txt`、`oldarch-build.log`。
