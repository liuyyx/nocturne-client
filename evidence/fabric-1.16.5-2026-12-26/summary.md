# Fabric 1.16.5 HUD + names/worldEsp 真机验证（2026-12-26）

## 启动
- 新 `probe.jar` 12-26 12:09 构建（64816B，含 `HudOverlay`/`WorldOverlay`）；缓存 `~/.cache/nocturne-fabric-p00/1.16.5`。
- 命令：`TEST_SAVE=/tmp/p14-1165/save PROBE_JAR=.../1.16.5/probe.jar NOCTURNE_STATE=/tmp/p14-hud1165/state NOCTURNE_FRAMES=... probe/fabric/1.16.5/run.sh <cache>/1.16.5`；手动 Singleplayer → 选存档 → Play Selected World（1.16.5 无 quickplay）。
- 场景：P14.1 1.16.5 锚点存档（新建默认世界，出生点树顶），第一人称静止，viewport 624×372；该存档**不含** Left/Right/Hidden 盔甲架 fixture（`frames.jsonl` targets=0）。
- 通过 `state/request` 写入 names/worldEsp 与 HUD 开关。

## 结果
- **HUD 7 组件：PASS** — `01-hud-on.webp`：Target（Player HP 20/20 ARM/FOOD）、Keybinds（Menu RSHIFT / HUD editor F7 / Language F9）、Inventory 9×4 正常大小、Potions（No effects）、Notifications（Name Tags enabled / ESP enabled）、ArrayList（Name Tags、ESP）、Keystrokes（W/A/S/D/LMB/RMB/Shift/SPC）布局正常、无重叠（右上仅被原版 tutorial toast 轻微覆盖）。`03-names-esp-off.webp` 关闭后通知显示 disabled、ArrayList 清空，其余 HUD 正常。
- **names/worldEsp 可见绘制：未验证（无 fixture/实体）** — 存档无盔甲架，`/summon pig ~ ~ ~3` 经虚拟键盘与 xdotool 输入均未成功（聊天命令未接收），无法取得名称标签/ESP 框截图；开关请求已生效（通知与 ArrayList 变化），代码已编译。
- **FrameLog：PASS** — 4464 行，字段完整，viewport 624×372，targets=0（场景无 fixture）。
- 无崩溃/异常栈；日志仅离线 Realms 认证与 OpenAL 设备打开失败（无声卡）。

## 证据
`evidence/fabric-1.16.5-2026-12-26/`：`summary.md`、`01-hud-on.webp`、`03-names-esp-off.webp`、`02-pig-summon*.webp`（命令失败截图）、`frames.jsonl`、`launch.log`。
