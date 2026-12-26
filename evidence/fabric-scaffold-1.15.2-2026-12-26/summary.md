# Fabric 1.15.2 Scaffold 真机验证（2026-12-26）

## 配置
- 当前 `probe.jar`（108478B，含 1.15.2 `ScaffoldOverlay` 与共享 `nocturne.movement.Scaffold`）。
- 1.15.2 缓存（Java 8、assets 1.15）+ `/tmp/nocturne-1152-mapped` + `reference-1.21.1` 降级副本（`allowCommands=1`，手动 Singleplayer→Reference→Play→`Load Anyway`，窗口 x≈0.31,y≈0.60）+ 临时 state `/tmp/p14-sc1152/state`；写 `state/runtime` 为 session UUID（`bf960703-14af-42b8-a1ae-a0fd40038caf`），请求关闭 HUD/names/worldEsp/worldTraj/worldOre/killAura/stealer/invManager，置 `scaffoldDelay=1`、`scaffold=true`。
- 玩家位于 `(6.5, 72.0, 24.5)`，朝向 +z，站在地面；清空目标 `(6,71,25)` 与前方 `(5..8, 72..76, 25..29)`。

## 结果（PASS）
- 无材料：`scaffold enabled=true`、`scaffold state=no_material`，`ack` 第二行 `no-material 71546539612330`。
- `/give @s minecraft:stone 16` 并选中槽 1 后 `scaffold state=active`，`ack` 第二行 `active 71566075465688`；清空目标后日志：
  - `scaffold place x=6 y=71 z=25 slot=0 before=16 after=15 ok=true placed=1`
  - `/execute if block 6 71 25 minecraft:stone run say placed_stone` → `placed_stone`
  - `01-scaffold-placed.png` 显示快捷栏槽 0 石头×15、聊天 `Changed the block at 6, 71, 25`（目标方块在脚前下方、被 HUD 遮挡未入镜，由命令与聊天确认）。
- 槽位测试：关闭后选中空槽 2，再启用并清空目标 → `scaffold place x=6 y=71 z=25 slot=0 before=15 after=14 ok=true placed=1`（自动切槽 0，`02-scaffold-place2-slot0.png` 显示槽 0 石头×14）；`scaffold=false` 后 `enabled=false`、`state=disabled`，快捷栏恢复选中槽 2（`03-scaffold-disabled-slot-restored.png`）。
- 共 2 次 place 日志；FrameLog 3825 条正常；日志 3585 行；无 `world tick unavailable`/`world render unavailable`/产品异常栈；告警为离线认证/Realms/OpenAL（无音频）/缺失声音与降级告警。

## 未覆盖
- `scaffoldDelay` 节奏与随机延迟；四象限朝向目标；连续放置耗尽材料后的 `no_material` 转换；黑名单方块筛选；`paused:inactive`（窗口失焦）分支；目标方块入镜截图；1.15.2 原生存档新建。

## 证据
`evidence/fabric-scaffold-1.15.2-2026-12-26/`：`summary.md`、`01-scaffold-placed.png`、`02-scaffold-place2-slot0.png`、`03-scaffold-disabled-slot-restored.png`、`frames.jsonl`、`launch.log`。
