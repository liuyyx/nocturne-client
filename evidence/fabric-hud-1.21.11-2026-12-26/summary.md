# Fabric 1.21.11 产品 HUD 真机验证（2026-12-26）

## 启动
- 缓存 `~/.cache/nocturne-fabric-p00/1.21.11`，新 `probe.jar` 12-26 11:46 构建（60165B，含 Host/HudOverlay/FrameLog）。
- 命令：`TEST_SAVE=.../reference-p00-20261219 PROBE_JAR=.../1.21.11/probe.jar PROBE_QUICKPLAY=1 NOCTURNE_STATE=/tmp/p14-hud12111/state NOCTURNE_FRAMES=/tmp/p14-hud12111/frames.jsonl probe/fabric/run.sh <cache>/1.21.11`（Welcome → Continue 后 quickplay 进入世界）。
- 临时 state 放 `gui.conf`（HUD 默认组件开启）；`run.sh` 继承环境变量，`NOCTURNE_STATE`/`NOCTURNE_FRAMES` 生效。
- 场景：reference P00 盔甲架（Right/Left/Hidden），相机 `[0.5, ~5.62, 0.5, yaw 0, pitch 0]`，FIRST_PERSON，viewport 416×248。

## 组件验证
| 组件 | 结果 | 证据/说明 |
|---|---|---|
| Target HUD | PASS | `01-world-hud.webp`：Player、HP 20/20、ARM/FOOD（面板宽度截断显示 `ARM ...`） |
| ArrayList | PASS | 初始无启用模块为空；通过 request 启用 names/worldEsp 后 `02-notifications-arraylist.webp` 显示 Name Tags、ESP |
| Keybinds | PASS | `01-world-hud.webp`：Menu RSHIFT / HUD editor F7 / Language F9 |
| Keystrokes | PASS | `01-world-hud.webp`：W/A/S/D/LMB/RMB/Shift/SPC |
| Inventory 36 格 | PASS | `01-world-hud.webp`：左侧 9×4 格子 |
| Potions | PARTIAL | `01-world-hud.webp`：面板显示 “No effects”；`/effect` 命令经虚拟键盘输入丢字失败（`Expected integer`），带效果列表未验证 |
| Notifications | PASS | 通过 request 触发模块变更后 `02-notifications-arraylist.webp` 显示 “Name Tags enabled / ESP enabled”；初始 hud-ready 3.5s 在截图前已过期 |

- Markers/FrameLog：`frames.jsonl` 6064 行，字段完整（protocol/session/world/cameraFrame/wallMillis/nanoTime/viewport/fov/camera/cameraView/targets），末尾 targets=3。
- 无崩溃/异常栈；日志仅离线环境缺失可选资源 `NoSuchFileException`、401 认证/网络与图标错误。

## 证据
`evidence/fabric-hud-1.21.11-2026-12-26/`：`summary.md`、`01-world-hud.webp`、`02-notifications-arraylist.webp`、`03/04-potion-effect.webp`、`frames.jsonl`、`launch.log`。
