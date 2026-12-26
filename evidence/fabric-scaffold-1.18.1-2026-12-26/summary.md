# Fabric 1.18.1 Scaffold 真机验证（2026-12-26）

## 配置
- 当前 `probe.jar`（109745B，含 1.18.1 `ScaffoldOverlay` 与共享 `nocturne.movement.Scaffold`）。
- 1.18.1 缓存 + `/tmp/nocturne-1181-mapped` + `reference-1.21.1` 降级副本（`allowCommands=1`，临时副本降级加载；手动 Singleplayer→Reference→Play，通过旧版本 + Experimental Settings 双确认，后者按钮 y≈0.567）+ 临时 state `/tmp/p14-sc1181/state`；写 `state/runtime` 为 session UUID（`2696ca91-3930-418d-baee-542e0f9917f8`），请求关闭 HUD/names/worldEsp/worldTraj/worldOre/killAura/stealer/invManager，置 `scaffoldDelay=1`、`scaffold=true`。
- 玩家位于 `(-0.5, 79.0, 27.5)`，朝向 +z，站在草地；清空前方 `(-3..2, 79..84, 28..33)` 区域。

## 结果（PASS）
- 无材料：`scaffold enabled=true`、`scaffold state=no_material`，`ack` 第二行 `no-material 70262761304046`。
- `/give @s minecraft:stone 16` 并选中槽 1 后 `scaffold state=active`，`ack` 第二行 `active 70280300433727`；清空目标 `(-1,78,28)`（`Changed the block at -1, 78, 28`）后日志：
  - `scaffold place x=-1 y=78 z=28 slot=0 before=16 after=15 ok=true placed=1`
  - `/execute if block -1 78 28 minecraft:stone run say placed_stone` → `placed_stone`
  - `01b-scaffold-placed.png` 显示快捷栏槽 0 石头×15；目标方块位于脚前下方、被 HUD 遮挡未入镜，由命令与聊天确认。
- 槽位测试：关闭后选中空槽 2，再启用并清空目标 → `scaffold place x=-1 y=78 z=28 slot=0 before=15 after=14 ok=true placed=1`（自动切槽 0，`02-scaffold-place2-slot0.png` 显示槽 0 石头×14）；`scaffold=false` 后 `enabled=false`、`state=disabled`，快捷栏恢复选中槽 2（`03-scaffold-disabled-slot-restored.png`）。
- 共 2 次 place 日志；FrameLog 6212 条正常；日志 5728 行；无 `world tick unavailable`/`world render unavailable`/产品异常栈；告警为离线认证/Realms/OpenAL/缺失声音与降级数据包告警。

## 未覆盖
- `scaffoldDelay` 节奏与随机延迟；四象限朝向目标；连续放置耗尽材料后的 `no_material` 转换；黑名单方块筛选；`paused:inactive`（窗口失焦）分支；目标方块入镜截图；1.18.1 原生存档新建。

## 证据
`evidence/fabric-scaffold-1.18.1-2026-12-26/`：`summary.md`、`01-scaffold-placed.png`、`01b-scaffold-placed.png`、`02-scaffold-place2-slot0.png`、`03-scaffold-disabled-slot-restored.png`、`frames.jsonl`、`launch.log`。
