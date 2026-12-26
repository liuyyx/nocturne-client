# Fabric 1.21.6 世界层真机验证（2026-12-26）

## 配置
- 当前 `probe.jar`（100307B，含 1.21.6 `Host`/`HudOverlay`/`WorldOverlay`/`KillAuraOverlay`）。
- 1.21.6 缓存 + `/tmp/nocturne-1216-mapped` + `1.21.1/reference-1.21.1`（`allowCommands=1`，临时副本自动升级）+ quickplay + 临时 state `/tmp/p14-wk1216/state`；写 `state/runtime` 为 session UUID（`94f8a7bb-176d-475f-b7ad-06c5ac911f4d`）。
- 玩家升级后位于 `(9.5, 83.0, -4.5)`；`/fill 6 83 -7 13 87 -1 minecraft:air` 清空，`/tp @s 9.5 83 -4.5 0 25`、`/summon minecraft:chicken 9.5 83 -2.5 {NoAI:1b}`；请求关闭 HUD/功能模块，置 `names=true`、`worldEsp=true`。

## 结果
- **worldEsp（PASS）**：`01-esp-on.png` 鸡周围可见青色细框；`worldEsp=false` 后 `02-esp-off.png` 青框消失（裁剪对比确认）。
- **names（FAIL）**：`names=true` 时未出现 `Entity` 名牌（`01-esp-on.png` 中无青色文字像素，统计 cyan-ish=0）；同时 `worldOre` 的 `Diamond Ore` 标签（`ORE_LABEL_COLOR=0xFFFFE0A0`，alpha=FF）可正常显示，说明 `Host.centered` 文本矩阵可用；根因定位为 `NameTagStyle.DEFAULT_COLOR=0x22FFDD` 无 alpha（alpha=0），1.21.6 `DrawContext.drawText` 下透明不可见。修复方向：`Host.centered` 对 `color` 补 alpha（如 `(color & 0xffffff) | 0xFF000000`）。**未修复，保留为 FAIL**。
- **worldOre（PASS）**：`/setblock ~ ~1 ~2 minecraft:diamond_ore`（`Changed the block at 9, 84, -5`）→ 日志 `world feature ore=true`、`ores filter=all marks=1 [9,84,-5=diamond]`；`03-ore-on.png` 显示矿石框与 `Diamond Ore` 标签；改 stone → `ores filter=all marks=0`，`04-ore-cleared.png` 清除；`worldOre=false` → `world feature ore=false cleared`。
- **worldTraj（PASS）**：`/give @s minecraft:snowball 16` 并选中槽 1 → 日志 `traj preview kind=SNOWBALL axis=z ticks=0 x=9.5000 y=84.2595 z=-5.0228`，`05-traj-on.png` 石方块处青色终点框；按 `2` 切空槽 → `traj preview cleared (no throwable held)`，`06-traj-cleared.png` 无框。
- FrameLog 64763 行；无 `world tick unavailable`/`world render unavailable`/崩溃/异常栈；13 条告警为可选资源与 Narrator `libflite` 缺失。

## 未覆盖
- names 名牌修复后复测；多步飞行轨迹（ticks=0）；矿石遮挡分支；自然生成实体路径；ESP 遮挡模式。

## 6. names 修复复测（PASS，2026-12-26 后续）
- 当前 `probe.jar`（121450B，含 `Host.centered` alpha 修复：`(color & 0xffffff) | 0xFF000000`、Scaffold/Stealer 适配）；1.21.6 缓存 + `/tmp/nocturne-1216-mapped` + `reference-1.21.1`（allowCommands=1）+ quickplay + 临时 state `/tmp/p14-ws1216/state`（session `184756fb-f98e-4371-8ee5-c226cb57b077`）。
- `/fill ~-3 ~ ~-1 ~3 ~4 ~5 minecraft:air`、`/tp @s ~ ~ ~ 0 25`、`/summon minecraft:chicken ~ ~ ~2 {NoAI:1b}`；`names=true`、`worldEsp=true` 时 `07-names-on.png` 中鸡上方显示青色 `Entity` 名牌（非透明）与青色细框；置 `names=false` 后 `08-names-off.png` 名牌消失，青框仍在（worldEsp=true）。
- FrameLog 29451 行；无 tick/render unavailable/崩溃/异常栈，13 条告警为可选资源与 Narrator `libflite` 缺失。**names PASS**。

## 证据
`evidence/fabric-world-1.21.6-2026-12-26/`：`summary.md`、`01-esp-on.png`、`02-esp-off.png`、`03-ore-on.png`、`04-ore-cleared.png`、`05-traj-on.png`、`06-traj-cleared.png`、`07-names-on.png`、`08-names-off.png`、`ore-log.txt`、`traj-log.txt`、`frames.jsonl`、`launch.log`、`ws-launch.log`、`ws-frames.jsonl`。
