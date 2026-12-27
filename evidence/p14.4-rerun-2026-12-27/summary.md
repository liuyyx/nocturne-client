# P14.4 rerun（2026-12-27）

- **P02 1.8.9**：PASS。`p02-189/normal.json`：pass=true，frames=912，visible=912，motion_visible=682，missing_measurements=0，mismatch=0，occluded_fp=0，p95/max_1080=0.6548/0.6548，angular_speed p95/max=439.62/675.69°/s。`previous-camera.json`：fail，p95/max=386.52/489.56。`offset-8.json`：fail，p95/max=8.470/8.470。未改阈值；固定 ArmorStand 可见/遮挡目标，yaw 0..24° 高速往返（100 sweeps/5s×8），保证可见目标在屏内。
- **Scoreboard HUD**：PASS。`scoreboard-hud.png`（1920×1080 F2）中原版 sidebar（`Test / Nocturne 1`）、聊天、快捷栏均未被覆盖/改写；HUD/names/ESP 同时可见，`Left`/`Right` 有 ESP 框与名牌，`Hidden` 被遮挡。
- **日志/清理**：仅 OpenAL/twitch/FML 签名等环境噪声，无产品异常；游戏与隔离桌面已停止。
- **未覆盖**：Fabric `--list-mods`/`Nocturne.overlay`（当前树无该入口，不在本轮范围）；360° 连续转身路径（当前评分器对屏外可见目标计 missing_measurements）；其他分辨率。
- **证据**：`evidence/p14.4-rerun-2026-12-27/`（`1-p02-189-summary.md`、`2-scoreboard-hud-summary.md`、`p02-189/`、`scoreboard-hud.png`、`launch.log`、`game.log`）。
