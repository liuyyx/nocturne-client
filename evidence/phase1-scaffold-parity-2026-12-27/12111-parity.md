# 1.21.11 共享 ScaffoldPresenter parity（2026-12-27）

- 当前 `1.21.11/probe.jar`（175798B，含 `ScaffoldPresenter`/`ScaffoldBindings`，旧 `ScaffoldOverlay` 仍编译未实例化）；1.21.11 缓存（Java 21、assets 29）+ `reference-1.21.1` 降级副本 + `PROBE_QUICKPLAY=1` + 临时 state `/tmp/p14-sp12111/state`（session `9b5cc9e0-3d4a-4fd2-9d04-aeabb5a87bff`）；**未设 `NOCTURNE_FRAMES`**；Welcome→Continue 入世 `(-4.5,75,2.5)`。
- 写 `state/runtime`（同 session UUID），request 关闭 HUD/names/worldEsp/worldTraj/worldOre/killAura/stealer/invManager，置 `scaffoldDelay=1`、`scaffold=true`；`/tp @s ~ ~ ~ 0 0`、清空上方与脚前目标 `/setblock ~ ~-1 ~1 minecraft:air`（`Changed the block at -5, 74, 3`），`/give @s minecraft:stone 16` 选中槽 1。
- **结果：PASS**
  - 无材料：`scaffold enabled=true`、`state=no_material`（ack 第二行 `no-material` 阶段见日志）。
  - 给石头后 `state=active`，ack 第二行 `active 82025325053417`；日志 `scaffold place x=-5 y=74 z=3 slot=0 before=16 after=15 ok=true placed=1`；`/execute if block ~ ~-1 ~1 minecraft:stone run say placed_stone` 输出 `placed_stone`（`12111-scaffold-placed.png` 显示槽 0 石头×15 与聊天 `placed_stone`）。
  - 槽位：关闭后选中空槽 2，再启用并清空目标 → `scaffold place x=-5 y=74 z=3 slot=0 before=15 after=14 ok=true placed=1`（`12111-scaffold-place2.png` 槽 0 石头×14）；`scaffold=false` 后 `enabled=false`、`state=disabled`，快捷栏恢复槽 2（`12111-scaffold-disabled.png`）。
  - 工作目录 `/tmp/tmp.RbW5Zx1iwp` 无 `frames.jsonl`；日志 380 行；无 `world tick unavailable`/`world render unavailable`/产品异常栈。

## 未覆盖
- `scaffoldDelay` 节奏与随机延迟；四象限朝向；耗尽材料转换；黑名单；`paused:inactive`；目标方块入镜截图（在脚前下方，由 execute/聊天确认）；1.21.11 原生新建世界。

## 证据
`evidence/phase1-scaffold-parity-2026-12-27/`：`12111-parity.md`、`12111-scaffold-placed.png`、`12111-scaffold-place2.png`、`12111-scaffold-disabled.png`、`12111-launch.log`、`12111-state-info.txt`。
