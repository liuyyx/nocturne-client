# Fabric 1.15.2 KillAura 真机验证（2026-12-26）

## 配置
- 当前 `probe.jar`（99161B，含 1.15.2 `Host`/`HudOverlay`/`WorldOverlay`/`KillAuraOverlay`）。
- 1.15.2 缓存（Java 8、assets 1.15）+ `/tmp/nocturne-1152-mapped` + `reference-1.21.1` 降级副本（`allowCommands=1`，手动 Singleplayer→Reference→Play→`Load Anyway`，窗口 x≈0.31,y≈0.60）+ 临时 state `/tmp/p14-ka1152/state`；写 `state/runtime` 为 session UUID（`a6bce576-4774-4a4b-8b02-6e065c21dde5`），请求关闭 HUD/names/worldEsp/worldTraj/worldOre/scaffold/stealer/invManager，置 `killAuraEsp=true`、`killAuraRange=4`、`killAuraCps=12`、三类目标 true、`killAura=true`。
- 玩家 `(12.5, 76.0, 40.5)`，`/fill ~-3 ~ ~-2 ~3 ~4 ~5 minecraft:air` 清空 18 格并 `/summon minecraft:zombie ~ ~ ~2`。

## 结果（PASS）
- `state/ack` 第二行 `active 71415336343244`（启用时）/ `active 71434374091113`（测试中）；日志：
  - `killaura state=active`（打开聊天/界面时 `paused:screen` 后恢复 `active`）
  - 启用后即攻击世界已有实体：`damage id=381 health=11.0→8.0→7.0→4.0`、`damage id=324 health=11.3→8.36→7.42→4.48→3.54→0.6`
  - 僵尸：`target id=501 category=MONSTER health=20.0 distance=1.699999988079071 candidates=1 esp=CIRCLE`
  - `attack id=501 before=20.0 after=20.0`
  - `damage id=501 health=19.06 → 18.50835 → 17.50835 → 16.50835 → 15.568351 → 14.568351 → 13.628351`
  - 多次 `attack`；`target cleared id=501`
- `01-killaura.png`：燃烧僵尸周围可见粉色 ESP 框；`02-killaura-disabled.png`：`killAura=false` 后 `enabled=false`、`state=disabled`，粉色框消失（仅剩僵尸本体与火焰）。
- FrameLog 2971 条正常；日志 3609 行；无 `world tick unavailable`/`world render unavailable`/产品异常栈；告警为离线认证/Realms/OpenAL（无音频）/缺失声音与降级告警。

## 未覆盖
- 玩家目标与动物目标（本次为 MONSTER 及世界已有实体）；`killAuraEsp=false`；遮挡目标；CPS 精确测量；多目标切换；1.15.2 原生存档新建（使用 1.21.1 降级存档）。

## 证据
`evidence/fabric-killaura-1.15.2-2026-12-26/`：`summary.md`、`01-killaura.png`、`02-killaura-disabled.png`、`killaura-log.txt`、`frames.jsonl`、`launch.log`。
