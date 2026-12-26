# P14.1 Fabric 26.3 锚点基线（2026-12-26）

## 准备与构建
- `python3 -B probe/fabric/prepare.py 26.3 ~/.cache/nocturne-fabric-p00 ~/.minecraft --skip-optional-assets`：成功（`26.3 90 verified; Java 25 assets 34 optional_skipped True`，21s；复用 `~/.minecraft` 缓存，跳过可选资源）。
- `bash probe/fabric/build.sh ~/.cache/nocturne-fabric-p00/26.3`：成功，`probe.jar` 12-26 11:12 构建（21984 字节，JDK 25，含 `nocturne/FrameLog.class` 与 `nocturne/Host.class`）。
- 启动：`env -u WAYLAND_DISPLAY probe/fabric/run.sh <cache>/26.3`（prime-run 硬件 GL，Java 25，960×600）；`TEST_SAVE=/tmp/p14-263/save`（1.21.11 reference 存档副本，原缓存存档未污染），`PROBE_JAR=.../26.3/probe.jar`、`PROBE_QUICKPLAY=1`、`NOCTURNE_FRAMES` 绝对路径、`NOCTURNE_SESSION=p14-263-rN`。
- 每轮新 `$work` 首次出现 Welcome 界面 → Continue；1.21.11 存档升级确认 “I Know What I'm Doing!” → “Upgrading World Completed / Yes” 后进入世界（3 轮均相同流程）。`--quickPlaySingleplayer` 在 Welcome/升级确认后自动接续进入世界。

## 场景
- 升级后的 P00 盔甲架场景（Right/Left/Hidden），第一人称静止，实际相机 `[0.5, ~5.62, 0.5, yaw 0, pitch 0]`，逻辑 viewport `416×248`，FOV≈70，约 30fps；未修改难度/时间（存档继承，室内场景）。
- 与 1.21.11 锚点同场景/同 viewport（1.21.11 P95 36.45ms）；与 1.8.9 场景/分辨率/窗口不同，不可直接比较。

## 三轮结果（60s 预热 + 120s 采样）
| 轮次 | 帧数 | FPS | P50 ms | P95 ms | P99 ms | max ms | >50ms |
|---|---|---|---|---|---|---|---|
| 1 | 3600 | 30.0 | 33.168 | 35.740 | 36.178 | 42.868 | 0 |
| 2 | 3597 | 30.0 | 33.383 | 35.313 | 35.923 | 85.190 | 4 |
| 3 | 3600 | 30.0 | 33.647 | 34.981 | 35.281 | 40.107 | 0 |

`benchmark.py --summarize`（`summary.json`）：**P95 中位数 35.313 ms，最差轮 35.740 ms**（3 轮）；三轮相机/viewport 唯一一致。

## 资源
- Round1：RSS 3020–3072 MB，CPU 96.0%，GPU 28%，显存 895 MB，线程 71，FD 235。
- Round2：RSS 2963–2970 MB，CPU 93.0%，GPU 8%，显存 841 MB，线程 79，FD 235。
- Round3：RSS 2955–2966 MB，CPU 102.2%，GPU 39%，显存 1173 MB，线程 69，FD 235。

## 日志
- 无 FATAL/崩溃/死锁；日志含离线环境 `Couldn't set icon`、`Failed to fetch user properties`、Narrator/Realms 网络错误，以及 `--skip-optional-assets` 导致的缺失资源 `NoSuchFileException`（`assets/objects/...`）告警，不影响进入世界与帧日志。

## 证据
`evidence/p14-anchor-26.3-2026-12-26/`：`summary.md`、`round{1,2,3}-frames.jsonl`、`round{1,2,3}-stats.json`、`round{1,2,3}-resources.json`、`summary.json`、`round{1,2,3}-launch.log`。
