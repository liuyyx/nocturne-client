# Fabric 1.21.11 Scaffold 真机验证（2026-12-26）

## 结果：首轮 FAIL（已定位根因）→ 修复后复测 PASS
- 新 `probe.jar` 12-26 14:05/14:07 构建（109088B，含 `ScaffoldOverlay`）。
- 缓存 + reference 存档 + `PROBE_QUICKPLAY=1` + 临时 state `/tmp/p14-sc12111/state`；先写 `state/runtime` 为 request session UUID（`dba7d587-3e34-44b9-b9b6-ecbcab7f5c72`），再写请求关闭 HUD/names/worldEsp/worldTraj/worldOre/killAura，置 `scaffoldDelay=1`、`scaffold=true`。
- 状态机正常：
  - 无材料：`scaffold enabled=true`、`scaffold state=no_material`，`ack` 第二行 `no-material ...`。
  - `/give @s minecraft:stone 16` 后：`scaffold state=active`，`ack` 第二行 `active 36148124092579`；截图 `01-scaffold-active-stone.webp` 显示快捷栏 Stone×16 已选中。
  - 打开聊天时 `paused:screen`，关闭后恢复 `active`。
  - `scaffold=false` 后：`scaffold enabled=false`、`scaffold state=disabled`（`03-scaffold-disabled.webp`）。
- **放置失败**：玩家坐标 `[0.5,4.0,0.5]`、Rotation `[0.0f,0.0f]`；支持方块 `(0,3,0)` 为 stone，目标 `(0,3,1)` 为 air（`/setblock ~ ~-1 ~1 minecraft:air` 成功，`Changed the block at 0,3,1`；随后将四个相邻 `y=3` 方块全部清为 air）；等待 >5s 仍无 `[Nocturne] scaffold place ...` 日志（places=0），快捷栏仍 Stone×16，无方块放置，无槽位切换/恢复可验证。
- **根因**：`probe/fabric/1.21.11/ScaffoldOverlay.java:145` 使用 `player.method_23319()` 作为 Z 坐标；按 loom `mappings.tiny`（`method_23317=getX`、`method_23318=getY`、`method_23319=getRandomY`、`method_23321=getZ`），`method_23319` 是 `getRandomY()` 而非 `getZ()`。故 `pz` 为随机 Y 值（约 4~5），`supportPos=(0,3,pz)` 为空气 → `supportSolid=false`，`candidate=null` → `Scaffold.step` 恒返回 `NONE`，永不放置。修复方向：改用 `player.method_23321()`（`getZ`）。
- FrameLog 27999 行正常；无崩溃/异常栈，仅离线缺失可选资源 `NoSuchFileException` 告警（18 行）。

## 未覆盖 / 失败项
- `scaffold place` 日志、实际方块放置、材料减少、`slot` 切换与关闭后槽位恢复：因上述坐标 bug 均未达成（FAIL）。
- `scaffoldDelay` 节奏、随机延迟、目标方向四象限旋转、`no_material` 耗尽后行为。

## 复测（PASS，2026-12-26 14:19 jar）
- `probe/fabric/1.21.11/ScaffoldOverlay.java:147` 已改 `pz = floor(player.method_23321())`（getZ）；新 `probe.jar` 14:19（109091B）。
- 新临时 state `/tmp/p14-sc12111b/state`，写 `state/runtime` 同 session UUID（`ea6e1b0e-87d4-4667-8466-a76feb661b8d`），请求关闭 HUD/names/worldEsp/worldTraj/worldOre/killAura，置 `scaffoldDelay=1`、`scaffold=true`；无材料时 `no_material` + ack `no-material ...`。
- `/give @s minecraft:stone 16` 并选中槽 0 后 `state=active`，`ack` 第二行 `active 36972265676062`；清空目标 `(0,3,1)` 后日志：
  - `scaffold place x=0 y=3 z=1 slot=0 before=16 after=16 ok=true placed=1`（reference 存档为创造模式 `playerGameType=1`，不扣材料，`SelectedItem count=16`；`/execute if block 0 3 1 minecraft:stone` 输出 `placed_stone`；截图 `04-scaffold-placed.webp`）。
  - 切到空槽 2 后重新启用并清空目标：`scaffold place x=0 y=3 z=1 slot=0 before=16 after=16 ok=true placed=1`（自动切到槽 0，截图 `05-scaffold-place2-slot0.webp`）；`scaffold=false` 后 `enabled=false`、`state=disabled`，快捷栏恢复选中槽 2（`06-scaffold-disabled-slot-restored.webp`）。
  - 切生存模式 `/gamemode survival @s` 后再次放置：`scaffold place x=0 y=3 z=1 slot=0 before=16 after=15 ok=true placed=1`（材料 16→15，`07-scaffold-survival-placed.webp`），随后 `scaffold=false` → `state=disabled`。
- FrameLog 10199 行；无崩溃/异常栈，仅离线缺失可选资源告警（18 行）。

## 证据
`evidence/fabric-scaffold-1.21.11-2026-12-26/`：`summary.md`、`01-scaffold-active-stone.webp`、`03-scaffold-disabled.webp`、`04-scaffold-placed.webp`、`05-scaffold-place2-slot0.webp`、`06-scaffold-disabled-slot-restored.webp`、`07-scaffold-survival-placed.webp`、`query-log.txt`、`retest-log.txt`、`frames.jsonl`、`frames-retest.jsonl`、`launch.log`、`launch-retest.log`。
