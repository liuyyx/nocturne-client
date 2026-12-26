# Fabric 1.21.11 KillAura + 轨迹朝向修正真机验证（2026-12-26）

## 配置
- 新 `probe.jar` 12-26 13:42 构建（99567B，含 `KillAuraOverlay` 与轨迹修正）。
- 缓存 + `reference-p00-20261219` + `PROBE_QUICKPLAY=1` + 临时 state `/tmp/p14-ka12111/state`；经 `state/request` 关闭 HUD/names/worldEsp/worldTraj/worldOre，置 `killAura=true`、`killAuraEsp=true`、`killAuraRange=4`、`killAuraCps=12`、`killAuraPlayers/Mobs/Animals=true`。
- 场景：reference P00 盔甲架场景，相机 `[0.5, ~5.62, 0.5]`。

## KillAura 结果（PASS）
- 启用：日志 `killaura enabled=true`、`killaura state=active`。
- 召唤 `/summon minecraft:zombie ~ ~ ~2`（剪贴板粘贴后 BackSpace 去掉附加 `v`）成功；日志：
  - `killaura target id=949 category=MONSTER health=20.0 distance=1.6999 candidates=1 esp=CIRCLE`
  - `killaura attack id=949 before=20.0 after=20.0`（同 tick 伤害在服务端结算）
  - `killaura damage id=949 health=19.06` → 后续降至 16.63
- 画面 `01-killaura-zombie.webp`：僵尸周围出现粉色 KillAura ESP 框（同时可见 fixture 青色框）；日志共 14 次 attack、10 次 damage、3 次 target 记录；僵尸被击退到 aimRange(3.0) 外后 `killaura target cleared id=949`。
- 关闭：`killAura=false` 后日志 `killaura enabled=false`、`killaura state=disabled`，无 ESP 框（`02-killaura-disabled.webp`）。
- **ack 偏差（已补测 PASS）**：首次手动 request 未写 `state/runtime` 会话标记，`ack` 第二行仅心跳；补测模拟 GUI 先写 `state/runtime` 为 request 同 session UUID，再写 `request`（killAura=true）并进入世界，`state/ack` 第二行为 `active <nanos>`（两次读取：`active 35048478861516`、`active 35064073708390`）；开聊天/命令时短暂 `paused-screen` 后恢复 `active`。召唤僵尸后仍正常 target/attack/damage（id=909，health 20.0→19.06→18.69），日志 `ack-launch.log`，FrameLog 2522 行，仅离线可选资源告警。**PASS**。
- FrameLog 14506 行正常；无崩溃/异常栈，仅离线缺失可选资源 `NoSuchFileException` 与 401 认证告警。

## 轨迹朝向修正（PASS）
- 置 `worldTraj=true`，`/give @s minecraft:snowball 16` 并选中雪球（当前朝向被 KillAura 转向 -x 墙）：
  - 默认：`traj preview kind=SNOWBALL axis=x ticks=0 x=-0.9987 y=5.5200 z=0.4384`（`03-traj-default.webp`）。
  - 上移鼠标改变 pitch（`dy -200`）后切空槽再选回：`cleared (no throwable held)` → `traj preview kind=SNOWBALL axis=x ticks=0 x=-0.8108 y=6.2472 z=0.4461`（`04-traj-lookup-2.webp`）。
  - 水平方向（x/z）保持一致、y 随 pitch 抬升 5.52→6.25，说明 pitch 仅影响垂直分量、未再被误用为 yaw。**PASS**。

## 未覆盖
- 僵尸实际死亡（仅验证血量下降与击退后清除）；`killauraPlayers` 玩家目标路径；投掷物实际飞行多步路径（仍 ticks=0 立即命中）。

## 证据
`evidence/fabric-killaura-1.21.11-2026-12-26/`：`summary.md`、`01-killaura-zombie.webp`、`02-killaura-disabled.webp`、`03-traj-default.webp`、`04-traj-lookup-2.webp`、`frames.jsonl`、`launch.log`、`ack-launch.log`。
