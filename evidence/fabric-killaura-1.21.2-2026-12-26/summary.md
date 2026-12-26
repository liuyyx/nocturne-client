# Fabric 1.21.2 KillAura 真机验证（2026-12-26）

## 配置
- 新 `probe.jar` 12-26 19:08 构建（100292B，含 1.21.2 `KillAuraOverlay`）。
- 1.21.2 缓存 + `1.21.1/reference-1.21.1`（`allowCommands=1`，临时副本自动升级）+ `PROBE_QUICKPLAY=1` + 临时 state `/tmp/p14-ka1212/state`；写 `state/runtime` 为 request session UUID（`ad1f9957-dc59-4e63-9c43-430f12133bf5`），再写请求关闭 HUD/names/worldEsp/worldTraj/worldOre/scaffold/stealer/invManager，置 `killAuraEsp=true`、`killAuraRange=4`、`killAuraCps=12`、`killAuraPlayers/Mobs/Animals=true`、`killAura=true`。
- 进入世界玩家 `(9.5, 76.0, -3.5)`；`/fill ~-3 ~ ~-2 ~3 ~3 ~5 minecraft:air` 清出前方区域（`Successfully filled 24 block(s)`）。

## 结果（PASS）
- 启用日志：`killaura enabled=true`、`killaura state=active`；`state/ack` 第二行 `active 54380628471986`。
- `/summon minecraft:zombie ~ ~ ~2` 成功（`Summoned new Zombie`）；日志：
  - `killaura target id=369 category=MONSTER health=20.0 distance=1.699999988079071 candidates=1 esp=CIRCLE`
  - `killaura attack id=369 before=20.0 after=20.0`
  - `killaura damage id=369 health=19.06` → 18.688799 → 18.511421 → 17.511421 → 16.511421 → 15.571422 → … → 0.15155745（共 85 次 attack、32 次 damage；中途被击退到 3.91 后重新锁定）
- 画面 `01-killaura-zombie.png`：燃烧僵尸周围出现粉色 KillAura ESP 框（裁剪/像素边缘分析确认竖边 x≈144/162，alpha 0x4c 混合粉色）。
- 僵尸血量见底后 `killaura target cleared id=369`；置 `killAura=false` 后日志 `killaura enabled=false`、`killaura state=disabled`；`02-killaura-disabled.png` 无僵尸/无 ESP 框。
- FrameLog 8513 行正常；无 `world tick unavailable`/`world render unavailable`/崩溃/异常栈；13 条告警为可选资源与 Narrator `libflite` 缺失。

## 未覆盖
- `killAuraPlayers` 玩家目标路径；`killAuraEsp=false` 分支；遮挡目标（`canSee=false`）；CPS/攻击间隔精确测量；多目标切换。

## 证据
`evidence/fabric-killaura-1.21.2-2026-12-26/`：`summary.md`、`01-killaura-zombie.png`、`02-killaura-disabled.png`、`killaura-log.txt`、`frames.jsonl`、`launch.log`。
