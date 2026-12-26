# Fabric 1.18.1 KillAura 真机验证（2026-12-26）

## 配置
- 当前 `probe.jar`（100424B，含 1.18.1 `KillAuraOverlay`）。
- 1.18.1 缓存 + `/tmp/nocturne-1181-mapped` + `reference-1.21.1` 降级副本（手动 Singleplayer→Reference→Play，旧版本 + Experimental Settings 双确认）+ 临时 state `/tmp/p14-wk1181/state`（session `8e0090d3-666e-4d9b-9357-75bc6289eded`）。
- 在 `y=99` 石平台上（玩家 `(-115.5,100,-153.5)`，survival + resistance）关闭世界层，置 `killAuraEsp=true`、`killAuraRange=4`、`killAuraCps=12`、三类目标 true、`killAura=true`；`/summon minecraft:zombie -115.5 100 -151.5`。

## 结果（PASS）
- `state/ack` 第二行 `active 70138172964288`；日志：
  - `killaura enabled=true`、`killaura state=active`（打开聊天/界面时 `paused:screen` 后恢复 `active`）
  - `killaura target id=1290 category=MONSTER health=20.0 distance=1.699999988079071 candidates=1 esp=CIRCLE`
  - `killaura attack id=1290 before=20.0 after=20.0`
  - `killaura damage id=1290 health=19.06` → `18.119999` → `17.179998` → `16.179998` → `15.808799`
  - 多次 `killaura attack ...`；`killaura target cleared id=1290`
- `01-killaura.png`：燃烧僵尸周围可见粉色 ESP 框与 `Entity` 名牌；`02-killaura-disabled.png`：`killAura=false` 后 `enabled=false`、`state=disabled`，ESP 框消失（仅剩僵尸本体与火焰）。
- FrameLog 21133 条正常；无 tick/render unavailable/产品异常栈。

## 未覆盖
- 玩家目标与动物目标（本次仅 MONSTER）；`killAuraEsp=false`；遮挡目标；CPS 精确测量；多目标切换；1.18.1 原生存档新建（使用 1.21.1 降级存档）。

## 证据
`evidence/fabric-killaura-1.18.1-2026-12-26/`：`summary.md`、`01-killaura.png`、`02-killaura-disabled.png`、`killaura-log.txt`、`frames.jsonl`、`launch.log`。
