# Fabric 1.21.6 HUD 真机验证（2026-12-26）

## 准备/启动
- `~/.cache/nocturne-fabric-p00/1.21.6` 已具备最小可启动缓存：`client.jar`、`fabric-api.jar`、`libraries/`、`assets/`、`classpath`、`game.json`（Java 21，assets 26）；临时映射基线 `/tmp/nocturne-1216-mapped/.fabric/remappedJars/minecraft-1.21.6-0.20.1/client-intermediary.jar`（29.4M）存在。
- `probe.jar`（19:51，60801B）含 `Host.class`、`HudOverlay.class`（仅 HUD 适配）。
- 用 `probe/fabric/run.sh` + 1.21.6 缓存 + `PROBE_JAR=1.21.6/probe.jar` + `TEST_SAVE=1.21.1/reference-1.21.1`（`allowCommands=1`，临时副本自动升级）+ `PROBE_QUICKPLAY=1` 启动；点掉 Welcome 引导后成功进入世界（`NocturneTest logged in ... at (4.5, 84.0, 5.5)`）。

## HUD 结果（PASS）
- 临时 state `/tmp/p14-hud1216/state`；写 `state/runtime` 为 request session UUID（`c7812384-9b99-41f5-aca6-28917e28ba6c`），请求打开 HUD 7 组件，关闭 names/worldEsp/worldTraj/worldOre/killAura/scaffold/stealer/invManager。
- 进入世界日志 `[Nocturne] nameScale 100 fontHeight 9`；`01-hud.png` 可见：Target HUD（`Player HP 20/20 ARM ...`）、Keybinds（Menu RSHIFT / HUD editor F7 / Language F9）、Potions（`No effects`）、Inventory 网格、Keystrokes（WASD/LMB/RMB/Shift/SPC）、ArrayList 面板（默认功能全关为空）。
- 置 `names=true` 时通知栏显示 `Name Tags enabled`（`02-arraylist-notification.png`）；置 `names=false` 后显示 `Name Tags disabled x2`（`03-hud-final.png`）。ArrayList 面板可见，但条目文字位于右上角，被原版教学 toast（`Move with W A S D`）遮挡，未直接目视确认条目文本。
- FrameLog 6228 行正常；无 `world tick unavailable`/`world render unavailable`/崩溃/异常栈；13 条告警为可选资源与 Narrator `libflite` 缺失（另有 1.21.6 渲染 UBO 扩容 info 日志，非错误）。

## 未覆盖
- ArrayList 条目文本（被原版教学 toast 遮挡）；真实药水效果显示；HUD 编辑器拖拽/持久化；1.21.6 世界层 names/worldEsp/worldTraj/worldOre（本次 probe.jar 仅含 HUD 适配，未测）。

## 证据
`evidence/fabric-hud-1.21.6-2026-12-26/`：`summary.md`、`01-hud.png`、`02-arraylist-notification.png`、`03-hud-final.png`、`frames.jsonl`、`launch.log`。
