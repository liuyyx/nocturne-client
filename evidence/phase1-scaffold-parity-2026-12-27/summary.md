# Phase 1 共享 ScaffoldPresenter parity（1.21.1 / 1.21.2，2026-12-27）

## 配置
- 1.21.1：`probe.jar` 176261B（含 `ScaffoldPresenter`/`ScaffoldBindings`，旧 `ScaffoldOverlay` 仍编译未实例化）+ 1.21.1 缓存 + `reference-1.21.1` + `PROBE_QUICKPLAY=1` + 临时 state `/tmp/p14-sp1211/state`（session `0a3d566f-19c6-4056-9fe6-f1e0d3509661`）；未设 `NOCTURNE_FRAMES`。
- 1.21.2：`probe.jar` 176262B（同结构）+ 1.21.2 缓存 + `/tmp/nocturne-1212-mapped` + 同存档 + quickplay + 临时 state `/tmp/p14-sp1212/state`（session `c5134b0a-869c-4646-8ed1-c38a576b1b8f`）；未设 `NOCTURNE_FRAMES`。
- 两版本写 `state/runtime`（同 session UUID），request 关闭 HUD/names/worldEsp/worldTraj/worldOre/killAura/stealer/invManager，置 `scaffoldDelay=1`、`scaffold=true`；清空上方与脚前目标方块，`/give @s minecraft:stone 16` 选中槽 1。

## 结果：两版本均 PASS（parity 一致）
- **1.21.1**（玩家 `(5.5,77,-2.5)`，yaw 0）：
  - 无材料：`scaffold enabled=true`、`state=no_material`，`ack` 第二行 `no-material 80633628086277`。
  - 给石头后 `state=active`，`ack` 第二行 `active 80730864025241`；日志 `scaffold place x=5 y=76 z=-2 slot=0 before=16 after=15 ok=true placed=1`；`/execute if block 5 76 -2 minecraft:stone run say placed_stone` 输出 `placed_stone`（`1211-scaffold-placed2.png` 显示槽 0 石头×15 与聊天 `placed_stone`）。
  - 槽位：关闭后选中空槽 2，再启用并清空目标 → `scaffold place x=5 y=76 z=-2 slot=0 before=15 after=14 ok=true placed=1`（`1211-scaffold-place2.png` 槽 0 石头×14）；`scaffold=false` 后 `enabled=false`、`state=disabled`，快捷栏恢复槽 2（`1211-scaffold-disabled.png`）。
  - 注：首次测试误清 `(5,76,-1)`（负坐标 floor 计算误差），正确目标 `(5,76,-2)` 清空后放置成功，非产品问题。
  - 工作目录 `/tmp/tmp.XEcx61Q47o` 无 `frames.jsonl`；日志 412 行；无 tick/render unavailable/产品异常栈。
- **1.21.2**（玩家 `(5.5,80,-9.5)`，yaw 0）：
  - 无材料：`state=no_material`（日志）；给石头后 `state=active`，`ack` 第二行 `active 80859594233179`。
  - 日志 `scaffold place x=5 y=79 z=-9 slot=0 before=16 after=15 ok=true placed=1`；`/execute if block ~ ~-1 ~1 minecraft:stone run say placed_stone` 输出 `placed_stone`（`1212-scaffold-placed.png` 槽 0 石头×15）。
  - 槽位：关闭→选槽 2→启用→清空目标 → `scaffold place x=5 y=79 z=-9 slot=0 before=15 after=14 ok=true placed=1`（`1212-scaffold-place2.png` 槽 0 石头×14）；`scaffold=false` 后 `state=disabled`，快捷栏恢复槽 2（`1212-scaffold-disabled.png`）。
  - 工作目录 `/tmp/tmp.X8jeZUkzkZ` 无 `frames.jsonl`；日志 409 行；无 tick/render unavailable/产品异常栈。

## 未覆盖
- `scaffoldDelay` 节奏与随机延迟；四象限朝向；连续耗尽材料转换；黑名单；`paused:inactive`；目标方块入镜截图（在脚前下方，由 execute/聊天确认）；1.21.1/1.21.2 原生新建世界。

## 证据
`evidence/phase1-scaffold-parity-2026-12-27/`：`summary.md`、`1211-scaffold-placed2.png`、`1211-scaffold-place2.png`、`1211-scaffold-disabled.png`、`1211-launch.log`、`1211-state-info.txt`、`1212-scaffold-placed.png`、`1212-scaffold-place2.png`、`1212-scaffold-disabled.png`、`1212-launch.log`、`1212-state-info.txt`。
