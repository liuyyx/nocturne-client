# P12.3 剩余边界真机 - Fabric 1.21.1（2026-12-30）

## 结论
- 1) 手动介入后立即禁用：**PASS**（手动布局保留、旧计划无后续 move/confirm-mismatch；本宿主日志仅 `invmanager enabled=false`，未输出 `stop reason=disabled`）。
- 2) Scaffold delay=6 精确间隔：**PASS**（两次 `scaffold place` 日志到达间隔 **301.4ms**，放置成功，关闭后槽位恢复）。
- 3) WanderingTrader 分类：**PASS**（WT 期间无 `killaura target/attack`；同位置普通 Villager 立即产生 `category=VILLAGER` target/attack）。

## 环境
- 严格仅隔离桌面 `mcp-niri_cua_isolated`；清理残留；不提交；未设 FRAMES/FIXTURE/GUI overlay。
- 构建：`/tmp/nocturne-r4-fix/fabric/1.21.1/probe.jar` → `/tmp/p12-edges-1211/probe.jar`，**296250 B**，sha256 `c7f236d5a9499b151000fd3e65283f8d89313fa8857f26d97b39ffecd0635eb9`（核实匹配）。
- `/tmp/p12-edges-1211/save`（此前测试存档副本）+ 临时 state；`probe/fabric/run.sh ~/.cache/nocturne-fabric-p00/1.21.1` + `PROBE_QUICKPLAY=1`；进入世界后 creative 建 y=120 平台 `(-2..2, 120, -3..0)`、`/fill ... air` 清空 z>=1，tp `(0.5,121,0.5)` yaw0、survival、resistance、time day。

## 1. InvManager 手动介入后立即禁用（1.21.1）
- 布局：slot0 dirt×5；slot9 dirt×10；slot10 diamond×5；slot11 dirt×10；slot12 stone×3（`00-inv-layout.png`）；`invManagerDelay=500`、`invManager=false` 先开背包截图确认，再 `invManager=true`、按 E 重新打开。
- 时序/操作：轮询日志约 **563.6ms** 后见 `invmanager plan moves=3 clicks=7 invCount=33`；检测到后立即 desk-input 点击 `(416,440)`=slot9（拾起 dirt10×10）→ `(672,440)`=slot13 空槽（放下），并在同一时刻（plan 后约 **46ms**）写入 `invManager=false` 请求。
- 截图：`00-inv-layout.png`（移动前 `[dirt10, diamond5, dirt10, stone3, 空]`）→ `01-after-manual-disabled.png`/`02-after-wait.png`（slot9 空、slot13 dirt10×10、其余不变，等待 1s 后仍保持）。
- 关键日志（`launch.log` 20:25:44–45）：
  - `invmanager menu open invCount=33`；`before slot=0 dirt5 / slot=9 dirt10 / slot=10 diamond5 / slot=11 dirt10 / slot=12 stone3`
  - `invmanager plan moves=3 clicks=7 invCount=33`
  - `invmanager enabled=false`
  - 之后无 `move index`/`sorted`/`clean`/`confirm-mismatch`/`write_rejected`；`confirm-mismatch` 总计数 0。
- 说明：本宿主未打印 `stop reason=disabled`（仅 `enabled=false`）；从无任何 move/confirm-mismatch 且布局保留确认旧计划已取消。无异常。

## 2. Scaffold delay=6 精确间隔（1.21.1）
- 准备：`/clear @s`；`hotbar.0=stone 16`；`hotbar.2=stick 1`；选择 slot2（key 3）；玩家 `(0.5,121,0.5)` yaw0；平台支撑块 `(0,120,0)` 为 stone；目标 `(0,120,1)`、`(0,120,2)` 为 air（两条 `/setblock ... air` 提示 `Could not set the block`，因原本即 air；不影响放置）。
- `scaffoldDelay=6`、`scaffold=true`；脚本轮询日志（2ms 间隔，无聊天命令插入中间）并在第一次 place 后按住 W 170ms 走上新放置的 z=1 支撑块，触发前方 z=2 的第二次放置。
- 关键日志（`launch.log` 20:25:55）：
  - `scaffold enabled=true`；`scaffold state=active`
  - `[20:25:55] scaffold place x=0 y=120 z=1 slot=0 before=16 after=15 ok=true placed=1`（检测到时刻相对启用 +22.0ms）
  - `[20:25:55] scaffold place x=0 y=120 z=2 slot=0 before=15 after=14 ok=true placed=2`
  - **两次日志到达间隔 301.4ms**（轮询时刻差；符合 6 tick≈300ms，250–450ms 内）。
