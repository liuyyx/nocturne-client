# Forge 1.8.9 R3 共享 KillAura 产品路径真机验证（2026-12-29）

## 结论：PASS（核心；部分边界未覆盖）
- **共享路径/产品设置：PASS** — 使用 `/tmp/nocturne-parallel-final/forge/nocturne-probe.jar`（复制到独立 game，**399292 B**，2026-12-29 19:06:11，sha256 `704ccf84ec36064e5e5cda98541a80cb63706aab868c1792af7d4f97a7a1ec59`，含 `KillAuraBindings`/`KillAuraPresenter`/`KillAuraCapabilities`）；无 `NOCTURNE_KA_*`/FRAMES/FIXTURE 环境变量；启动日志 `killaura registered`，全部业务日志来自 `KillAuraBindings:info`（共享 Presenter）；无 `KillAuraOverlay:` 旧路径/双跑日志。入世后杀 GUI，state/request 串行（ack `killAura 35 true | active`、`killAura 51 false`）。
- **默认值（源码/运行确认）**：`killAuraPlayers=true`、`killAuraMobs=true`、`killAuraAnimals=true`、`killAuraVillagers=false`、`killAuraEsp=true`、espMode 默认 `CIRCLE`（`KillAuraPresenter.syncConfig` / `KillAura.Config`；GUI/request 无 espMode 可设键）。
- **分类与攻击：PASS**
  - 怪物：`killaura target id=26412 category=MONSTER health=16.0 distance=0.749... candidates=1 esp=CIRCLE` → 多条 `killaura attack id=26412 before=... after=...`、`killaura damage id=26412 health=15.08→14.16→13.16`、`target cleared id=26412`（`06-ka-creative.png`）。
  - 动物：召唤 Pig → `killaura damage id=27034 health=9.0`、`attack id=27034`、`damage id=27034 health=8.0`、`target cleared id=27034`（`08-animal-esp.png`）。
  - 村民默认关闭：`killAuraVillagers=false` 时新召唤 Villager 无任何 target/attack 日志；设 `killAuraVillagers=true`（ack 49 true）→ `attack id=26918 before=20→after=20`、`damage id=26918 health=19.0→18.0`、`target cleared`（`07-villager.png`）；再设回 false（ack 50 false）。
  - 注：`attack before/after` 常因血量同步滞后显示相等，`damage` 日志显示真实下降；KillAura 旋转/瞄准期间玩家被僵尸击落入水过一次，随后改用 creative 固定平台完成全部类别验证（`06`–`08`）。
- **ESP：PASS（默认 CIRCLE）** — `killAuraEsp=true`，`esp=CIRCLE` 日志；`08-animal-esp.png` 可见 Pig 周围白色 CIRCLE 环；目标死亡后 `killaura target cleared` 且环消失（`09-disabled.png`/`10-disabled-after-summon.png`）。**额外模式切换未覆盖**：Settings/request 无 `killAuraEspMode` 键（仅 `killAuraEsp` 开关），CIRCLE 以外的 CAPTURE_MARK/FIREFLY/DEOBF 未在真机切换（仅源码默认枚举）。
- **关闭/清理：PASS** — `killAura=false`（ack 51 false）→ `killaura enabled=false`、`killaura state=disabled`、`target cleared`；禁用后新召唤 Pig 等待 1.5s 无 target/attack 日志（`10-disabled-after-summon.png`）。离世（Esc Save and Quit）日志 `world changed`、ack `not-ready`（无 active）；重进同存档无残留 target/attack 日志（`12-rejoin.png`）。GUI kill 后 request 启用/禁用均生效（ack active/disabled），未测毫秒级同帧延迟。
- **异常**：`FATAL` 0、`Exception` 0、`world render unavailable` 0；无 `frames.jsonl`；无 confirm-mismatch/write_rejected/fault 产品日志。

## 环境/说明
- 严格仅隔离桌面 `mcp-niri_cua_isolated`（先 stop 清理；未提交/未改源码）；临时 state/game `/tmp/r3ka/forge`（存档副本 `新的世界`），无 FRAMES/FIXTURE/KA 环境；平台 `(0/1,100,0..3)`、`(-1,100,1/2)` stone，玩家 `(0.5,101,0.5)`；默认世界为生存难度 1（后被僵尸击落），后续 `/gamemode 1` creative 固定平台；召唤 Pig/Zombie/Villager 用 Wayland env `wchord` 输入大写首字母。
- 游戏/GUI 已关闭、隔离桌面已停止（`state: stopped`），无残留进程。

## 证据
`evidence/r3-killaura-2026-12-29/forge/`：
`summary.md`、`forge-client.log`、`game.log`、`gui.log`、`ack`、`request`、`runtime`、`latency.jsonl`、`overlay-key`、`launch.json`、`01-ka-active.png`、`02-ka-after3s.png`、`03-ka-villagers.png`、`04-ka-explicit.png`、`05-ka-latest.png`、`06-ka-creative.png`、`07-villager.png`、`08-animal-esp.png`、`09-disabled.png`、`10-disabled-after-summon.png`、`11-pause.png`、`12-rejoin.png`。

## 未覆盖
- ESP 额外模式（CAPTURE_MARK/FIREFLY/DEOBF）真机切换（无可设键）；未测多目标/优先级/玩家目标（单人无其他玩家）。
- 单人 guard 的多人端拒绝分支未测；GUI `NOCTURNE_KA_*` legacy 路径未测；未测离世时 KillAura 仍开启的强制清理（本轮先禁用再离世）。
- 攻击 `before/after` 数值实时性（常见相等，依赖 damage 日志）；未测击杀动画/掉落物。
