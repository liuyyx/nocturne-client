# P12.3 KillAura CPS + 自然实体/ESP 遮挡真机 - Fabric 1.21.1（2026-12-30）

## 结论
- 1) KillAura CPS 真机：**PASS（CPS=2 接近 2.0；CPS=10 实测 7.86，受软件渲染 tick 量化影响但仍显著高于 CPS=2）**。
- 2) 自然实体/ESP 遮挡：**PASS**（可见时单个 `Entity` 标签 + 单个青色框；石墙遮挡后两者消失；拆墙后恢复；关闭后消失）。

## 环境/构建
- 严格仅隔离桌面 `mcp-niri_cua_isolated`；清理残留；不提交；无 FRAMES/FIXTURE/GUI overlay。
- `/tmp/nocturne-r4-fix/fabric/1.21.1/probe.jar` → `/tmp/p12-ka-1211/probe.jar`，**296250 B**，sha256 `c7f236d5a9499b151000fd3e65283f8d89313fa8857f26d97b39ffecd0635eb9`（核实匹配）。
- 独立 save/state；`probe/fabric/run.sh ~/.cache/nocturne-fabric-p00/1.21.1` + `PROBE_QUICKPLAY=1`；进入世界建 y=120 平台，tp `(0.5,121,0.5)` yaw0/pitch0、survival、resistance、time day；`/clear @s` 空手。仅 1.21.1 宿主执行，Forge 1.8.9 未重复。

## 1. KillAura CPS（Python 每 4ms 轮询日志，记录每条 `killaura attack` 时刻；无聊天命令插入）
### CPS=2
- 目标：`/kill @e[type=minecraft:zombie]` 后 `/summon minecraft:zombie 0.5 121 2.5 {NoAI:1b}`（回显 `Summoned new Zombie`）；`killAuraCps=2`、`killAura=true`（`mobs` 默认开）。
- 目标日志：`killaura target id=503 category=MONSTER health=19.0 distance=1.699999988079071 candidates=1 esp=CIRCLE`。
- 轮询 3.6s：共 **7 次** `killaura attack`，首末跨度 **3079.0ms**；间隔 `[430.4, 544.5, 544.1, 498.7, 511.3, 550.0]` ms，均值 **513.2ms** / 中位 527.7ms → **1.95 CPS**（相对标称 2 CPS 误差 2.5%）。示例：`killaura attack id=503 before=19.0 after=19.0`。
- 关闭：`killaura target cleared id=503`、`killaura enabled=false`、`killaura state=disabled`；`01-cps2.png`。

### CPS=10
- 重新 `/kill`/`/summon zombie ... {NoAI:1b}`；`killAuraCps=10`、`killAura=true`（目标 id=617 category=MONSTER）。
- 轮询 2.4s：共 **19 次** `killaura attack`，首末跨度 **2289.4ms**；间隔 84–153ms，均值 **127.2ms** / 中位 143.5ms → **7.86 CPS**（相对标称 10 CPS 低约 21%）；`02-cps10.png`。
- 说明：代码门限为 `1000/10=100ms`，但本轮软件 GL 下客户端 tick 实测约 15.7 TPS（约 64ms/tick），100ms 门限后需等到下一个 tick → 约 2 tick≈127ms，故实测约 7.9 CPS；仍较 2 CPS 明显更高（间隔 513→127ms），无丢日志/异常。关闭后 `target cleared id=617`、`enabled=false`、`state=disabled`，总 attack 日志 28 条 = 7+19+ 已清空前无残留。

## 2. 自然实体与 ESP 遮挡
- 设置：`names=true`、`worldEsp=true`、`nameScale=100`；`/summon minecraft:pig 0.5 122 3.0 {NoAI:1b}`（回显 `Summoned new Pig`）；toast `Name Tags enabled` / `ESP enabled`；日志 `[Nocturne] nameScale 100 fontHeight 9`（当前 jar 未输出旧 `world feature names=true` 行）。
- 可见（`03-visible.png`）：Pig 位于 `(0.5,122,3.0)`、玩家 `(0.5,121,0.5)`，画面中仅 **1 个 `Entity` 标签 + 1 个青色 ESP 框**（无重复/旧双路径）。
- 遮挡：`/fill 0 121 2 0 123 2 minecraft:stone`（回显 `Successfully filled 3 block(s)`，位于玩家与 Pig 之间 z=2）→ `04-occluded.png`：石墙完全遮挡 Pig，标签与 ESP 框均消失；产品无逐实体遮挡日志（渲染侧判断），以截图对比为准。
- 恢复：`/fill 0 121 2 0 123 2 minecraft:air`（回显 `Successfully filled 3 block(s)`）→ `05-restored.png`：单个 `Entity` 标签 + 单个青色框恢复。
- 关闭：`names=false`、`worldEsp=false` → toast `Name Tags disabled` / `ESP disabled`；`06-disabled.png` 中 Pig 仍可见但无标签/框；ack 末行 `worldEsp 23 false`。随后 `/kill` 清理 Pig/Zombie。

## 日志/清理/异常/未覆盖
- `FATAL` 0、`Exception` 18（离线 auth/缺 assets 既有环境告警）、`world render unavailable` 0、无 `frames.jsonl`；`confirm-mismatch`/`write_rejected`/`fault` 0。
- 已 `killAura=false`、`killAuraVillagers=false`、`names=false`、`worldEsp=false`；`request`/`ack`/`runtime`/`latency.jsonl`/`launch.json`/`launch.log` 已保存；游戏与隔离桌面已停止，无残留；未提交。
- 未覆盖：仅 Fabric 1.21.1（Forge 1.8.9 未重复 CPS/遮挡）；CPS=10 未在稳定 20 TPS/硬件渲染下复测（本轮实测 7.86 CPS，受软件渲染 tick 限制）；CPS 测试期间僵尸受击冷却导致实际血量下降慢于攻击计数（攻击日志频率仍按发送记录）；遮挡仅测单 Pig/单 3 格石墙，未测其他实体/透视/多遮挡。
- 观察（非本次范围）：截图间 HUD `Player HP` 显示曾为 `10/10`、`20/20`、`5/10` 不一，未影响标签/ESP/遮挡判定，未定位。

## 证据
`evidence/p12-ka-natural-2026-12-30/1211/`：
`summary.md`、`launch.log`、`launch.json`、`request`、`ack`、`runtime`、`latency.jsonl`、`01-cps2.png`、`02-cps10.png`、`03-visible.png`、`04-occluded.png`、`05-restored.png`、`06-disabled.png`。
