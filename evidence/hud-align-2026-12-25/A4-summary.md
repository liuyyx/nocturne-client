# A4 对齐诊断复测（CameraClip + 完整屏内过滤 + offscreen）

环境：`NOCTURNE_WORLD_ALIGN=1 NOCTURNE_SOFTWARE_GL=1 ./client.sh --overlay`（同 state/game，和平难度、白天、固定相机 `[-58.5, 69.62, 289.5, yaw 159.6, pitch -18.75]`，世界内 20+ 马群含 3-6 格目标）；第一人称快速转头 ~9s、F5 后视 ~10s、F5 前视 ~10s。
数据：`A4-world-align.jsonl`（1437 帧，含 `near`/`offscreen`）；日志：`A4-game.log`、`A4-launch.log`（0 异常，无 `world-align disabled`）。

| view | 帧数 | count 范围 | max_box max / P95 / P50 (px) | max_label max / P95 / P50 (px) | near | offscreen | nulls |
|---|---|---|---|---|---|---|---|
| 0 第一人称（转头段） | 100 | 5 | 0.000690 / 0.000690 / 0.000690 | 0.000663 / 0.000663 / 0.000663 | 28 | 1972 | 5800 |
| 1 第三人称后视 | 312 | 0-16 | 0.016744 / 0.003547 / 0.001518 | 0.013991 / 0.003130 / 0.001413 | 34 | 5729 | 18663 |
| 2 第三人称前视 | 388 | 8-39 | 0.000748 / 0.000498 / 0.000222 | 0.000724 / 0.000488 / 0.000217 | 16 | 10071 | 9167 |

补充：view0 全段 count>0 共 898 帧，box max 0.000725px、label max 0.000695px、>1px 0 帧；全部 1437 帧中 count==0 共 57 帧（无完整屏内样本，属正常跳过）。

结论：**PASS**，所有完整屏内样本 max_box ≤0.0168px、max_label ≤0.0140px，P95 与 max 均 ≤1px；`near`/`offscreen` 字段生效，日志无异常。
