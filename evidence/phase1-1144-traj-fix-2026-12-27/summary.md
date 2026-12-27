# Fabric 1.14.4 MISS 修复后多步轨迹与矿石回归（2026-12-27）

## 结论：PASS
- **多步雪球轨迹：PASS** — 日志 `traj preview kind=SNOWBALL axis=z ticks=5 x=17.5000 y=80.1460 z=32.0000`；整份日志 `ticks=0` 出现 0 次、`kind=SNOWBALL` 2 次；终点框截图 `01-traj-snowball.png`。
- **cleared：PASS** — 切空槽 -> `traj preview cleared (no throwable held)`；关闭 worldTraj -> `traj preview cleared (disabled)`（`02-traj-cleared-slot.png`、`03-traj-cleared-disabled.png`）。
- **worldOre 回归：PASS** — `marks=1 [17,73,28=diamond]` → stone 遮挡 `marks=0` → 移除遮挡 `marks=1 [17,73,28=diamond]`（`04/05/06`）。
- **HUD names 开关：PASS** — `names=false` ack -> `names=true` ack，最终 `names 9 true`。
- **状态/日志/清理：PASS**。

## 环境
- 严格仅隔离桌面 `mcp-niri_cua_isolated`；先停止残留桌面/进程；不提交 git。
- 1.14.4 `probe.jar`：195625B，mtime 13:49:29，sha256 `4bfc4e3a4c48f5bd…`；源码 `probe/fabric/1.14.4/WorldBindings.java:130` 已确认 `hit == null || hit.method_17783() == class_239.class_240.field_1333` 按未命中返回 null。
- 1.14.4 缓存（Java 8、assets 1.14）+ `/home/liuyyx/.cache/nocturne-fabric-p00/1.21.1/reference-1.21.1` 复制到 `/tmp/phase1-1144-trajfix/save`；手动 Singleplayer -> Reference（New World, Version 1.21.1）-> Play Selected World -> `Load Anyway`；临时 state `/tmp/phase1-1144-trajfix/state`（session `55555555-6666-7777-8888-999999999999`）；未设 `NOCTURNE_FRAMES`/`NOCTURNE_FIXTURE`。
- 本次未启动 GUI；游戏直连 state/request；`ack`/`runtime` 正常。

## 1. 多步雪球轨迹
- 场景：`/setblock 17 79 24 minecraft:stone` 支撑；`/setblock 17 80 32 minecraft:stone` 墙面；`/tp @s 17.5 80 24.5 0 8`；`/clear @s`；`/give @s minecraft:snowball 16`；选槽 1；`worldTraj=true`。
- 日志（14:47:02）：`[Nocturne] traj preview kind=SNOWBALL axis=z ticks=5 x=17.5000 y=80.1460 z=32.0000`；切槽 2 -> `cleared (no throwable held)`；切回槽 1 后 `worldTraj=false` -> `cleared (disabled)`。
- 证据：`01-traj-snowball.png`、`02-traj-cleared-slot.png`、`03-traj-cleared-disabled.png`、`launch.log`。
- 说明：1.14.4 聊天粘贴会产生尾随 `v`（如 `stonev`），且连续快速命令易丢；脚本改为粘贴后 BackSpace、命令间隔 0.8s 后所有命令正常执行（非产品问题）。

## 2. worldOre / names
- 返回 `(17.5,72,24.5)`，清空 `(15..20,72..76,25..30)`；`/setblock 17 73 28 diamond_ore`；`worldOre=true`：
  - `[14:47:19] ores filter=all marks=1 [17,73,28=diamond]`（`04-ore-visible.png`）
  - `setblock 17 73 27 stone` -> `[14:47:21] marks=0`（`05-ore-occluded.png`）
  - `setblock 17 73 27 air` -> `[14:47:24] marks=1 [17,73,28=diamond]`（`06-ore-restored.png`）
- names：`names 8 false` ack；`names 9 true` ack；最终 `ack`：`1 55555555-6666-7777-8888-999999999999 names 9 true`。

## 状态/日志/清理
- `runtime` 同会话；`request`/`ack`/`runtime`/`latency.jsonl` 已保存；未设 FRAMES，无 `frames.jsonl`。
- 无 `world tick unavailable`/`world render unavailable`/`product trajectory read failed`/FATAL；Exception 3/ERROR 478 为 1.21.1 存档降级到 1.14.4 的缺失 chunk 数据/缺失声音等既有告警（`Chunk file ... is missing level data`），无产品功能异常。
- 游戏已关闭、隔离桌面已停止，无残留。

## 未覆盖/说明
- 本次未启动 GUI；KillAura 可选回归未做（1.14.4 本 probe 未验证该 Presenter）。
- 仅单次雪球样本（无弓+箭/其他投掷物）；worldOre 单矿石+单遮挡块；存档为 1.21.1 降级副本，非 1.14.4 原生世界。
- 未测其余旧版本（1.15.2–1.21.11）逐版本真机。

## 证据
`evidence/phase1-1144-traj-fix-2026-12-27/`：
`summary.md`、`launch.log`、`01-traj-snowball.png`、`02-traj-cleared-slot.png`、`03-traj-cleared-disabled.png`、`04-ore-visible.png`、`05-ore-occluded.png`、`06-ore-restored.png`、`request`、`ack`、`runtime`、`latency.jsonl`。
