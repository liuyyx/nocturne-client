# Fabric 1.19.2 Scaffold 真机验证（2026-12-26）

## 配置
- 当前 `probe.jar`（109937B，含 1.19.2 `ScaffoldOverlay`，`pz` 使用 `method_23321()`=getZ）。
- 1.19.2 缓存（assets 已补全）+ `/tmp/nocturne-1192-mapped` + `reference-1.21.1`（`allowCommands=1`，临时副本降级加载；1.19.2 无 quickplay，手动 Singleplayer→Reference→Play→确认 `I know what I'm doing!`）+ 临时 state `/tmp/p14-sc1192/state`；写 `state/runtime` 为 session UUID（`bc7df4f6-c3c5-4bfa-99e5-9dbea2d2cf6b`），请求关闭 HUD/names/worldEsp/worldTraj/worldOre/killAura/stealer/invManager，置 `scaffoldDelay=1`、`scaffold=true`。
- 玩家位于 `(0.5, 83.0, -7.5)`，朝向 +z。

## 结果（PASS）
- 无材料：`scaffold enabled=true`、`scaffold state=no_material`，`ack` 第二行 `no-material 67958017560128`。
- `/give @s minecraft:stone 16` 后 `scaffold state=active`，`ack` 第二行 `active 67970285954745`；清空目标 `(0,82,-7)`（`Changed the block at 0, 82, -7`）后日志：
  - `scaffold place x=0 y=82 z=-7 slot=0 before=16 after=15 ok=true placed=1`（`01-scaffold-placed.png` 显示已放置石头方块与 Stone×15）。
  - `/execute if block 0 82 -7 minecraft:stone run say placed_stone` → `placed_stone`。
- 槽位测试：关闭后选中空槽 2，再启用并清空目标 → `scaffold place x=0 y=82 z=-7 slot=0 before=15 after=14 ok=true placed=1`（自动切槽 0，`02-scaffold-place2-slot0.png` 显示槽 0 石头×14）；`scaffold=false` 后 `enabled=false`、`state=disabled`，快捷栏恢复选中槽 2（`03-scaffold-disabled-slot-restored.png`）。
- 共 2 次 place 日志；FrameLog 4305 行正常；无 `world tick unavailable`/`world render unavailable`/产品异常栈；bad 9 为可选资源缺失与降级世界数据包 `MapLike` 非致命告警（日志行数放大到 5678）。

## 未覆盖
- `scaffoldDelay` 节奏与随机延迟；四象限朝向目标；连续放置耗尽材料后的 `no_material` 转换；黑名单方块筛选；`paused:inactive`（窗口失焦）分支；1.19.2 原生存档新建。

## 证据
`evidence/fabric-scaffold-1.19.2-2026-12-26/`：`summary.md`、`01-scaffold-placed.png`、`02-scaffold-place2-slot0.png`、`03-scaffold-disabled-slot-restored.png`、`frames.jsonl`、`launch.log`。
