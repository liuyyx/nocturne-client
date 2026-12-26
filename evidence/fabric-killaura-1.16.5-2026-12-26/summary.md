# Fabric 1.16.5 KillAura 真机验证（2026-12-26）

## 配置
- 新 `probe.jar` 12-26 13:56 构建（99037B，含 `KillAuraOverlay`）。
- 缓存 + `/tmp/p14-1165/save`（`allowCommands=1`）+ 临时 state `/tmp/p14-ka1165/state`；手动 Singleplayer→存档→Play；先写 `state/runtime` 为 request session UUID（`32d327f1-0c2e-4e46-a870-b5ea568aa6d4`），再写请求：关闭 HUD 7 组件/names/worldEsp/worldTraj/worldOre，置 `killAuraEsp=true`、`killAuraRange=4`、`killAuraCps=12`、`killAuraPlayers/Mobs/Animals=true`、`killAura=true`。

## 结果（PASS）
- 启用日志：`killaura enabled=true`、`killaura state=active`；`state/ack` 第二行 `active 35834800469437`（后续 `active 35857529667104`）。
- `/summon minecraft:zombie ~ ~ ~2` 成功（`Summoned new Zombie`）；日志：
  - `killaura target id=532 category=MONSTER health=20.0 distance=1.6999 candidates=1 esp=CIRCLE`
  - `killaura attack id=532 before=20.0 after=20.0`
  - `killaura damage id=532 health=19.06` → 18.12 → 17.12 → 16.12 → … → 0.11999893（共 11 次 attack、20 次 damage；僵尸白天燃烧）
- 画面 `01-killaura-zombie.webp`：燃烧僵尸周围出现 KillAura ESP 框（粉色/白色，画面同时显示火焰）。
- 僵尸血量见底后 `killaura target cleared id=532`；置 `killAura=false` 后日志 `killaura enabled=false`、`killaura state=disabled`；`02-killaura-disabled.webp` 中 ESP 框消失、无目标。
- FrameLog 8342 行正常；无崩溃/异常栈，仅离线 `Failed to open OpenAL device` 与 Realms 401 告警。

## 未覆盖
- `killauraPlayers` 玩家目标路径；关闭 ESP（`killAuraEsp=false`）分支；其他类别（ANIMAL/VILLAGER）目标；僵尸是否由伤害或火焰致死的区分。

## 证据
`evidence/fabric-killaura-1.16.5-2026-12-26/`：`summary.md`、`01-killaura-zombie.webp`、`02-killaura-disabled.webp`、`frames.jsonl`、`launch.log`。
