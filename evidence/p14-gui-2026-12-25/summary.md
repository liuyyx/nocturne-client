# P14.1「打开 GUI」状态三轮基准（2026-12-25）

## 场景与配置
- 环境：Forge 1.8.9 + 探针（`./client.sh --overlay`），硬件 GL（`prime-run`，`GL info: NVIDIA GeForce RTX 5060 Laptop GPU/PCIe/SSE2`），隔离桌面 1280×800。
- 状态：`/tmp/nocturne-alloff/state`（所有 HUD/world 功能关闭）；xdotool 按住右 Shift 使覆盖 GUI 持续显示并聚焦（Nocturne · Controls 窗口 focused，游戏继续渲染）。
- 场景：同一存档 `/tmp/nocturne-prod/game`，固定相机 `[-58.5, 69.62, 289.5, yaw 159.6, pitch -18.75]`，`FIRST_PERSON` 静止，`/time set 6000`，和平难度；每轮启动后恢复固定相机/时间/天气。
- 每轮：60s 预热 + 120s 采样；帧日志按 `wallMillis` 切片。
- Round1 引用 `evidence/p14-alloff-2026-12-25/gui-pilot-*`（同场景同配置试点，复制为 `gui-round1-*`）；Round2/3 为本次新采样。

## 三轮结果
| 轮次 | 帧数 | FPS | P50 ms | P95 ms | P99 ms | max ms | >50ms |
|---|---|---|---|---|---|---|---|
| 1（试点） | 8223 | 69.9 | 14.315 | 17.072 | 18.585 | 114.101 | 1 |
| 2 | 8303 | 69.2 | 14.308 | 15.856 | 17.276 | 21.702 | 0 |
| 3 | 8093 | 67.4 | 14.371 | 18.519 | 20.152 | 23.631 | 0 |

`benchmark.py --summarize`（`gui-summary.json`）：**P95 中位数 17.072 ms，最差轮 18.519 ms**（3 轮）。

## 资源
- Round1：RSS 1307–1601 MB，CPU 210.2%，GPU 9%，显存 472 MB，线程 56，FD 181。
- Round2：RSS 1308–1474 MB，CPU 199.6%，GPU 9%，显存 474 MB，线程 56，FD 181。
- Round3：RSS 1348–1464 MB，CPU 201.4%，GPU 9%，显存 472 MB，线程 56，FD 181。
- 异常长帧：Round1 1 帧（114.1ms），Round2/3 0 帧；Round2/3 日志无异常（0 命中）。

## 外部帧计时工具检查（用于原游戏无 probe 基线）
- `mangohud`：不可用（`command -v` 缺失，`/usr/bin` 无，flatpak 无）。
- `vkcapture`、`vkbasalt`、`apitrace`、`fpsmon`、`dstat`、`perf`：不可用；`nvtop` 可用（GPU 利用率/显存监控，非帧时间）；`glxinfo` 可用（信息查询，非帧计时）。
- 建议：不安装新工具的前提下，原游戏基线只能用外部采样（如 `/proc/<pid>/schedstat`/nvidia-smi 采样，精度有限）或在允许时引入 MangoHud/PresentMon 类工具；当前先以“不加载 probe”的独立原游戏对比或接受缺少精确帧时间基线。

## 结论
- 三轮完整，**PASS**（GUI 展开下 P95 中位数 17.072 ms，不高于 all-off 20.186 ms / HUD 17.626 ms；硬件 GL 下覆盖 GUI 不造成帧率下降）。
