# P14.1 Fabric 1.16.5 锚点基线（2026-12-26）

## 准备与构建
- `python3 -B probe/fabric/1.16.5/prepare.py ~/.cache/nocturne-fabric-p00 ~/.minecraft`：成功（167s；`assets/classpath/client.jar/game.json/libraries/mods`，日志 `prepare.log`）。
- 无 probe 基线运行：`probe/fabric/1.16.5/run.sh <cache>/1.16.5`（Java 8、prime-run、960×600），临时实例 `/tmp/tmp.mUWY9vERK7`（`baseline-launch.log`）；手动 Singleplayer → Create New World（默认世界）→ 进入后 Esc → Save and Quit to Title 保存。
- 存档：将 `/tmp/tmp.mUWY9vERK7/saves/New World` 复制到 `/tmp/p14-1165/save`（`world-level.dat` 存档副本；原临时实例未复用）。
- 构建：`bash probe/fabric/build.sh <cache>/1.16.5 /tmp/tmp.mUWY9vERK7` 成功；`probe.jar` 12-26 11:31 构建（22608 字节，含 `FrameLog.class`/`Host.class`）。
- 运行：`TEST_SAVE=/tmp/p14-1165/save PROBE_JAR=.../1.16.5/probe.jar NOCTURNE_FRAMES=<绝对路径> probe/fabric/1.16.5/run.sh <cache>/1.16.5`；1.16.5 不支持 quickplay，每轮手动 Singleplayer → 选存档 → Play Selected World。日志：`round{1,2,3}-launch.log`。

## 场景
- 新建默认世界（随机种子、Survival、默认难度 Normal、默认时间白天），玩家出生在树顶附近，第一人称静止；实际相机 `[-51.5, ~82.62, -169.5, yaw 0, pitch 0]`，逻辑 viewport `624×372`，FOV≈70，未执行 F8 归位/时间/难度命令（世界本身白天、未受攻击）。
- 与 1.8.9（固定原存档/1248×743）、1.21.11/26.3（P00 盔甲架/416×248）场景/分辨率不同，**不可直接比较绝对值**。

## 三轮结果（60s 预热 + 120s 采样）
| 轮次 | 帧数 | FPS | P50 ms | P95 ms | P99 ms | max ms | >50ms |
|---|---|---|---|---|---|---|---|
| 1 | 9031 | 75.3 | 12.895 | 16.770 | 28.091 | 93.711 | 3 |
| 2 | 7806 | 65.1 | 13.733 | 24.991 | 64.194 | 196.078 | 112 |
| 3 | 9244 | 77.0 | 12.681 | 15.298 | 16.749 | 23.703 | 0 |

`benchmark.py --summarize`（`summary.json`）：**P95 中位数 16.770 ms，最差轮 24.991 ms**（3 轮）。Round2 出现明显长帧抖动（112 帧 >50ms、max 196ms，FPS 降至 65），其余两轮稳定（P95 15.3–16.8ms，0–3 帧 >50ms）；原因未定位（宿主/桌面调度波动可能）。三轮相机/viewport 一致。

## 资源
- Round1：RSS 2429–2465 MB，CPU 130.0%，GPU 9%，显存 766 MB，线程 53，FD 197。
- Round2：RSS 2426–2445 MB，CPU 138.4%，GPU 10%，显存 431 MB，线程 54，FD 197。
- Round3：RSS 2441–2493 MB，CPU 160.4%，GPU 8%，显存 429 MB，线程 54，FD 197。

## 日志
- 无 FATAL/崩溃/死锁；仅离线环境 Realms 认证失败与 OpenAL 设备打开失败（无声卡），不影响运行。

## 证据
`evidence/p14-anchor-1.16.5-2026-12-26/`：`summary.md`、`round{1,2,3}-frames.jsonl`、`round{1,2,3}-stats.json`、`round{1,2,3}-resources.json`、`summary.json`、`round{1,2,3}-launch.log`、`baseline-launch.log`、`prepare.log`、`build.log`、`world-level.dat`。
