# Fabric 26.3 Scaffold 真机验证（2026-12-26）

## 配置
- 新 `probe.jar` 12-26 14:26 构建（110019B，含 26.3 `ScaffoldOverlay`，使用命名映射 `getX/getY/getZ/isAir`）。
- 缓存 + `/tmp/p14-263/save` + `PROBE_QUICKPLAY=1` + 临时 state `/tmp/p14-sc263/state`；写 `state/runtime` 为 request session UUID（`73eeb71b-bf96-4c1f-b28c-97710d32f479`），再写请求关闭 HUD/names/worldEsp/worldTraj/worldOre/killAura，置 `scaffoldDelay=1`、`scaffold=true`。

## 结果（PASS）
- 无材料：`scaffold enabled=true`、`scaffold state=no_material`，`ack` 第二行 `no-material 37414884585521`。
- 玩家 `Pos [0.5d,4.0d,0.5d]`；`/give @s minecraft:stone 16` 后 `scaffold state=active`，`ack` 第二行 `active 37438827409821`。
- 清空目标 `(0,3,1)`（`/setblock ~ ~-1 ~1 minecraft:air`）后日志：
  - `scaffold place x=0 y=3 z=1 slot=0 before=16 after=16 ok=true placed=1`（reference 存档为创造模式 `playerGameType=1`，不扣材料；`/execute if block 0 3 1 minecraft:stone` 输出 `placed_stone`；截图 `01-scaffold-placed.webp`）。
  - 切空槽 2 后重新启用并清空目标：`scaffold place x=0 y=3 z=1 slot=0 before=16 after=16 ok=true placed=1`（自动切槽 0，截图 `02-scaffold-place2-slot0.webp`）；`scaffold=false` 后 `enabled=false`、`state=disabled`，快捷栏恢复选中槽 2（`03-scaffold-disabled-slot-restored.webp`）。
  - `/gamemode survival @s` 后再次放置：`scaffold place x=0 y=3 z=1 slot=0 before=16 after=15 ok=true placed=1`（材料 16→15，截图 `04-scaffold-survival-placed.webp`）；`scaffold=false` 后 `enabled=false`、`state=disabled`。
- 共 3 次 place 日志；FrameLog 9361 行正常；无崩溃/异常栈，仅离线缺失可选资源 `NoSuchFileException` 告警（22 行）。

## 未覆盖
- `scaffoldDelay` 节奏与随机延迟（`placeDelayRandom`）；四象限朝向目标；连续放置耗尽材料后的 `no_material` 转换；黑名单方块筛选；`paused:inactive`（窗口失焦）分支。

## 证据
`evidence/fabric-scaffold-26.3-2026-12-26/`：`summary.md`、`01-scaffold-placed.webp`、`02-scaffold-place2-slot0.webp`、`03-scaffold-disabled-slot-restored.webp`、`04-scaffold-survival-placed.webp`、`scaffold-log.txt`、`frames.jsonl`、`launch.log`。
