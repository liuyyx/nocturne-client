# Fabric 1.19.2 世界层真机验证（2026-12-26）

## 配置
- 当前 `probe.jar`（100435B，含 1.19.2 `Host`/`HudOverlay`/`WorldOverlay`/`KillAuraOverlay`）。
- 1.19.2 缓存（assets 已补全）+ `/tmp/nocturne-1192-mapped` + `reference-1.21.1`（`allowCommands=1`，临时副本降级加载）+ 临时 state `/tmp/p14-wk1192/state`；写 `state/runtime` 为 session UUID（`782b979c-b083-4525-91f3-f715bd9e08ed`）。
- 1.19.2 不支持 quickplay：手动 Singleplayer → Reference → Play Selected World → `Downgrading a world is not supported` → `I know what I'm doing!` 后加载（`NocturneTest logged in ... at (4.5, 82.0, -8.5)`；`nameScale 100 fontHeight 9`）。
- `/fill ~-3 ~ ~-2 ~3 ~4 ~5 minecraft:air`、`/tp @s ~ ~ ~ 0 25`、`/summon minecraft:chicken ~ ~ ~2 {NoAI:1b}`；请求关闭 HUD/功能模块，置 `names=true`、`worldEsp=true`。

## 结果（全部 PASS）
- **names/worldEsp（PASS）**：`01-esp-on.png` 鸡显示青色 `Entity` 名牌与青色细框；`worldEsp=false` 后 `02-esp-off.png` 青框消失、名牌保留；`names=false` 后 `03-names-off.png` 名牌消失。
- **worldOre（PASS）**：`/setblock ~ ~1 ~2 minecraft:diamond_ore`（`Changed the block at 4, 83, -7`）→ 日志 `world feature ore=true`、`ores filter=all marks=1 [4,83,-7=diamond]`；`04-ore-on.png` 可见矿物框；`04c-ore-label.png` 显示 `Diamond Ore` 标签与框；改 stone → `ores filter=all marks=0`，`05-ore-cleared.png` 清除；`worldOre=false` → `world feature ore=false cleared`。
- **worldTraj（PASS）**：`/give @s minecraft:snowball 16` 并选中槽 1 → 日志 `traj preview kind=SNOWBALL axis=z ticks=0 x=4.5000 y=83.5200 z=-7.0000`，`06-traj-on.png` 石方块处青色终点框；按 `2` 切空槽 → `traj preview cleared (no throwable held)`，`07-traj-cleared.png` 无框。
- FrameLog 22863 行；无 `world tick unavailable`/`world render unavailable`/产品异常栈；bad 9 为可选资源缺失与降级世界数据包 `MapLike` 非致命告警（日志行数放大到 5797）。

## 未覆盖
- 多步飞行轨迹（雪球立即命中，ticks=0）；矿石射线遮挡/隐藏分支；自然生成实体路径；ESP 遮挡模式；1.19.2 原生存档新建。

## 证据
`evidence/fabric-world-1.19.2-2026-12-26/`：`summary.md`、`01-esp-on.png`、`02-esp-off.png`、`03-names-off.png`、`04-ore-on.png`、`04c-ore-label.png`、`05-ore-cleared.png`、`06-traj-on.png`、`07-traj-cleared.png`、`ore-log.txt`、`traj-log.txt`、`frames.jsonl`、`launch.log`。
