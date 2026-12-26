# Fabric 1.15.2 HUD 真机验证（2026-12-26）

## 准备/启动（PASS）
- `~/.cache/nocturne-fabric-p00/1.15.2` 完整：`game.json` Java 8、assetIndex `1.15`、`assets/{indexes,objects}`、`classpath`（6382B）、`client.jar`、`fabric-api.jar`（686157B）、`libraries`、`probe.jar`（59727B，含 `nocturne/Host`、`HudOverlay`、`FrameLog`、`Markers` 等）；`/tmp/nocturne-1152-mapped/.fabric/remappedJars/minecraft-1.15.2-0.20.1/client-intermediary.jar` 存在（15985921B）。
- 1.15.2 无 quickplay；通过 `probe/fabric/run.sh 1.15.2`（自动选用 Java 8）+ `TEST_SAVE=reference-1.21.1` + `PROBE_JAR=1.15.2/probe.jar` + 临时 `NOCTURNE_STATE=/tmp/p14-hud1152/state` 启动，手动 Singleplayer→Reference→Play。
- 1.15.2 接受 1.21.1 存档降级：出现「Do you really want to load this world? This world was last played in version 1.21.1...」提示，点 `Load Anyway`（窗口 x≈0.31,y≈0.60）后加载成功；玩家 `(26.5, 68.0, 30.5)`，日志 `[Nocturne] nameScale 100 fontHeight 9`。

## HUD（PASS）
- 写 `state/runtime` 为 session UUID（`b5955237-c12a-49b0-b820-23a53bcdd213`），请求打开 HUD 7 组件、关闭其他模块（names=true，world 层与模块 false）。
- `01-hud.png` 可见：Target（`Player`、`HP 20/20 ARM ...`）、Keybinds（Menu RSHIFT、HUD editor F7、Language F9）、Potions（`No effects`）、Inventory 网格、Keystrokes（WASD/LMB/RMB/Shift/SPC）与右上 ArrayList 面板。
- 命令 `/effect give @s minecraft:speed 60 1` 后 `02-potion-effect.png` 中 Potions 显示 `Speed II`。
- 通知：`names=false` 后 `03-names-off-notification.png` 显示 `Name Tags disabled`；`names=true` 后 `04-names-on-notification.png` 显示 `Name Tags enabled x2`。
- FrameLog 2841 条（`cameraFrame=drawFrame=2841`，viewport `[416,248]`，协议 1）；日志 3548 行；无 `world tick unavailable`/`world render unavailable`/产品异常栈；错误仅 Realms JWT 与 OpenAL 设备失败，另有缺失声音/降级告警。本测试关闭世界层，日志无 markers。

## 未覆盖
- ArrayList 条目文字（被原版教学 toast 遮挡）；HUD 编辑器拖拽/F7；世界层与 markers（本 probe.jar 为 HUD 适配）；1.15.2 原生新建世界；其他药水效果。

## 证据
`evidence/fabric-hud-1.15.2-2026-12-26/`：`summary.md`、`01-hud.png`、`02-potion-effect.png`、`03-names-off-notification.png`、`04-names-on-notification.png`、`frames.jsonl`、`launch.log`。
