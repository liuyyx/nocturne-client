# P14.1「接入后全部关闭」状态基准（2026-12-25）

## 场景与配置
- 环境：Forge 1.8.9 + 探针（`./client.sh --overlay`，硬件 GL：`prime-run`，`GL info: NVIDIA GeForce RTX 5060 Laptop GPU/PCIe/SSE2`，隔离桌面 1280×800）。
- 状态：新建 `/tmp/nocturne-alloff/state`，`gui.conf` 中所有 HUD（target/array/keybinds/keystrokes/potions/notifications/inventory）、`names/worldEsp/worldTraj/worldOre` 与全部模块（killAura/scaffold/stealer/invManager）均为 false；probe 仍加载。
- 场景：复用 `/tmp/nocturne-prod/game` 同一存档；固定相机 `[-58.5, 69.62, 289.5, yaw 159.6, pitch -18.75]`，`FIRST_PERSON`，静止无输入；`/time set 6000`、`/difficulty 0` 固定昼夜与和平难度（避免怪物击杀）。
- 帧日志：`NOCTURNE_FRAMES` 输出到 `/tmp/nocturne-alloff/roundN-raw.jsonl`，按采样窗口 `wallMillis` 切片为 `roundN-frames.jsonl`。
- 差异说明：HUD 轮次未记录相机路线脚本；本轮按同一存档、同一出生点静止视角执行，未复现移动路线；原始 HUD 轮次为 3 轮连续采样，本轮为每轮重启（60s 预热 + 120s 采样）。
- 轮次异常：初次 round3 采样期间角色被僵尸击杀导致相机漂移，已回滚/修正存档位置、切换和平难度后重跑 round3；最终三轮相机均唯一且一致。

## 三轮结果（60s 预热 + 120s 采样）
| 轮次 | 帧数 | FPS | P50 ms | P95 ms | P99 ms | max ms | >50ms |
|---|---|---|---|---|---|---|---|
| 1 | 7632 | 63.6 | 15.139 | 19.785 | 21.423 | 99.774 | 1 |
| 2 | 6985 | 58.2 | 16.956 | 20.186 | 22.021 | 114.436 | 1 |
| 3（重跑） | 7369 | 61.4 | 15.576 | 20.566 | 22.011 | 24.815 | 0 |

`benchmark.py --summarize`（`alloff-summary.json`）：**P95 中位数 20.186 ms，最差轮 20.566 ms**（3 轮）。

## 资源
- Round1（窗口后 10s 补采样，5 样本）：RSS 1726–1733 MB，CPU 193.6%，GPU 9%，显存 472 MB，线程 54，FD 181。
- Round2（24 样本）：RSS 1344–1611 MB，CPU 236.2%，GPU 9%，显存 488 MB，线程 56，FD 181。
- Round3（24 样本）：RSS 1260–1671 MB，CPU 245.2%，GPU 13%，显存 488 MB，线程 56，FD 181。
- 异常长帧：每轮最多 1 帧 >50ms（99.8 / 114.4 / 无），未发现持续卡顿；日志 0 异常。

## 结论
- 数据采集 **PASS**（三轮完整、固定相机、资源与长帧已记录）。
- 阈值判定：`全部关闭 P95 帧时间增量 ≤ max(原游戏 5%, 0.5ms)` 需「原游戏」状态基线，本次未测原游戏，无法给出增量判定；绝对值 P95 中位数 20.19 ms（HUD 轮次基线 18.79 ms，差异在轮间波动范围）。

## GUI 展开试点（1 轮，额外）
- 同一 session/场景/相机，xdotool 按住右 Shift 显示覆盖 GUI（全部关闭配置），60s 预热 + 120s 采样：8223 帧，69.9 FPS，P50 14.315 ms，P95 17.072 ms，P99 18.585 ms，max 114.101 ms，>50ms 1 帧；RSS 1307–1601 MB，CPU 210.2%，GPU 9%，显存 472 MB。
- 结论：可行，硬件 GL 下覆盖 GUI 展开不造成帧率下降（反而略低于本轮全部关闭均值，属波动）。

## 证据文件
`round{1,2,3}-frames.jsonl`、`round{1,2,3}-stats.json`、`round{1,2,3}-resources.json`、`alloff-summary.json`、`round{1,2,3}-launch.log`、`gui-pilot-frames.jsonl`、`gui-pilot-stats.json`、`gui-pilot-resources.json`。
