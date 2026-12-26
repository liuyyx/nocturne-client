# Fabric 1.20.6 Scaffold 真机验证（2026-12-26）

## 配置
- 当前 `probe.jar`（109829B，含 1.20.6 `ScaffoldOverlay`，`pz` 使用 `method_23321()`=getZ）。
- 1.20.6 缓存 + `/tmp/nocturne-1206-mapped` + `reference-1.21.1`（`allowCommands=1`，临时副本降级加载；quickplay 弹 `Downgrading a world is not supported`，UI 确认 `I know what I'm doing!`）+ 临时 state `/tmp/p14-sc1206/state`；写 `state/runtime` 为 session UUID（`ca5b0511-5a81-45fc-ad68-87e588197bf6`），请求关闭 HUD/names/worldEsp/worldTraj/worldOre/killAura/stealer/invManager，置 `scaffoldDelay=1`、`scaffold=true`。
- 玩家位于 `(-6.5, 74.0, 2.5)`，朝向 +z。

## 结果（PASS）
- 无材料：`scaffold enabled=true`、`scaffold state=no_material`（ack `no-material ...`）。
- `/give @s minecraft:stone 16` 后 `scaffold state=active`，`ack` 第二行 `active 62143319471108`；清空目标 `(-7,73,3)`（`Changed the block at -7, 73, 3`）后日志：
  - `scaffold place x=-7 y=73 z=3 slot=0 before=16 after=15 ok=true placed=1`（`01-scaffold-placed.png` 显示石头方块与 Stone×15）。
  - `/execute if block -7 73 3 minecraft:stone run say placed_stone` → `placed_stone`。
- 槽位测试：关闭后选中空槽 2，再启用并清空目标 → `scaffold place x=-7 y=73 z=3 slot=0 before=15 after=14 ok=true placed=1`（自动切槽 0，`02-scaffold-place2-slot0.png` 显示槽 0 石头×14）；`scaffold=false` 后 `enabled=false`、`state=disabled`，快捷栏恢复选中槽 2（`03-scaffold-disabled-slot-restored.png`）。
- 共 2 次 place 日志；FrameLog 10072 行正常；无 `world tick unavailable`/`world render unavailable`/崩溃/异常栈；13 条告警为可选资源与 Narrator `libflite` 缺失。

## 未覆盖
- `scaffoldDelay` 节奏与随机延迟；四象限朝向目标；连续放置耗尽材料后的 `no_material` 转换；黑名单方块筛选；`paused:inactive`（窗口失焦）分支；1.20.6 原生存档新建。

## 证据
`evidence/fabric-scaffold-1.20.6-2026-12-26/`：`summary.md`、`01-scaffold-placed.png`、`02-scaffold-place2-slot0.png`、`03-scaffold-disabled-slot-restored.png`、`frames.jsonl`、`launch.log`。
