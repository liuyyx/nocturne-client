# Fabric 1.21.1 HUD 真机验证（2026-12-26）

## 1. 实例准备（PASS）
- `~/.cache/nocturne-fabric-p00/1.21.1` 原不存在；执行 `python3 -B probe/fabric/prepare.py 1.21.1 /home/liuyyx/.cache/nocturne-fabric-p00 /home/liuyyx/.cache/nocturne-fabric-p00/1.21.11 --skip-optional-assets`：`1.21.1 79 verified; Java 21 assets 17 optional_skipped True`（2m10s），生成 `client.jar`（25.6M）、`fabric-api.jar`（2.3M）、`libraries/`、`assets/`、`classpath`、`game.json`。
- 基线启动（无 probe.jar）生成 remapped 基线 `/tmp/tmp.tCQ9v6VRAF/.fabric/remappedJars/minecraft-1.21.1-0.20.1/client-intermediary.jar`；通过 UI 创建世界并复制为 `/home/liuyyx/.cache/nocturne-fabric-p00/1.21.1/reference-1.21.1`。1.21.1 支持 `--quickPlaySingleplayer`（需先点掉首次 Welcome 引导）。

## 2. 编译（PASS）
- `bash probe/fabric/build.sh /home/liuyyx/.cache/nocturne-fabric-p00/1.21.1 /tmp/tmp.tCQ9v6VRAF` 退出 0，`/tmp/fabric-1211-hud-realbuild.log` 无警告/错误；`probe.jar` 104180B（18:08），含 `nocturne/Host.class`、`nocturne/HudOverlay.class`，未使用 1.21.11 API。

## 3. HUD 真机结果（PASS）
- 缓存 + 新 `probe.jar` + `reference-1.21.1` + `PROBE_QUICKPLAY=1` + 临时 state `/tmp/p14-hud1211/state`；写 `state/runtime`（session `5401a38f-b010-4a87-ba78-8f95b3f96e53`），请求打开 HUD 7 组件（`hudTarget/hudArrayList/hudKeybinds/hudKeystrokes/hudPotions/hudNotifications/hudInventory=true`），关闭 names/worldEsp/worldTraj/worldOre/killAura/scaffold/stealer/invManager。
- 进入世界日志 `[Nocturne] nameScale 100 fontHeight 9`；`01-hud.png` 可见：Target HUD（`Player HP 20/20 ARM 0 FOOD 20`）、Keybinds（Menu LSHIFT / HUD editor F7 / Language F9）、Potions（`No effects`）、Inventory 网格、Keystrokes（WASD/LMB/RMB/Shift/SPC）、ArrayList 面板（默认全功能关闭故为空）。
- 置 `names=true`：原版鸡显示 `Entity` 名牌，通知栏显示 `Name Tags enabled`；置 `names=false` 后通知 `Name Tags disabled`（`04-arraylist-notification.png`、`07-hud-final.png`）。ArrayList 面板可见，但其条目文字位于右上角，被原版教学 toast（`Move with W A S D`）遮挡，未直接目视确认条目文本。
- 世界无作弊权限（`/effect give @s minecraft:speed 30 1` 返回 Unknown command），Potions 仅验证 `No effects` 空态。
- FrameLog 12094 行正常；无 `world tick unavailable`/`world render unavailable`/产品异常栈；13 条告警均为 `--skip-optional-assets` 缺失资源与 Narrator `libflite.so` 缺失。

## 未覆盖
- ArrayList 条目文本（被原版教学 toast 遮挡）；真实药水效果显示；HUD 编辑器拖拽/持久化；names 以外功能模块（1.21.1 Host 仅含 HUD+names 适配）。

## 证据
`evidence/fabric-hud-1.21.1-2026-12-26/`：`summary.md`、`01-hud.png`、`02-arraylist-notification.png`、`03-hud-final.png`、`04-arraylist-notification.png`、`05-arraylist.png`、`06-potion-effect.png`、`07-hud-final.png`、`build.log`、`frames.jsonl`、`launch.log`。
