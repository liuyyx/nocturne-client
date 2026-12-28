# Forge 1.8.9 Scaffold 黑名单规范修复最小复测（2026-12-28）

## 结论：FAIL（新 jar 仍未跳过 glass_pane；fix 对真实 1.8.9 名称未生效）
- 新 jar：`/tmp/nocturne-r3-scaffold2/forge-game/mods/nocturne-probe.jar`，**339864 B**，2026-12-28 22:59:57，sha256 `e5d5d3231af5c8e4de7494d39d7d7d0f82ffb05efa83904c2f9ad368d7df0002`（与要求一致；含 `ScaffoldBindings`/`ScaffoldPresenter`，`ScaffoldBindings:info:495` 新行号）；未经 FRAMES/FIXTURE；临时 state/game `/tmp/r3scaffold2/forge`（存档副本 `新的世界`）。
- **场景**：`/gamemode 0`、`/difficulty 0`、平台 `(0,100,0/1/2)`、`(1,100,0/1/2)` stone，玩家 `(0.5,101,0.5)` yaw90；清空背包后 `glass_pane 5`（slot0）+ `stone 5`（slot1），选中 slot3（index 2）；`scaffoldDelay=6`、`killAura/stealer/invManager=false`；入世后杀 GUI，串行 state/request（ack `scaffold 34 true | active`）。
- **跳过 glass_pane 失败**：启用 scaffold 后日志：
  - `scaffold enabled=true`
  - `scaffold state=active`
  - `scaffold place x=-1 y=100 z=0 slot=0 before=5 after=4 ok=true placed=1`（选了 **slot=0 玻璃板**）
  - `/testforblock -1 100 0 stone` → `The block at -1,100,0 is Glass Pane (expected: Stone).`（`01-skip-glass.png`）
- **仅黑名单物品未进入 no_material**：关闭 scaffold 后清空，只给 `glass_pane 5`（slot0），切 yaw180（目标 `0,100,-1` 为空），重新启用：
  - `scaffold enabled=true`、`state=active`、`scaffold place x=0 y=100 z=-1 slot=0 before=5 after=4 ok=true placed=1`
  - `/testforblock 0 100 -1 air` → `The block at 0,100,-1 is Glass Pane (expected: tile.air.name).`（`02-only-blacklist.png`）；未出现 `state=no_material`。
- **关闭/槽位/异常**：`scaffold=false` → `enabled=false`、`state=disabled`，`03-disabled.png` 热键栏高亮恢复 slot3；日志全部来自 `ScaffoldBindings:info`，无旧路径 `ScaffoldOverlay:place`/双写；`FATAL` 0、`Exception` 0、`world render unavailable` 0、无 `frames.jsonl`。

## 根因线索（供修复）
- 聊天 `/testforblock` 输出 `expected: tile.air.name` 表明 Forge 1.8.9 的 block 名称形如 `tile.<name>.name`。`normalizeBlockName`（当前源码）把 `.` 当分隔符插入下划线，因此 `tile.glass_pane.name` 会规范化为 `glass_pane_name`（非 `glass_pane`），默认黑名单 `glass_pane` 不匹配；需先剥离尾部 `.name`（或调整 `.` 处理/别名映射）。本轮未改源码。

## 证据
`evidence/r3-scaffold-2026-12-28/forge-fix/`：
`summary.md`、`forge-client.log`、`game.log`、`gui.log`、`ack`、`request`、`runtime`、`latency.jsonl`、`overlay-key`、`launch.json`、`01-skip-glass.png`、`02-only-blacklist.png`、`03-disabled.png`。

## 未覆盖
- 未测其他黑名单项（iron_bars/chest 等）；未测修复后版本（待重新构建含 `.name` 剥离的 jar 后复测）。
- 未重复 yaw90/yaw180 stone 放置（上轮 `forge/` 已覆）；本轮仅聚焦黑名单跳过/only-blacklist/no_material。
