# 1.21.11 WorldPresenter parity + 正式运行门控（2026-12-27）

## 配置
- 当前 `1.21.11/probe.jar`（150966B，含 `Host`/`WorldPresenter`/`WorldBindings`，旧 `WorldOverlay` 仍编译未实例化）；1.21.11 缓存（Java 21、assets 29）+ `reference-1.21.1` 降级副本 + `PROBE_QUICKPLAY=1` + 临时 state `/tmp/p14-par12111/state`（session `b8e011f9-3b1c-4f74-9094-45dcfd6442cc`）；**未设 `NOCTURNE_FRAMES`**；Welcome→Continue 后入世 `(0.5,82,5.5)`。
- 写 `state/runtime`（同 session UUID），request 关闭 HUD/模块，置 `names=true`、`worldEsp=true`；场景 `/fill -3 82 4 3 86 13 air`、tp `(0.5,82,5.5) 0 10`、`/summon minecraft:chicken 0.5 83 8.5 {NoAI:1b}`。

## 结果：全部 PASS
- **names/worldEsp（PASS）**：`12111-01-esp-on.png` 鸡显示青色 `Entity` 名牌+青色细框；`worldEsp=false` 且 `names=false` 后 `12111-02-esp-off.png` 框与标签均消失；恢复 `names=true` 后 `12111-03-names-off.png` 标签重现、框不出现。
- **worldOre（PASS）**：`/setblock 0 83 9 minecraft:diamond_ore` → `ores filter=all marks=1 [0,83,9=diamond]`；`12111-04-ore-on.png` 显示 `Diamond Ore` 标签与橙/青框；改 stone → `marks=0`（`12111-05-ore-cleared.png`）；关闭 → `world feature ore=false cleared`。
- **worldTraj（PASS）**：give 雪球选槽 1 → `traj preview kind=SNOWBALL axis=z ticks=0 x=0.5000 y=83.2595 z=6.9772`，`12111-06-traj-on.png` 石方块处有青色终点框；切槽 2 → `traj preview cleared (no throwable held)`（`12111-07-traj-cleared.png` 无框）。
- **runtime tokens/ack（PASS）**：初始 `ack` 第二行 `active 78134413149133`（names/worldEsp），traj 清空后 `idle 78217608461761`，与 1.21.1/1.21.2 旧行为一致。
- **F8 正式运行门控（PASS）**：未设 `NOCTURNE_FIXTURE`（settings!=null）时，玩家坐标 `[0.5,82,5.5]` → 按 F8 后 `/data get entity @s Pos` 仍为 `[0.5,82,5.5]`，日志无 `Fixture reset`（`12111-gate.txt`）；**未生成 `frames.jsonl`**（工作目录 `/tmp/tmp.tELmbpunwz`）。
- **NOCTURNE_FIXTURE=1 快速另启（PASS）**：state `/tmp/p14-fix12111/state`，入世 `(-4.5,76,-9.5)` → F8 后 Teleported 至 `(0.5,4.0,0.5)`，Pos 实测 `[0.5,4.0,0.5]`（`12111-fixture-gate.txt`）；该工作目录 `/tmp/tmp.cXrL6nmZ1Q` 亦无 `frames.jsonl`。
- 日志：正式运行 305 行；无 `world tick unavailable`/`world render unavailable`/`product trajectory read failed`/产品异常栈；告警为离线认证/可选资源/Narrator 缺失。

## 未覆盖
- 多步飞行轨迹（雪球立即命中，ticks=0）；矿石遮挡/隐藏；自然生成实体；ESP 遮挡模式；1.21.11 KillAura/Scaffold/Stealer/InvManager；原生新建世界。

## 证据
`evidence/phase1-world-parity-2026-12-27/`：`12111-parity.md`、`12111-01..07*.png`、`12111-ore-log.txt`、`12111-traj-log.txt`、`12111-launch.log`、`12111-gate.txt`、`12111-fixture-launch.log`、`12111-fixture-gate.txt`。
