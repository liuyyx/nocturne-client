# Fabric 1.21.2 HUD 真机验证（2026-12-26）

## 准备/启动
- `~/.cache/nocturne-fabric-p00/1.21.2` 已存在（`assets/classpath/client.jar/fabric-api.jar/game.json/libraries/probe.jar`）；临时映射基线 `/tmp/nocturne-1212-mapped/.fabric/remappedJars/minecraft-1.21.2-0.20.1/client-intermediary.jar` 存在。
- `probe.jar`（19:02，82676B）含 `Host.class`、`HudOverlay.class`、`WorldOverlay.class`。
- 使用 `probe/fabric/run.sh` + 1.21.2 缓存 + `PROBE_JAR=1.21.2/probe.jar` + `TEST_SAVE=1.21.1/reference-1.21.1`（`allowCommands=1`）+ `PROBE_QUICKPLAY=1`；点掉 Welcome 引导后 1.21.2 自动升级并加载该世界（日志 `Starting integrated minecraft server version 1.21.2`、玩家加入 `(-4.5, 75.0, 3.5)`），未需新建世界。

## HUD 结果（PASS）
- 临时 state `/tmp/p14-hud1212/state`；写 `state/runtime` 为 session UUID（`3705a312-f386-491a-81ac-cb824194193c`），请求打开 HUD 7 组件，关闭 names/worldEsp/worldTraj/worldOre/killAura/scaffold/stealer/invManager。
- 进入世界日志 `[Nocturne] nameScale 100 fontHeight 9`；`01-hud.png` 可见：Target HUD（`Player HP 20/20 ARM 0 FOOD 20`）、Keybinds（Menu RSHIFT / HUD editor F7 / Language F9）、Potions（`No effects`）、Inventory 网格、Keystrokes（WASD/LMB/RMB/Shift/SPC）、ArrayList 面板（默认功能全关为空）。
- 置 `names=true` 时通知栏显示 `Name Tags enabled`（`02-arraylist-notification.png`）；置 `names=false` 后显示 `Name Tags disabled x2`（`03-hud-final.png`）。ArrayList 面板可见，但条目文字区域被原版教学 toast（`Move with W A S D`）遮挡，未直接目视确认条目文本。
- FrameLog 5247 行正常；无 `world tick unavailable`/`world render unavailable`/崩溃/异常栈；13 条告警为可选资源与 Narrator `libflite` 缺失。

## 未覆盖
- ArrayList 条目文本（被原版教学 toast 遮挡）；真实药水效果显示；HUD 编辑器拖拽/持久化；1.21.2 names/worldEsp/worldTraj/worldOre 世界层（本次仅验证 HUD）。

## 证据
`evidence/fabric-hud-1.21.2-2026-12-26/`：`summary.md`、`01-hud.png`、`02-arraylist-notification.png`、`03-hud-final.png`、`frames.jsonl`、`launch.log`。
