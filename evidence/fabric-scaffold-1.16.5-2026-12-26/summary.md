# Fabric 1.16.5 Scaffold 真机验证（2026-12-26）

## 配置
- 新 `probe.jar` 12-26 14:28 构建（108354B，含 1.16.5 `ScaffoldOverlay`，`pz` 用 `method_23321()`=getZ）。
- 缓存 + `/tmp/p14-1165/save`（`allowCommands=1`）+ 临时 state `/tmp/p14-sc1165/state`；手动 Singleplayer→存档→Play；写 `state/runtime` 为 request session UUID（`9c3a63a9-ebe3-4b3c-b12e-2930151d66ef`），再写请求关闭 HUD/names/worldEsp/worldTraj/worldOre/killAura，置 `scaffoldDelay=1`、`scaffold=true`。

## 结果（PASS）
- 无材料：`scaffold enabled=true`、`scaffold state=no_material`，`ack` 第二行 `no-material 37625413719420`。
- 玩家 `Pos [-51.5d,81.0d,-169.5d]`、Rotation `[0.0f,0.0f]`；`/give @s minecraft:stone 16` 后 `scaffold state=active`，`ack` 第二行 `active 37658244473769`。
- 目标 `(-52,80,-169)` 清空后日志：
  - `scaffold place x=-52 y=80 z=-169 slot=0 before=16 after=15 ok=true placed=1`（生存模式，材料 16→15；截图 `01-scaffold-placed.webp`）。
  - 再次清空目标：`scaffold place x=-52 y=80 z=-169 slot=0 before=15 after=14 ok=true placed=2`；`/execute if block -52 80 -169 minecraft:stone` 输出 `placed_stone`。
  - 选中空槽 2 后重新启用并清空目标：`scaffold place x=-52 y=80 z=-169 slot=0 before=14 after=13 ok=true placed=1`（自动切槽 0，截图 `02-scaffold-place2-slot0.webp`）；`scaffold=false` 后 `enabled=false`、`state=disabled`，快捷栏恢复选中槽 2（`03-scaffold-disabled-slot-restored.webp`）。
- 共 3 次 place 日志；FrameLog 6849 行正常；无崩溃/异常栈。日志另有离线 OpenAL/Realms 告警，以及一条测试侧非原子写 request 导致 `Settings` 读取半行触发的 `Unsupported version or invalid setting`（随后请求均正常应用，非产品崩溃）。

## 未覆盖
- `scaffoldDelay` 节奏与随机延迟（`placeDelayRandom`）；四象限朝向目标；连续放置耗尽材料后的 `no_material` 转换；黑名单方块筛选；`paused:inactive`（窗口失焦）分支。

## 证据
`evidence/fabric-scaffold-1.16.5-2026-12-26/`：`summary.md`、`01-scaffold-placed.webp`、`02-scaffold-place2-slot0.webp`、`03-scaffold-disabled-slot-restored.webp`、`scaffold-log.txt`、`frames.jsonl`、`launch.log`。
