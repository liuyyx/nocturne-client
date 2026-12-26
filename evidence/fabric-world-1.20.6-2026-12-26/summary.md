# Fabric 1.20.6 世界层真机验证（2026-12-26）

## 配置
- 当前 `probe.jar`（100324B，含 1.20.6 `Host`/`HudOverlay`/`WorldOverlay`/`KillAuraOverlay`）。
- 1.20.6 缓存 + `/tmp/nocturne-1206-mapped` + `reference-1.21.1`（`allowCommands=1`，临时副本降级加载）+ quickplay + 临时 state `/tmp/p14-wk1206/state`；写 `state/runtime` 为 session UUID（`f2e13eb6-674e-43a8-9df7-a00f8e6c694b`）。
- quickplay 弹出 `Downgrading a world is not supported`，经 UI 确认 `I know what I'm doing!` 后成功加载（`Starting integrated minecraft server version 1.20.6`，玩家 `(9.5, 76.0, -2.5)`）；`/fill 6 76 -5 13 80 1 minecraft:air`、`/tp @s 9.5 76 -2.5 0 25`、`/summon minecraft:chicken 9.5 76 -0.5 {NoAI:1b}`；请求关闭 HUD/功能模块，置 `names=true`、`worldEsp=true`。

## 结果（全部 PASS）
- **names/worldEsp（PASS）**：`01-esp-on.png` 鸡显示青色 `Entity` 名牌与青色细框；置 `worldEsp=false` 后 `02-esp-off.png` 青框消失、名牌保留；置 `names=false` 后 `03-names-off.png` 名牌消失。
- **worldOre（PASS）**：`/setblock ~ ~1 ~2 minecraft:diamond_ore`（`Changed the block at 9, 77, -1`）→ 日志 `world feature ore=true`、`ores filter=all marks=1 [9,77,-1=diamond]`；`04-ore-on.png` 可见矿物框；后退重拍 `04b-ore-label.png` 显示 `Diamond Ore` 标签与框；改 stone → `ores filter=all marks=0`，`05-ore-cleared.png` 清除；`worldOre=false` → `world feature ore=false cleared`。
- **worldTraj（PASS）**：`/give @s minecraft:snowball 16` 并选中槽 1 → 日志 `traj preview kind=SNOWBALL axis=z ticks=0 x=9.5000 y=77.5200 z=-3.0000`，`06-traj-on.png` 石方块处青色终点框；按 `2` 切空槽 → `traj preview cleared (no throwable held)`，`07-traj-cleared.png` 无框。
- FrameLog 17933 行；无 `world tick unavailable`/`world render unavailable`/崩溃/异常栈；13 条告警为可选资源与 Narrator `libflite` 缺失。

## 未覆盖
- 多步飞行轨迹（雪球立即命中，ticks=0）；矿石射线遮挡/隐藏分支；自然生成实体路径；ESP 遮挡模式；1.20.6 原生存档新建（本次为降级加载 Reference 临时副本）。

## 证据
`evidence/fabric-world-1.20.6-2026-12-26/`：`summary.md`、`01-esp-on.png`、`02-esp-off.png`、`03-names-off.png`、`04-ore-on.png`、`04b-ore-label.png`、`05-ore-cleared.png`、`06-traj-on.png`、`07-traj-cleared.png`、`ore-log.txt`、`traj-log.txt`、`frames.jsonl`、`launch.log`。
