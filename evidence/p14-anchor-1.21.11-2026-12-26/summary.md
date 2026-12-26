# P14.1 Fabric 1.21.11 锚点基线（2026-12-26）

## 环境与探针
- 缓存 `/home/liuyyx/.cache/nocturne-fabric-p00/1.21.11`；存档 `reference-p00-20261219`；`PROBE_JAR=.../probe.jar`。
- 探针 jar：`probe.jar` 12-19 16:15 构建（17837 字节），含 `nocturne/FrameLog.class` 与 `nocturne/Host.class`；本次未重建。
- 启动：`probe/fabric/run.sh`（`prime-run`，Java 21，窗口 960×600）。每轮新 `$work` 首次出现 “Welcome to Minecraft” 界面，点击 Continue 后 `--quickPlaySingleplayer Reference` 自动进入世界；未修改探针/脚本。
- 帧日志：`NOCTURNE_FRAMES` 绝对路径；字段 `protocol/session/world/cameraFrame/wallMillis/nanoTime/viewport/fov/camera/cameraView/targets`；仅单人世界内写入，按 `wallMillis` 切片采样窗口。
- 场景：`reference-p00-20261219`（P00 盔甲架场景，Right/Left/Hidden，3 targets）；第一人称静止，实际相机 `[0.5, ~5.62, 0.5, yaw 0, pitch 0]`，逻辑 viewport `416×248`；未移动角色。尝试聊天 `/time set 6000`、`/difficulty peaceful` 因虚拟键盘输入丢字未生效（保持存档原昼夜/难度）。**与 1.8.9 场景/分辨率/窗口不同，不可直接比较绝对值**。
- 日志异常：仅离线网络 `Couldn't set icon`/`Failed to fetch user properties`，无异常栈。

## 三轮结果（60s 预热 + 120s 采样）
| 轮次 | 帧数 | FPS | P50 ms | P95 ms | P99 ms | max ms | >50ms |
|---|---|---|---|---|---|---|---|
| 1 | 3549 | 29.8 | 33.524 | 36.682 | 37.413 | 43.153 | 0 |
| 2 | 3564 | 30.2 | 33.161 | 36.448 | 37.198 | 39.389 | 0 |
| 3 | 3562 | 29.6 | 33.841 | 36.018 | 36.601 | 44.762 | 0 |

`benchmark.py --summarize`（`summary.json`）：**P95 中位数 36.448 ms，最差轮 36.682 ms**（3 轮）。

## 资源
- Round1：RSS 2561–2569 MB，CPU 99.0%，GPU 8%，显存 415 MB，线程 74，FD 226。
- Round2：RSS 2606–2620 MB，CPU 101.8%，GPU 9%，显存 430 MB，线程 68，FD 226。
- Round3：RSS 2703–2736 MB，CPU 98.6%，GPU 8%，显存 428 MB，线程 71，FD 226。
- 三轮均 0 帧 >50ms；相机每轮唯一一致（第一人称静止）。

## 证据
`round{1,2,3}-frames.jsonl`、`round{1,2,3}-stats.json`、`round{1,2,3}-resources.json`、`summary.json`、`round{1,2,3}-launch.log`。
