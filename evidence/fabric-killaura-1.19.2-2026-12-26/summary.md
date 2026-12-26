# Fabric 1.19.2 KillAura 真机验证（2026-12-26）

## 配置
- 当前 `probe.jar`（100435B，含 1.19.2 `KillAuraOverlay`）。
- 1.19.2 缓存（assets 已补全）+ `/tmp/nocturne-1192-mapped` + `reference-1.21.1`（`allowCommands=1`，临时副本降级加载；手动 Singleplayer→Reference→Play→确认 `I know what I'm doing!`）+ 临时 state `/tmp/p14-wk1192/state`；session `782b979c-b083-4525-91f3-f715bd9e08ed`。
- 关闭 names/worldEsp/worldTraj/worldOre，置 `killAuraEsp=true`、`killAuraRange=4`、`killAuraCps=12`、`killAuraPlayers/Mobs/Animals=true`、`killAura=true`；`/fill 1 82 -11 7 86 -3 minecraft:air` 清空前方。

## 结果（PASS）
- 启用日志 `killaura enabled=true`、`killaura state=active`；`state/ack` 第二行 `active 67763553532532`（后续 `active 67772600086411`）。
- 前置动物目标（`animals=true`）：`killaura attack id=346 before=0.39999983 after=0.39999983`（鸡，低血量），`target cleared id=346`。
- `/summon minecraft:zombie ~ ~ ~2` 后日志：
  - `killaura damage id=935 health=6.0 → 4.0 → 2.0`（既有动物）
  - `killaura target id=1017 category=MONSTER health=20.0 distance=1.699999988079071 candidates=1 esp=CIRCLE`
  - `killaura attack id=1017 before=20.0 after=20.0`
  - `killaura damage id=1017 health=19.06 → 18.688799 → 16.088799`
  - 后续再召唤僵尸 `id=1208`：`attack before=19.06 after=19.06` 并 `target cleared id=1208`；全程 39 次 attack、40 次 damage。
- 截图 `02-killaura-zombie.png`（召唤后 0.35s 抓拍）：燃烧僵尸周围可见粉色 KillAura ESP 框；`01-killaura-zombie.png` 为 4s 后抓拍（僵尸已被击退出视野，仅记录日志）；`03-killaura-disabled.png` 无僵尸/无 ESP 框。
- 置 `killAura=false` 后日志 `killaura enabled=false`、`killaura state=disabled`。
- FrameLog 22863 行正常；无 `world tick unavailable`/`world render unavailable`/产品异常栈；bad 9 为可选资源缺失与降级世界数据包 `MapLike` 非致命告警。

## 未覆盖
- `killAuraPlayers` 玩家目标路径；`killAuraEsp=false` 分支；遮挡目标（`canSee=false`）；CPS/攻击间隔精确测量；多目标优先级切换；1.19.2 原生存档新建。

## 证据
`evidence/fabric-killaura-1.19.2-2026-12-26/`：`summary.md`、`01-killaura-zombie.png`、`02-killaura-zombie.png`、`03-killaura-disabled.png`、`killaura-log.txt`、`frames.jsonl`、`launch.log`。
