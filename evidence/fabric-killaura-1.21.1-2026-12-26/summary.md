# Fabric 1.21.1 KillAura 真机验证（2026-12-26）

## 配置
- 新 `probe.jar` 12-26 18:40 构建（117460B，含 1.21.1 `KillAuraOverlay`）。
- 缓存 + `reference-1.21.1`（`allowCommands=1`）+ `PROBE_QUICKPLAY=1` + 临时 state `/tmp/p14-ka1211/state`；写 `state/runtime` 为 request session UUID（`8b842944-90fb-4c21-b02d-2f4b3cc58d3a`），再写请求关闭 HUD/names/worldEsp/worldTraj/worldOre/scaffold/stealer/invManager，置 `killAuraEsp=true`、`killAuraRange=4`、`killAuraCps=12`、`killAuraPlayers/Mobs/Animals=true`、`killAura=true`。
- 为消除出生点树木遮挡，先 `/fill ~-3 ~ ~-1 ~3 ~3 ~5 minecraft:air`（`Successfully filled 21 block(s)`）。

## 结果（PASS）
- 启用：日志 `killaura enabled=true`、`killaura state=active`；`state/ack` 第二行 `active 52598874833101`（后续 `active 52618746207761`）。
- 召唤前 `animals=true` 先攻击既有实体：`killaura damage id=270 health=5.0` → 3.0 → 1.0。
- `/summon minecraft:zombie ~ ~ ~2` 成功（`Summoned new Zombie`）；日志：
  - `killaura target id=395 category=MONSTER health=20.0 distance=1.699999988079071 candidates=1 esp=CIRCLE`
  - `killaura attack id=395 before=20.0 after=20.0`
  - `killaura damage id=395 health=19.06` → 18.06 → 17.119999 → 16.179998 → … → 0.31279993（共 71 次 attack、29 次 damage）
- 画面 `01-killaura-zombie.png`：燃烧僵尸周围出现粉色 KillAura ESP 框（经像素边缘分析确认：竖边 x≈136/159、横边 y≈18/121，alpha 0x4c 混合粉色）。
- 僵尸血量见底死亡后日志 `killaura target cleared id=395`；置 `killAura=false` 后日志 `killaura enabled=false`、`killaura state=disabled`；`02-killaura-disabled.png` 无僵尸/无 ESP 框。
- FrameLog 17019 行正常；无 `world tick unavailable`/`world render unavailable`/崩溃/异常栈；13 条告警为可选资源与 Narrator `libflite` 缺失。

## 未覆盖
- `killAuraPlayers` 玩家目标路径；`killAuraEsp=false` 分支；遮挡目标（`canSee=false`）；CPS/攻击间隔精确测量；多目标切换；非燃烧生物 ESP 对比度。

## 证据
`evidence/fabric-killaura-1.21.1-2026-12-26/`：`summary.md`、`01-killaura-zombie.png`、`02-killaura-disabled.png`、`killaura-log.txt`、`frames.jsonl`、`launch.log`。
