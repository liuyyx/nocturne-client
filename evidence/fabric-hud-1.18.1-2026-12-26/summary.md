# Fabric 1.18.1 HUD 真机验证（2026-12-26）

## 准备/启动（PASS）
- `~/.cache/nocturne-fabric-p00/1.18.1` 完整：`game.json` Java 17、assetIndex `1.18`、`assets/{indexes,objects}`、`classpath`（6668B）、`client.jar`、`fabric-api.jar`、`libraries`、`probe.jar`（60879B，含 `nocturne/Host`、`HudOverlay`、`FrameLog`、`Markers` 等）；`/tmp/nocturne-1181-mapped/.fabric/remappedJars/minecraft-1.18.1-0.20.1/client-intermediary.jar` 存在（20638182B）。
- 1.18.1 无 quickplay；通过 `probe/fabric/run.sh 1.18.1` + `TEST_SAVE=reference-1.21.1` + `PROBE_JAR=1.18.1/probe.jar` + 临时 `NOCTURNE_STATE=/tmp/p14-hud1181/state` 启动，手动 Singleplayer→Reference→Play。
- 1.18.1 接受 1.21.1 存档降级：依次出现「旧版本世界」确认与「Worlds using Experimental Settings are not supported」确认（后者按钮位于窗口 y≈0.567，点 `I know what I'm doing!`）后加载成功；玩家 `(-309.5, 94.0, 33.5)`，日志 `[Nocturne] nameScale 100 fontHeight 9`。

## HUD（PASS）
- 写 `state/runtime` 为 session UUID（`df60f11f-0b9c-404b-8fd6-df7778fb8118`），请求打开 HUD 7 组件、关闭其他模块（names=true，world 层与模块 false）。
- `01-hud.png` 可见：Target（`Player`、`HP 20/20 ARM ...`）、Keybinds（Menu RSHIFT、HUD editor F7、Language F9）、Potions（`No effects`）、Inventory 网格、Keystrokes（WASD/LMB/RMB/Shift/SPC）与右上 ArrayList 面板。
- 命令 `/effect give @s minecraft:speed 60 1` 后 `02-potion-effect.png` 中 Potions 显示 `Speed II`。
- 通知：`names=false` 后 `03-names-off-notification.png` 显示 `Name Tags disabled`；`names=true` 后 `04-names-on-notification.png` 显示 `Name Tags enabled x2`。
- FrameLog 2583 条（`cameraFrame=drawFrame=2583`，viewport `[416,248]`，协议 1），无 `world tick unavailable`/`world render unavailable`/产品异常栈；本测试关闭世界层，日志无 markers。
- 日志 5450 行；错误仅为离线认证 401、Realms JWT、OpenAL 设备失败（无音频）、缺失声音与 1.21.1 存档降级数据包告警（`WorldGenSettings`/`Unknown structure start` 等），无产品异常。

## 未覆盖
- ArrayList 条目文字（被原版教学 toast 遮挡）；HUD 编辑器拖拽/F7；真实世界层与 markers（本 probe.jar 为 HUD 适配，世界层另行验证）；1.18.1 原生新建世界；多人/真实服务器。

## 证据
`evidence/fabric-hud-1.18.1-2026-12-26/`：`summary.md`、`01-hud.png`、`02-potion-effect.png`、`03-names-off-notification.png`、`04-names-on-notification.png`、`frames.jsonl`、`launch.log`。
