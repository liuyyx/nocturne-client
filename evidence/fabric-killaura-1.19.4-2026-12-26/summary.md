# Fabric 1.19.4 KillAura 真机验证（2026-12-26）

## 配置
- 当前 `probe.jar`（100549B，含 1.19.4 `KillAuraOverlay`）。
- 1.19.4 缓存（assets 已补全）+ `/tmp/nocturne-1194-mapped` + `reference-1.21.1`（`allowCommands=1`，临时副本降级加载）+ 临时 state `/tmp/p14-wk1194/state`；session `4cb4a14a-3737-4ed0-963a-e31491aac984`。
- 关闭 names/worldEsp/worldTraj/worldOre，置 `killAuraEsp=true`、`killAuraRange=4`、`killAuraCps=12`、`killAuraPlayers/Mobs/Animals=true`、`killAura=true`；`/fill -7 76 -3 0 80 4 minecraft:air` 清空前方。

## 结果（PASS）
- 启用日志 `killaura enabled=true`、`killaura state=active`；`state/ack` 第二行 `active 65396031323697`（后续 `active 65405073984767`）。
- 动物目标（`animals=true`）：`killaura target id=518 category=ANIMAL health=4.0 distance=3.9098 candidates=1 esp=CIRCLE`（鸡，因 3.9 > aimRange 3 仅锁定）。
- `/summon minecraft:zombie ~ ~ ~2` 后日志：
  - `killaura damage id=982 health=19.0` → 18.0
  - `killaura target id=982 category=MONSTER health=18.0 distance=1.3459891373846267 candidates=1 esp=CIRCLE`
  - `killaura attack id=982 before=18.0 after=18.0`
  - `killaura damage id=982 health=17.6288 → 16.657598`
  - 目标被击退至 3.979 后 `target cleared id=982` 并重新锁定；全程 75 次 attack、29 次 damage。
- 截图 `01-killaura-zombie.png`：燃烧僵尸周围可见粉色 KillAura ESP 框（洋红细框）。
- 置 `killAura=false` 后日志 `killaura enabled=false`、`killaura state=disabled`；`02-killaura-disabled.png` 无僵尸/无 ESP 框（仅剩鸡）。
- FrameLog 25932 行正常；无 `world tick unavailable`/`world render unavailable`/产品异常栈；bad 9 为可选资源缺失/降级世界数据包 `MapLike` 告警（服务端非致命）。

## 未覆盖
- `killAuraPlayers` 玩家目标路径；`killAuraEsp=false` 分支；遮挡目标（`canSee=false`）；CPS/攻击间隔精确测量；多目标优先级切换；1.19.4 原生存档新建。

## 证据
`evidence/fabric-killaura-1.19.4-2026-12-26/`：`summary.md`、`01-killaura-zombie.png`、`02-killaura-disabled.png`、`killaura-log.txt`、`frames.jsonl`、`launch.log`。
