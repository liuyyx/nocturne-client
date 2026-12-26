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

## 4. worldEsp 补测（FAIL：ESP 框不可见，根因已定位）
- 用 1.21.1 缓存 + `reference-1.21.1` + 当前 `probe.jar`（18:17，111513B，含新 `WorldOverlay`）+ quickplay + 临时 state `/tmp/p14-hud1211c/state`；写 runtime（session `164e9979-b5be-4052-8e08-cebc4e125249`），请求关闭 HUD 7 组件与功能模块，置 `names=true`、`worldEsp=true`。
- 参考世界无可见实体，且原世界 `allowCommands=0`；将缓存 `reference-1.21.1/level.dat` 的 `allowCommands` 置 1 后重启，`/summon minecraft:chicken ~ ~1 ~3` 成功（`Summoned new Chicken`）。
- 结果：鸡出现青色名牌 `Entity`（names PASS），但 `10-esp-on.png` 与 `11-esp-off.png` 在鸡区域像素完全一致（diff 仅顶部教学 toast/云区域），**无 ESP 细框**；`worldEsp=false` 后同样无框。FrameLog 5467 行；无 tick/render unavailable/产品异常（13 条告警为可选资源与 Narrator libflite 缺失）。
- **根因**：`probe/fabric/1.21.1/Host.java:158-162` 的 `outline()` 把 `color` 直接传给 `gui.method_25294`（1.21.1 `DrawContext.fill` 需要 ARGB），而 `NameTagStyle.DEFAULT_COLOR=0x22FFDD` 无 alpha（alpha=0）→ 透明不可见；1.21.11 Host 使用 `(color & 0xffffff) | 0x4c000000`。修复方向：1.21.1 `outline()` 补 alpha（如 `(color & 0xffffff) | 0xff000000` 或 0x4c000000）。
- 未覆盖：ESP 遮挡分支（需修复后复测）；可见实体自然生成路径（本次用 summon 生成鸡）。

## 5. worldEsp 修复复测 + worldTraj/worldOre（全部 PASS）
- 新 `probe.jar` 18:31（111534B）：`Host.outline` 已补 alpha `(color & 0xffffff) | 0x4c000000`（Host.java:161），含 18:16 `WorldOverlay`（names/worldEsp/worldTraj/worldOre）。1.21.1 缓存 + `reference-1.21.1`（allowCommands=1）+ quickplay + 临时 state `/tmp/p14-world1211/state`（session `408eecba-bef5-4d8e-8a7d-03bd79107b91`）；关闭 HUD 7 组件与功能模块。
- **worldEsp（PASS）**：为消除树木遮挡，清空出生点附近方块并 `/summon minecraft:chicken -8.5 74 10.5 {NoAI:1b}`、`/tp @s -8.5 74 8.5 0 10`；`names=true` + `worldEsp=true` 时 `15-esp-on.png` 鸡周围出现青色细框与 `Entity` 名牌；`worldEsp=false` 后 `16-esp-off.png` 青框消失（裁剪对比确认）。
- **worldOre（PASS）**：`/setblock ~ ~1 ~2 minecraft:diamond_ore`（-9,75,10）；日志 `world feature ore=true`、`ores filter=all marks=1 [-9,75,10=diamond]`；`17-ore-on.png` 显示矿石框与 `Diamond Ore` 标签；改 `/setblock ... minecraft:stone` 后日志 `ores filter=all marks=0`，`18-ore-cleared.png` 框/标签消失；`worldOre=false` 后日志 `world feature ore=false cleared`，`19-ore-disabled.png` 无残留。
- **worldTraj（PASS）**：`/give @s minecraft:snowball 16` 并选中槽 1，日志 `traj preview kind=SNOWBALL axis=z ticks=0 x=-8.5000 y=75.2595 z=9.9772`，`20-traj-on.png` 可见石方块处青色终点框；按 `2` 切空槽后日志 `traj preview cleared (no throwable held)`，`21-traj-cleared.png` 无残留框。
- FrameLog 19356 行正常；无 `world tick unavailable`/`world render unavailable`/产品异常；13 条告警均为可选资源与 Narrator `libflite` 缺失。
- 未覆盖：多步飞行轨迹（雪球立即命中，ticks=0）；矿石射线遮挡/隐藏分支；自然生成实体路径；ESP 遮挡模式。
- 注：为便于观察，在临时工作目录的存档中清空了出生点周围方块、生成了 NoAI 鸡并放置了矿石/石头；缓存 `reference-1.21.1` 仅 `allowCommands` 置 1。

## 证据
`evidence/fabric-hud-1.21.1-2026-12-26/`：`summary.md`、`01-hud.png`、`02-arraylist-notification.png`、`03-hud-final.png`、`04-arraylist-notification.png`、`05-arraylist.png`、`06-potion-effect.png`、`07-hud-final.png`、`10-esp-on.png`、`11-esp-off.png`、`12-esp-on.png`、`13-esp-on.png`、`14-esp-off.png`、`15-esp-on.png`、`16-esp-off.png`、`17-ore-on.png`、`18-ore-cleared.png`、`19-ore-disabled.png`、`20-traj-on.png`、`21-traj-cleared.png`、`build.log`、`frames.jsonl`、`launch.log`、`esp-launch.log`、`esp-frames.jsonl`、`world-launch.log`、`world-frames.jsonl`、`ore-log.txt`、`traj-log.txt`。
