# Fabric 26.3 KillAura 真机验证（2026-12-26）

## 配置
- 新 `probe.jar` 12-26 13:52 构建（100479B，含 `KillAuraOverlay`）。
- 缓存 + `/tmp/p14-263/save` + `PROBE_QUICKPLAY=1` + 临时 state `/tmp/p14-ka263/state`；先写 `state/runtime` 为 request session UUID（`e5e146dc-61ad-4ced-8951-0f7c1d6465ea`），再写入请求：关闭 HUD 7 组件/names/worldEsp/worldTraj/worldOre，置 `killAuraEsp=true`、`killAuraRange=4`、`killAuraCps=12`、`killAuraPlayers/Mobs/Animals=true`、`killAura=true`。

## 结果（PASS）
- 启用日志：`killaura enabled=true`、`killaura state=active`；`state/ack` 第二行 `active 35384178154183`（后续心跳 `active 35395746792154`）。
- `/summon minecraft:zombie ~ ~ ~2` 成功（`Summoned new Zombie`）；日志：
  - `killaura target id=621 category=MONSTER health=20.0 distance=1.6999 candidates=1 esp=CIRCLE`
  - `killaura attack id=621 before=20.0 after=20.0`
  - `killaura damage id=621 health=19.06` → 后续降至 14.93（共 21 次 attack、8 次 damage）
- 画面 `01-killaura-zombie.webp`：僵尸处出现粉色 KillAura ESP 框（同时可见 fixture 青色框）。
- 关闭：`killAura=false` 后日志 `killaura target cleared id=621`、`killaura enabled=false`、`killaura state=disabled`；`02-killaura-disabled.webp` 中粉色 ESP 框消失（仅剩 fixture 框）。
- FrameLog 4064 行正常；无崩溃/异常栈，仅离线缺失可选资源 `NoSuchFileException` 告警（19 行）。
- 备注：打开聊天输入命令时短暂 `killaura state=paused:screen`，回车后恢复 `active`。

## 未覆盖
- 僵尸实际死亡（仅验证血量下降与击退后清除）；`killauraPlayers` 玩家目标路径；关闭 ESP（`killAuraEsp=false`）分支；其他类别（ANIMAL/VILLAGER）目标。

## 证据
`evidence/fabric-killaura-26.3-2026-12-26/`：`summary.md`、`01-killaura-zombie.webp`、`02-killaura-disabled.webp`、`frames.jsonl`、`launch.log`。
