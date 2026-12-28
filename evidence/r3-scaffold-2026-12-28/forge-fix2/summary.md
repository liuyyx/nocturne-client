# Forge 1.8.9 Scaffold 黑名单 `.name` 剥离修复最小复测（2026-12-28）

## 结论：FAIL（仍选中并放置 glass_pane；未出现 no_material）
- 新 jar：`/tmp/nocturne-r3-scaffold3/forge-game/mods/nocturne-probe.jar`，**339920 B**，2026-12-28 23:06:18，sha256 `2932faf95e8b88b4646743586577bd45ac195f938f11a189917a96330dd8e431`（与实际运行临时 game 中 jar sha 一致；`javap` 确认含 `normalizeBlockName` 的 `.name` 循环剥离字节码）；无 FRAMES/FIXTURE；临时 state/game `/tmp/r3scaffold3/forge`（存档副本 `新的世界`）。
- 场景：平台 `(0,100,0/1/2)`、`(1,100,0/1/2)` stone；玩家 `(0.5,101,0.5)` yaw90；清空背包后 `glass_pane 5`（slot0）+ `stone 5`（slot1），选中 slot3（index 2）；`scaffoldDelay=6`、`killAura/stealer/invManager=false`；入世后杀 GUI，state/request 串行（ack `scaffold 34 true | active`）。
- **跳过 glass_pane 仍失败**：
  - `scaffold enabled=true`
  - `scaffold state=active`
  - `scaffold place x=-1 y=100 z=0 slot=0 before=5 after=4 ok=true placed=1`（仍选 **slot=0 玻璃板**）
  - `/testforblock -1 100 0 stone` → `The block at -1,100,0 is Glass Pane (expected: Stone).`（`01-skip-glass.png`）
- **仅黑名单物品未进入 no_material**：关闭 scaffold，清空后只给 `glass_pane 5`（slot0），切 yaw180（目标 `0,100,-1` 空），重新启用：
  - `scaffold enabled=true`、`state=active`、`scaffold place x=0 y=100 z=-1 slot=0 before=5 after=4 ok=true placed=1`
  - `/testforblock 0 100 -1 air` → `The block at 0,100,-1 is Glass Pane (expected: tile.air.name).`（`02-no-material.png`）；无 `state=no_material`。
- **关闭/异常**：`scaffold=false`（ack `scaffold 37 false`）→ `enabled=false`、`state=disabled`（`03-disabled.png`）；日志全部 `ScaffoldBindings:info`，无旧路径 `ScaffoldOverlay:place`/双写；`FATAL` 0、`Exception` 0、`world render unavailable` 0、无 `frames.jsonl`。

## 根因线索（供继续修复）
- jar 字节码确实包含 `.name` 剥离，但真实运行仍把 glass_pane 当作合法材料；说明 Forge 1.8.9 实际 `func_149739_a` 返回串与 `normalizeBlockName` 预期不符，或 `ScaffoldBindings.slot()` 取到的 block/name 不是预期（例如实际为其它别名/带后缀形式，或 `ScaffoldPresenter` 判断与绑定字段不一致）。建议在 Forge 环境记录实际 `unlocalizedName.invoke(block)` 原串与 `normalizeBlockName` 结果（可加临时日志或单元测试带真实字符串）后再修。

## 证据
`evidence/r3-scaffold-2026-12-28/forge-fix2/`：
`summary.md`、`forge-client.log`、`game.log`、`gui.log`、`ack`、`request`、`runtime`、`latency.jsonl`、`overlay-key`、`launch.json`、`01-skip-glass.png`、`02-no-material.png`、`03-disabled.png`。

## 未覆盖
- 未修改源码/未加调试日志（本轮只验证）；未测其他黑名单项；未重复 stone yaw90/yaw180 正常放置（上轮 `forge/` 已覆）。
