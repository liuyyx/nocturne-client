# Fabric 1.20.6 HUD 真机验证（2026-12-26）

## 准备/启动
- `~/.cache/nocturne-fabric-p00/1.20.6` 完整可用：`client.jar`、`fabric-api.jar`、`libraries/`、`assets/`、`classpath`、`game.json`（Java 21，assets 16）；临时映射基线 `/tmp/nocturne-1206-mapped/.fabric/remappedJars/minecraft-1.20.6-0.20.1/client-intermediary.jar` 存在。
- `probe.jar`（20:55，60798B）含 `Host.class`、`HudOverlay.class`（HUD 适配）。
- 用 `probe/fabric/run.sh` + 1.20.6 缓存 + `PROBE_JAR=1.20.6/probe.jar` + `TEST_SAVE=1.21.1/reference-1.21.1`（`allowCommands=1`）+ `PROBE_QUICKPLAY=1` 启动。1.20.6 对 1.21.1 存档弹出 `Downgrading a world is not supported` 警告；通过 UI 选 Reference → 确认 `I know what I'm doing!` 后成功加载（临时 work 副本，缓存存档未改）：`Starting integrated minecraft server version 1.20.6`，玩家 `(-9.5, 73.0, 8.5)`。

## HUD 结果（PASS）
- 临时 state `/tmp/p14-hud1206/state`；写 `state/runtime` 为 request session UUID（`1744bca8-8188-472f-84dd-1015c73083aa`），请求打开 HUD 7 组件，关闭 names/worldEsp/worldTraj/worldOre/killAura/scaffold/stealer/invManager。
- 进入世界日志 `[Nocturne] nameScale 100 fontHeight 9`；`01-hud.png` 可见：Target HUD（`Player HP 20/20 ARM ...`）、Keybinds（Menu RSHIFT / HUD editor F7 / Language F9）、Potions（`No effects`）、Inventory 网格、Keystrokes（WASD/LMB/RMB/Shift/SPC）、ArrayList 面板（默认功能全关为空）。
- 置 `names=true` 时通知栏显示 `Name Tags enabled`（`02-arraylist-notification.png`）；置 `names=false` 后显示 `Name Tags disabled x2`（`03-hud-final.png`）。ArrayList 面板可见，但条目文字位于右上角，被原版教学 toast（`Move with W A S D`）遮挡，未直接目视确认条目文本。
- FrameLog 3809 行正常；无 `world tick unavailable`/`world render unavailable`/崩溃/异常栈；13 条告警为可选资源与 Narrator `libflite` 缺失。

## 未覆盖
- ArrayList 条目文本（被原版教学 toast 遮挡）；真实药水效果显示；HUD 编辑器拖拽/持久化；1.20.6 世界层 names/worldEsp/worldTraj/worldOre（本次 probe.jar 仅含 HUD 适配）；新建 1.20.6 世界路径（因 UI 点击后返回列表未重试，改用降级加载 Reference 成功）。

## 证据
`evidence/fabric-hud-1.20.6-2026-12-26/`：`summary.md`、`01-hud.png`、`02-arraylist-notification.png`、`03-hud-final.png`、`frames.jsonl`、`launch.log`。