- 关闭：`scaffold=false` → `scaffold enabled=false`、`scaffold state=disabled`；`04-scaffold-disabled.png` 显示快捷栏高亮回到 slot2 stick（原选中槽恢复）、stone 剩 14；无异常/frames。

## 3. WanderingTrader 分类（1.21.1）
- 准备：`killAura=false`、`killAuraVillagers=false`；平台 `(0.5,121,2.5)` `/summon minecraft:wandering_trader ~ ~ ~`；开启 `killAuraVillagers=true`、`killAura=true`，等待 3s（`05-wandering-trader.png` 可见 WT 在面前）。
- 关键日志（20:26:02–04）：
  - `killaura enabled=true`；`killaura state=active`
  - **无任何 `killaura target`/`killaura attack` 日志**（WT 未被选为 VILLAGER/其他 target，未被攻击）。
  - 仅出现 `killaura damage id=490 health=6.0 → 4.0 → 2.0`（3 条；为健康变化监测日志，不是 target/attack；id=490 实体类型未解析，健康 6 不符合 WT，疑似邻近日光燃烧的蝙蝠等环境实体；WT 未被 target/attack）。
- 对照：`/kill @e[type=minecraft:wandering_trader]` 后原位 `/summon minecraft:villager`，立即出现：
  - `killaura target id=602 category=VILLAGER health=20.0 distance=1.699999988079071 candidates=1 esp=CIRCLE`
  - `killaura attack id=602 before=20.0 after=20.0` 等多次，最终 `killaura target cleared id=602`（`06-villager-target.png`）。
- 结论：killAura 开启且能识别普通 Villager，但 WanderingTrader 未被分类为 VILLAGER、未被选中/攻击；关闭 `killAura=false`、`killAuraVillagers=false` 并清理实体。

## 状态/清理/异常
- 最终状态：`invManager=false`、`scaffold=false`、`killAura=false`、`killAuraVillagers=false`、`names=false`、`worldEsp=false`、`stealer=false`；`request`/`ack`/`runtime`/`latency.jsonl`/`launch.json`/`launch.log` 已保存。
- `FATAL` 0、`Exception` 18（离线 auth/缺 assets 既有环境告警）、`world render unavailable` 0、无 `frames.jsonl`；无产品异常。
- 游戏与隔离桌面已停止，无残留；未提交。

## 未覆盖/说明
- 1.21.1 立即禁用分支未出现 `stop reason=disabled` 日志（仅 `enabled=false`）；未逐帧确认该路径的 wasOpen 清理内部时序（结果无 move/confirm-mismatch、手动布局保留）；未测“手动移动后再执行 move 中途禁用”的更窄时序。
- Scaffold 仅测 yaw0 正向连续两格与单次 slot2→slot0→slot2 恢复；未测其他方向/随机延迟/max delay/多材料切换；`Could not set the block` 为预先清空 air 的无操作提示。
- WanderingTrader 仅验证未被选为 target/attack；未直接解析 `killaura damage id=490` 对应实体及死亡原因；未测多个 Villager/WT 混合优先级；未测 `killAuraVillagers=false` 时普通 Villager 排除（已有 R1 证据）。

## 证据
`evidence/p12-edges-2026-12-30/1211/`：
`summary.md`、`launch.log`、`launch.json`、`request`、`ack`、`runtime`、`latency.jsonl`、`00-inv-layout.png`、`01-after-manual-disabled.png`、`02-after-wait.png`、`03-scaffold-placed.png`、`04-scaffold-disabled.png`、`05-wandering-trader.png`、`06-villager-target.png`。
