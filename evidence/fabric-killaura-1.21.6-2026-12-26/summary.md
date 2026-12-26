# Fabric 1.21.6 KillAura 真机验证（2026-12-26）

## 配置
- 当前 `probe.jar`（100307B，含 1.21.6 `KillAuraOverlay`）。
- 1.21.6 缓存 + `reference-1.21.1`（`allowCommands=1`，临时副本自动升级）+ quickplay + 临时 state `/tmp/p14-wk1216/state`；session `94f8a7bb-176d-475f-b7ad-06c5ac911f4d`。
- 关闭 names/worldEsp/worldTraj/worldOre，置 `killAuraEsp=true`、`killAuraRange=4`、`killAuraCps=12`、`killAuraPlayers/Mobs/Animals=true`、`killAura=true`；`/fill 6 83 -7 13 87 -1 minecraft:air` 清空前方。

## 结果（PASS）
- 启用日志 `killaura enabled=true`、`killaura state=active`；`state/ack` 第二行 `active 58929791991891`（请求 `killAura 30 true`）。
- 动物目标（`animals=true`）：`killaura target id=637 category=ANIMAL health=4.0 distance=3.9098 candidates=1 esp=CIRCLE`（鸡，因 3.9 > aimRange 3 仅锁定未攻击）。
- `/summon minecraft:zombie ~ ~ ~2` 后：
  - 第一次：`target id=4474 category=MONSTER health=19.0 distance=1.033` → `attack before=19.0 after=19.0` → `damage health=18.06 → 17.69 → 17.09 → 16.72 → … → 12.72`。
  - 第二次（`~ ~ ~3`）：`target id=5751 category=MONSTER health=20.0 distance=2.6999 candidates=1 esp=CIRCLE`、`attack id=5751 before=20.0 after=20.0`、`damage health=19.06 → 16.06`、`target cleared id=5751`。
  - 全程日志共 16 次 attack、58 次 damage（含对动物/多次召唤目标）。
- 截图 `02-killaura-zombie.png`：燃烧僵尸周围可见 ESP 细框（混合粉色，裁剪确认）；`01-killaura-zombie.png` 为较早一次召唤（目标距离 0.31 过近，ESP 框被裁剪未显示，仅作记录）。
- 置 `killAura=false` 后日志 `killaura enabled=false`、`killaura state=disabled`；`03-killaura-disabled.png` 无僵尸/无框。
- FrameLog 64763 行正常；无 `world tick unavailable`/`world render unavailable`/崩溃/异常栈；13 条告警为可选资源与 Narrator `libflite` 缺失。

## 未覆盖
- `killAuraPlayers` 玩家目标路径；`killAuraEsp=false` 分支；遮挡目标（`canSee=false`）；CPS 精确测量；多目标优先级切换；近距离（<1 块）ESP 裁剪表现。

## 证据
`evidence/fabric-killaura-1.21.6-2026-12-26/`：`summary.md`、`01-killaura-zombie.png`、`02-killaura-zombie.png`、`03-killaura-disabled.png`、`killaura-log.txt`、`killaura-final-log.txt`、`frames.jsonl`、`launch.log`。
