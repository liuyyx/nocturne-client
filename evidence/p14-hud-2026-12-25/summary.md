# P14.1「常用 HUD 加标签与框」状态基准（2026-12-25）

## 场景与配置（与 all-off 对齐）
- 环境：Forge 1.8.9 + 探针（`./client.sh --overlay` 隐藏 GUI，游戏保持 focused），硬件 GL：`prime-run`，`GL info: NVIDIA GeForce RTX 5060 Laptop GPU/PCIe/SSE2`，隔离桌面 1280×800。
- 状态：新 state `/tmp/nocturne-hud/state`；`gui.conf` 开启默认常用 HUD（hudTarget/hudArrayList/hudKeybinds/hudKeystrokes/hudPotions/hudNotifications/hudInventory）、`worldNames`（names）+ `worldEsp`；关闭 `worldTraj/worldOre` 与所有模块（killAura/scaffold/stealer/invManager）。
- 场景：同一存档 `/tmp/nocturne-prod/game`；固定相机 `[-58.5, 69.62, 289.5, yaw 159.6, pitch -18.75]`、`FIRST_PERSON` 静止；`/time set 6000`、和平难度（每轮启动后恢复固定相机/时间/天气）。
- 每轮：60s 预热 + 120s 采样；帧日志按 `wallMillis` 切片为 `hud-roundN-frames.jsonl`。
- 差异：与 all-off 轮次非同一时间段（跨时段波动已体现）；HUD 轮次为同日同场景同相机，三轮相机均唯一一致。

## 三轮结果
| 轮次 | 帧数 | FPS | P50 ms | P95 ms | P99 ms | max ms | >50ms |
|---|---|---|---|---|---|---|---|
| 1 | 7829 | 65.2 | 15.109 | 17.236 | 19.400 | 21.987 | 0 |
| 2 | 7762 | 64.7 | 15.190 | 17.626 | 19.557 | 26.808 | 0 |
| 3 | 7614 | 64.0 | 15.294 | 19.346 | 21.365 | 25.727 | 0 |

`benchmark.py --summarize`（`hud-summary.json`）：**P95 中位数 17.626 ms，最差轮 19.346 ms**（3 轮）。

## 资源
- Round1（24 样本）：RSS 1321–1408 MB，CPU 200.0%，GPU 11%，显存 472 MB，线程 54，FD 181。
- Round2（24 样本）：RSS 1320–1614 MB，CPU 198.4%，GPU 9%，显存 488 MB，线程 56，FD 181。
- Round3（24 样本）：RSS 1268–1535 MB，CPU 228.6%，GPU 9%，显存 488 MB，线程 56，FD 181。
- 异常长帧：三轮均 0 帧 >50ms；日志无异常（0 命中）。

## 与 all-off 对比
- all-off 基线 P95 中位数：20.186 ms（`evidence/p14-alloff-2026-12-25/alloff-summary.json`，3 轮）。
- HUD+标签框 P95 中位数：17.626 ms；**相对 all-off 增量 = -2.560 ms（-12.7%）**。
- 阈值：HUD 增量 ≤ max(原游戏 10%, 1 ms)。原游戏基线仍缺，无法按原文判定；相对 all-off 增量为负（≤ +1 ms），**PASS（相对基线）**。注意跨时段环境波动约 2-3 ms，HUD 本轮反而更低，说明两组差异主要来自时段/负载而非 HUD 开销。
