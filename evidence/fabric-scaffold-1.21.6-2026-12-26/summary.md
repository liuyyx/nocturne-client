# Fabric 1.21.6 Scaffold 真机验证（2026-12-26）

## 配置
- 当前 `probe.jar`（121450B，含 1.21.6 `ScaffoldOverlay`，`pz` 使用 `method_23321()`=getZ）。
- 1.21.6 缓存 + `/tmp/nocturne-1216-mapped` + `reference-1.21.1`（`allowCommands=1`）+ quickplay + 临时 state `/tmp/p14-ws1216/state`；session `184756fb-f98e-4371-8ee5-c226cb57b077`。
- 关闭 names/worldEsp/worldTraj/worldOre/killAura/stealer/invManager，置 `scaffoldDelay=1`、`scaffold=true`；玩家位于 `(1.5, 83.0, 9.5)`，朝向 +z。

## 结果（PASS）
- 无材料：`scaffold enabled=true`、`scaffold state=no_material`（ack `no-material ...`）。
- `/give @s minecraft:stone 16` 后 `scaffold state=active`，`ack` 第二行 `active 60104463277784`；清空目标 `(1,82,10)` 后日志：
  - `scaffold place x=1 y=82 z=10 slot=0 before=16 after=15 ok=true placed=1`（`01-scaffold-placed.png` 显示石头方块与 Stone×15）。
  - `/execute if block 1 82 10 minecraft:stone run say placed_stone` → `placed_stone`。
  - 再次清空目标：`scaffold place x=1 y=82 z=10 slot=0 before=15 after=14 ok=true placed=2`。
- 槽位测试：关闭后选中空槽 2，再启用并清空目标 → `scaffold place x=1 y=82 z=10 slot=0 before=14 after=13 ok=true placed=1`（自动切槽 0，`02-scaffold-place2-slot0.png`）；`scaffold=false` 后 `enabled=false`、`state=disabled`，快捷栏恢复选中槽 2（`03-scaffold-disabled-slot-restored.png`）。
- 共 3 次 place 日志；FrameLog 29451 行；无 `world tick unavailable`/`world render unavailable`/崩溃/异常栈；13 条告警为可选资源与 Narrator `libflite` 缺失。

## 未覆盖
- `scaffoldDelay` 节奏与随机延迟；四象限朝向目标；耗尽材料后的 `no_material` 转换；黑名单筛选；`paused:inactive`（窗口失焦）分支。

## 证据
`evidence/fabric-scaffold-1.21.6-2026-12-26/`：`summary.md`、`01-scaffold-placed.png`、`02-scaffold-place2-slot0.png`、`03-scaffold-disabled-slot-restored.png`、`scaffold-log.txt`、`frames.jsonl`、`launch.log`。
