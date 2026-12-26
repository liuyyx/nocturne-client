# Fabric 1.21.1 Scaffold 真机验证（2026-12-26）

## 配置
- 新 `probe.jar` 12-26 18:42 构建（121779B，含 1.21.1 `ScaffoldOverlay`，`pz` 使用 `method_23321()`=getZ）。
- 缓存 + `reference-1.21.1`（`allowCommands=1`）+ `PROBE_QUICKPLAY=1` + 临时 state `/tmp/p14-sc1211/state`；写 `state/runtime` 为 request session UUID（`73141d25-4cdf-43ac-a3f9-b255e2bee562`），再写请求关闭 HUD/names/worldEsp/worldTraj/worldOre/killAura/stealer/invManager，置 `scaffoldDelay=1`、`scaffold=true`。

## 结果（PASS）
- 无材料：`scaffold enabled=true`、`scaffold state=no_material`，`ack` 第二行 `no-material 53040354349307`。
- `/give @s minecraft:stone 16` 后 `scaffold state=active`，`ack` 第二行 `active 53055961310860`；`/setblock ~ ~-1 ~1 minecraft:air` 清空目标（`Changed the block at 0, 76, 1`）后日志：
  - `scaffold place x=0 y=76 z=1 slot=0 before=16 after=15 ok=true placed=1`（生存模式，材料 16→15；`01-scaffold-placed.png` 显示已放置的石头方块与 Stone×15）。
  - `/execute if block 0 76 1 minecraft:stone run say placed_stone` → `placed_stone`。
- 槽位测试：关闭后选中空槽 2，再启用并清空目标 → `scaffold place x=0 y=76 z=1 slot=0 before=15 after=14 ok=true placed=1`（自动切槽 0，`02-scaffold-place2-slot0.png` 显示槽 0 石头×14）；`scaffold=false` 后 `enabled=false`、`state=disabled`，快捷栏恢复选中槽 2（`03-scaffold-disabled-slot-restored.png`）。
- 共 2 次 place 日志；FrameLog 7938 行正常；无 `world tick unavailable`/`world render unavailable`/崩溃/异常栈；13 条告警为可选资源与 Narrator `libflite` 缺失。

## 未覆盖
- `scaffoldDelay` 节奏与随机延迟；四象限朝向目标；连续放置耗尽材料后的 `no_material` 转换；黑名单方块筛选；`paused:inactive`（窗口失焦）分支；出生点非平整地面的其他地形。

## 证据
`evidence/fabric-scaffold-1.21.1-2026-12-26/`：`summary.md`、`01-scaffold-placed.png`、`02-scaffold-place2-slot0.png`、`03-scaffold-disabled-slot-restored.png`、`scaffold-log.txt`、`frames.jsonl`、`launch.log`。
