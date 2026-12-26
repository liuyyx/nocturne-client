# Fabric 1.21.2 世界层真机验证（2026-12-26）

## 配置
- `probe.jar` 12-26 19:02 构建（82676B，含 1.21.2 `Host`（outline alpha `0x4c000000` 已修）与 `WorldOverlay`：names/worldEsp/worldTraj/worldOre）。
- 1.21.2 缓存 + `1.21.1/reference-1.21.1`（`allowCommands=1`，在临时 work 目录自动升级副本）+ `PROBE_QUICKPLAY=1` + 临时 state `/tmp/p14-world1212/state`；写 `state/runtime` 为 session UUID（`e42f52d9-d44f-4315-8a73-b23cd6dfeba2`），请求关闭 HUD 7 组件与功能模块，置 `names=true`、`worldEsp=true`。
- 世界升级后玩家 `(2.5, 80.0, -8.5)`；为观察目标执行 `/fill -1 80 -11 6 84 1 minecraft:air`、`/tp @s 2.5 80 -8.5 0 10`、`/summon minecraft:chicken 2.5 80 -6.5 {NoAI:1b}`。

## 结果（全部 PASS）
- **names/worldEsp（PASS）**：`01-esp-on.png` 中鸡显示青色 `Entity` 名牌与青色细框（左侧/右侧/顶部边框可见）；置 `worldEsp=false` 后 `02-esp-off.png` 青框消失（裁剪对比确认），`names` 仍保留 `Entity` 标签。
- **worldOre（PASS）**：`/setblock ~ ~1 ~2 minecraft:diamond_ore`（`Changed the block at 2, 81, -7`）后日志 `world feature ore=true`、`ores filter=all marks=1 [2,81,-7=diamond]`；`03-ore-on.png` 显示矿石框与 `Diamond Ore` 标签；改 `/setblock ... minecraft:stone` 后日志 `ores filter=all marks=0`，`04-ore-cleared.png` 框/标签消失；`worldOre=false` 后日志 `world feature ore=false cleared`。
- **worldTraj（PASS）**：`/give @s minecraft:snowball 16` 并选中槽 1，日志 `traj preview kind=SNOWBALL axis=z ticks=0 x=2.5000 y=81.2595 z=-7.0228`，`05-traj-on.png` 在石方块处显示青色终点框；按 `2` 切空槽后日志 `traj preview cleared (no throwable held)`，`06-traj-cleared.png` 无残留框。
- FrameLog 13943 行正常；无 `world tick unavailable`/`world render unavailable`/崩溃/异常栈；13 条告警为可选资源与 Narrator `libflite` 缺失。

## 未覆盖
- 多步飞行轨迹（雪球立即命中，ticks=0）；矿石射线遮挡/隐藏分支；自然生成实体路径；ESP 遮挡模式；1.21.2 KillAura/Scaffold/Stealer/InvManager（未提供适配器/未测）。

## 证据
`evidence/fabric-world-1.21.2-2026-12-26/`：`summary.md`、`01-esp-on.png`、`02-esp-off.png`、`03-ore-on.png`、`04-ore-cleared.png`、`05-traj-on.png`、`06-traj-cleared.png`、`ore-log.txt`、`traj-log.txt`、`frames.jsonl`、`launch.log`。
