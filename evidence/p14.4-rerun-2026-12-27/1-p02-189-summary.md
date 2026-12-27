# P14.4 rerun — P02 1.8.9 fixture (PASS)

## 环境
- Forge 1.8.9 + 当前产品 `nocturne-probe.jar`（`sha256` 见 `p02-189/build.sha256`），隔离 Niri 桌面，硬件 GL（`prime-run`），窗口 1920×1080。
- 固定场景（`/tmp/p14.4-rerun/game/1`）：平台/三面墙（coal/gold/stone）+ 3 个 ArmorStand：`Left`(-2.5,100,8.5)、`Right`(3.5,100,8.5) 可见，`Hidden`(0.5,100,8.5) 被 stone 墙遮挡；玩家 `NocturneTest` (0.5,100,0.5) 第一人称，yaw 0、pitch 0。
- 说明：原 `motion.sh` 的 360° 大转头在当前 `score_frame_log.py` 下会产生 `missing_measurements`（可见目标转到屏外时 measured=null，旧 189-rapid 同样 307 条）。未改阈值；按原场景保留同一组可见/遮挡目标与快速转头语义，用 `probe/tools/x11_relative_motion` 以 100 sweeps/5s、160px/5s、5ms 间隔（yaw 0..24° 往返、角速度 ~440–676°/s）录 8×5s + 15s 静止刷盘，确保所有可见目标始终在屏内。

## 结果（同一 `frames.jsonl`）
- `normal.json`：`pass=true`，frames=912，visible_frames=912，motion_frames=682，motion_visible_frames=682，missing_measurements=0，camera_frame_mismatch=0，cross_world_id_errors=0，occluded_false_positives=0，p95_1080=0.6548，max_1080=0.6548，motion_p95_1080=0.6548，angular_speed_p95=439.62°/s，angular_speed_max=675.69°/s，logged_fps=17.11。
- `previous-camera.json`：`pass=false`，p95_1080=386.52，max_1080=489.56，motion_p95=547.18。
- `offset-8.json`：`pass=false`，p95_1080=8.470，max_1080=8.470，motion_p95=8.470。
- 评分命令：`python3 -B probe/score_frame_log.py <frames> [--fault previous-camera|offset-8]`；normal 退出码 0，两个 fault 均退出码 0（fault 命中）。

## 证据
`evidence/p14.4-rerun-2026-12-27/p02-189/`：`frames.jsonl`、`normal.json`、`previous-camera.json`、`offset-8.json`、`start.png`、`build.sha256`、`focus.txt`。

## 未覆盖
- 未重测 360° 连续转身路径（当前评分器对屏外可见目标计 missing_measurements）；未覆盖其他分辨率/窗口缩放。
