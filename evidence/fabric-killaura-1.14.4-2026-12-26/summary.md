# Fabric 1.14.4 KillAura 真机验证（2026-12-27）

## 配置
- 当前 `probe.jar`（99897B，含 1.14.4 `Host`/`HudOverlay`/`WorldOverlay`/`KillAuraOverlay`）。
- 1.14.4 缓存（Java 8、assets 1.14）+ `/tmp/nocturne-1144-mapped` + `reference-1.21.1` 降级副本（`allowCommands=1`，手动 Singleplayer→Reference→Play→`Load Anyway`，窗口 x≈0.31,y≈0.60）+ 临时 state `/tmp/p14-ka1144/state`；写 `state/runtime` 为 session UUID（`358abb12-e993-4197-833d-3d02bec6214d`），请求关闭 HUD/names/worldEsp/worldTraj/worldOre/scaffold/stealer/invManager，置 `killAuraEsp=true`、`killAuraRange=4`、`killAuraCps=12`、三类目标 true、`killAura=true`。
- 玩家 `(20.5, 71.0, 26.5)`，`/fill ~-3 ~ ~-2 ~3 ~4 ~5 minecraft:air` 清空 93 格并 `/summon minecraft:zombie ~ ~ ~2`。

## 结果（PASS）
- `state/ack` 第二行 `active 72868949745785`（启用时）/ `active 72889866596450`（测试中）；日志：
  - `killaura state=active`（打开聊天/界面时 `paused:screen` 后恢复 `active`）
  - 启用后即攻击世界已有实体：`damage id=281 health=5.0→2.0`
  - 僵尸：`target id=455 category=MONSTER health=20.0 distance=1.699999988079071 candidates=1 esp=CIRCLE`
  - `attack id=455 before=20.0 after=20.0`
  - `damage id=455 health=19.06 → 18.688799 → 18.088799 → 17.088799 → 16.088799 → 15.837079 → 15.718991 → 15.167342 → 14.759342`
  - 多次 `attack`；`target cleared id=455`
- `01-killaura.png`：燃烧僵尸周围可见粉色 ESP 框；`02-killaura-disabled.png`：`killAura=false` 后 `enabled=false`、`state=disabled`，粉色框消失（仅剩僵尸本体与火焰）。
- FrameLog 2106 条正常；日志 3187 行；无 `world tick unavailable`/`world render unavailable`/产品异常栈/mixin 错误；告警为离线认证/Realms/OpenAL（无音频）/缺失声音与 1.21.1 降级区块告警。

## 未覆盖
- 玩家目标与动物目标（本次为 MONSTER 及世界已有实体）；`killAuraEsp=false`；遮挡目标；CPS 精确测量；多目标切换；1.14.4 原生存档新建（使用 1.21.1 降级存档）。

## 证据
`evidence/fabric-killaura-1.14.4-2026-12-26/`：`summary.md`、`01-killaura.png`、`02-killaura-disabled.png`、`killaura-log.txt`、`frames.jsonl`、`launch.log`。
