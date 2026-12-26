# Fabric 1.20.6 KillAura 真机验证（2026-12-26）

## 配置
- 当前 `probe.jar`（100324B，含 1.20.6 `KillAuraOverlay`）。
- 1.20.6 缓存 + `reference-1.21.1`（`allowCommands=1`，临时副本降级加载，UI 确认）+ quickplay + 临时 state `/tmp/p14-wk1206/state`；session `f2e13eb6-674e-43a8-9df7-a00f8e6c694b`。
- 关闭 names/worldEsp/worldTraj/worldOre，置 `killAuraEsp=true`、`killAuraRange=4`、`killAuraCps=12`、`killAuraPlayers/Mobs/Animals=true`、`killAura=true`；`/fill 6 76 -5 13 80 1 minecraft:air` 清空前方。

## 结果（PASS）
- 启用日志 `killaura enabled=true`、`killaura state=active`；`state/ack` 第二行 `active 61839172473968`（后续 `active 61848215915336`）。
- 动物目标（`animals=true`）：`killaura target id=371 category=ANIMAL health=4.0 distance=3.9098 candidates=1 esp=CIRCLE`（鸡，因 3.9 > aimRange 3 仅锁定）。
- `/summon minecraft:zombie ~ ~ ~2` 后日志：
  - `killaura damage id=807 health=19.0` → 18.0
  - `killaura target id=807 category=MONSTER health=18.0 distance=1.7470900309957296 candidates=1 esp=CIRCLE`
  - `killaura attack id=807 before=18.0 after=18.0`
  - `killaura damage id=807 health=17.6288 → 17.451422 → 16.491774 → 15.491774`
  - 全程 84 次 attack、31 次 damage（含多次锁定/追击）；目标最终 `target cleared id=807`。
- 截图 `01-killaura-zombie.png`：燃烧僵尸周围可见粉色 KillAura ESP 框（洋红细框）。
- 置 `killAura=false` 后日志 `killaura enabled=false`、`killaura state=disabled`；`02-killaura-disabled.png` 无僵尸/无 ESP 框（仅剩鸡）。
- FrameLog 17933 行正常；无 `world tick unavailable`/`world render unavailable`/崩溃/异常栈；13 条告警为可选资源与 Narrator `libflite` 缺失。

## 未覆盖
- `killAuraPlayers` 玩家目标路径；`killAuraEsp=false` 分支；遮挡目标（`canSee=false`）；CPS/攻击间隔精确测量；多目标优先级切换；近距离（<1 块）ESP 裁剪。

## 证据
`evidence/fabric-killaura-1.20.6-2026-12-26/`：`summary.md`、`01-killaura-zombie.png`、`02-killaura-disabled.png`、`killaura-log.txt`、`frames.jsonl`、`launch.log`。
