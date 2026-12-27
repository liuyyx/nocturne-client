# Fabric 26.4 轨迹修复与回归真机复测（2026-12-27）

## 结论：PASS
- **多步雪球轨迹：PASS** — 日志 `traj preview kind=SNOWBALL axis=z ticks=5 x=0.5000 y=8.1460 z=8.0000`；整份日志 `ticks=0` 出现 0 次、`kind=SNOWBALL` 2 次；终点框截图 `01-traj-snowball.png`。
- **cleared：PASS** — 切空槽 -> `traj preview cleared (no throwable held)`；关闭 worldTraj -> `traj preview cleared (disabled)`。
- **worldOre 回归：PASS** — 启用后 `marks=4 [0,5,3=diamond, 2,9,-5=redstone, 3,10,-5=redstone, 3,11,-4=redstone]`；stone 遮挡 -> `marks=3`；移除遮挡 -> `marks=4`。
- **KillAura 回归：PASS** — 僵尸 id=630 真实受击 4 次，health `20.0 -> 19.06 -> 18.688799 -> 18.511421 -> 18.14022`；`target cleared`、`enabled=false`。
- **状态/日志/清理：PASS**。

## 环境
- 严格仅隔离桌面 `mcp-niri_cua_isolated`；先停止残留桌面/进程；不提交 git。
- 26.4 `probe.jar`：198570B，mtime 13:50:00，sha256 `574224c1b994dcc4…`；26.4 缓存（Java 25）；存档 `/tmp/phase1-263-trajfix/save`（1.21.11 reference 副本）复制到 `/tmp/phase1-264-trajfix/save`；临时 state `/tmp/phase1-264-trajfix/state`；`TEST_SAVE` + `PROBE_QUICKPLAY=1`；未设 `NOCTURNE_FRAMES`/`NOCTURNE_FIXTURE`。
- 启动流程沿用 26.4 parity：Welcome -> Continue -> 升级提示 `I Know What I'm Doing!` -> 最终确认 -> 进入世界（升级副本 `Reference`/`新的世界`）。
- 本次未启动 GUI，使用游戏 + state/request（runtime 会话 `33333333-4444-5555-6666-777777777777`）；`ack`/`runtime` 正常。

## 1. 多步雪球轨迹
- 场景：`/setblock 0/1 7 0 stone` 高台；z=8 石墙 `(x0..2,y4..12,z8)`；清空路径 `(-2..3,y6..14,z1..6)`；`/tp @s 0.5 8 0.5 0 8`；`/give @s minecraft:snowball 16`；`worldTraj=true`。
- 日志（14:30:00）：`[Nocturne] traj preview kind=SNOWBALL axis=z ticks=5 x=0.5000 y=8.1460 z=8.0000`；切空槽后 `cleared (no throwable held)`；切回雪球并 `worldTraj=false` -> `cleared (disabled)`。
- 截图：`01-traj-snowball.png`（终点框）、`02-traj-cleared-slot.png`、`03-traj-cleared-disabled.png`。

## 2. worldOre 与 KillAura 回归
- worldOre：`/tp @s 0.5 4 0.5 0 0`；`/setblock 0 5 3 diamond_ore`；`worldOre=true`：
  - `[14:30:31] ores filter=all marks=4 [0,5,3=diamond, 2,9,-5=redstone, 3,10,-5=redstone, 3,11,-4=redstone]`（`04-ore-visible.png`）
  - `setblock 0 5 2 stone` -> `[14:30:33] marks=3`（`05-ore-occluded.png`）
  - `setblock 0 5 2 air` -> `[14:30:35] marks=4`（`06-ore-restored.png`）
- KillAura：`/summon minecraft:zombie ~ ~ ~2`；`killAura=true`：
  - `target id=630 category=MONSTER health=20.0 distance=1.7 candidates=1 esp=CIRCLE`
  - `damage id=630 health=19.06`、`18.688799`、`18.511421`、`18.14022`
  - `target cleared id=630`；`killAura=false` -> `enabled=false`；截图 `07-killaura-damage.png`。

## 状态/日志/清理
- 最终 `ack`：`1 33333333-4444-5555-6666-777777777777 worldOre 7 true`；`runtime` 同会话；`request`/`ack`/`runtime`/`latency.jsonl` 已保存。
- 未设 `NOCTURNE_FRAMES`，无 `frames.jsonl`。
- 无 `world tick unavailable`/`world render unavailable`/`product trajectory read failed`/`FATAL`；Exception 37/ERROR 11 为旧 1.21.11 reference 存档升级序列化、离线认证/资源等既有告警；无产品功能异常。
- 游戏已关闭、隔离桌面已停止，无残留。

## 未覆盖/说明
- 本次未启动 GUI `--overlay`（游戏直连 state/request），无 `gui.log`。
- 仅验证 26.4 单次雪球样本；未测弓+箭/其他投掷物；worldOre 仅单矿石+既有红石；未重复满包/末影箱/InvManager 等子场景。
- 存档来自 1.21.11 reference 升级副本，升级告警为既有数据兼容告警。

## 证据
`evidence/phase1-264-traj-fix-2026-12-27/`：
`summary.md`、`launch.log`、`01-traj-snowball.png`、`02-traj-cleared-slot.png`、`03-traj-cleared-disabled.png`、`04-ore-visible.png`、`05-ore-occluded.png`、`06-ore-restored.png`、`07-killaura-damage.png`、`request`、`ack`、`runtime`、`latency.jsonl`。
