# Fabric 1.19.4 世界层真机验证（2026-12-26）

## 配置
- 当前 `probe.jar`（100549B，含 1.19.4 `Host`/`HudOverlay`/`WorldOverlay`/`KillAuraOverlay`）。
- 1.19.4 缓存（assets 已补全）+ `/tmp/nocturne-1194-mapped` + `reference-1.21.1`（`allowCommands=1`，临时副本降级加载）+ 临时 state `/tmp/p14-wk1194/state`；写 `state/runtime` 为 session UUID（`4cb4a14a-3737-4ed0-963a-e31491aac984`）。
- 1.19.4 不支持 quickplay：手动 Singleplayer → Reference → Play Selected World → `Downgrading a world is not supported` → `I know what I'm doing!` 后加载（`NocturneTest logged in ... at (-3.5, 76.0, 0.5)`；`nameScale 100 fontHeight 9`）。
- `/fill -7 76 -3 0 80 4 minecraft:air`、`/tp @s -3.5 76 0.5 0 25`、`/summon minecraft:chicken -3.5 76 2.5 {NoAI:1b}`；请求关闭 HUD/功能模块，置 `names=true`、`worldEsp=true`。

## 结果（全部 PASS）
- **names/worldEsp（PASS）**：`01-esp-on.png` 鸡显示青色 `Entity` 名牌与青色细框；`worldEsp=false` 后 `02-esp-off.png` 青框消失、名牌保留；`names=false` 后 `03-names-off.png` 名牌消失。
- **worldOre（PASS）**：`/setblock ~ ~1 ~2 minecraft:diamond_ore`（`Changed the block at -4, 77, 2`）→ 日志 `world feature ore=true`、`ores filter=all marks=1 [-4,77,2=diamond]`；`04-ore-on.png` 可见矿物框；后退重拍 `04b-ore-label.png` 显示 `Diamond Ore` 标签与框；改 stone → `ores filter=all marks=0`，`05-ore-cleared.png` 清除；`worldOre=false` → `world feature ore=false cleared`。
- **worldTraj（PASS）**：`/give @s minecraft:snowball 16` 并选中槽 1 → 日志 `traj preview kind=SNOWBALL axis=z ticks=0 x=-3.5000 y=77.5200 z=0.0000`，`06-traj-on.png` 石方块处青色终点框；按 `2` 切空槽 → `traj preview cleared (no throwable held)`，`07-traj-cleared.png` 无框。
- FrameLog 25932 行；无 `world tick unavailable`/`world render unavailable`/产品异常栈；bad 9 为可选资源缺失/降级世界数据包 `MapLike` 告警（服务端非致命）。

## 未覆盖
- 多步飞行轨迹（雪球立即命中，ticks=0）；矿石射线遮挡/隐藏分支；自然生成实体路径；ESP 遮挡模式；1.19.4 原生存档新建。

## 证据
`evidence/fabric-world-1.19.4-2026-12-26/`：`summary.md`、`01-esp-on.png`、`02-esp-off.png`、`03-names-off.png`、`04-ore-on.png`、`04b-ore-label.png`、`05-ore-cleared.png`、`06-traj-on.png`、`07-traj-cleared.png`、`ore-log.txt`、`traj-log.txt`、`frames.jsonl`、`launch.log`。
