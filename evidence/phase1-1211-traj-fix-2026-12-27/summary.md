# Fabric 1.21.1 MISS 修复后多步轨迹与矿石回归（2026-12-27）

## 结论：PASS
- **worldTraj 多步轨迹：PASS** — 雪球日志 `traj preview kind=SNOWBALL axis=z ticks=5 x=0.5000 y=110.1460 z=8.0000`；整份日志 `ticks=0` 出现 0 次、`ticks=5` 出现 2 次；终点框截图 `01-traj-snowball.png`。
- **cleared：PASS** — 切空槽（键 2）`traj preview cleared (no throwable held)`；关闭 worldTraj `traj preview cleared (disabled)`（`02-traj-cleared-slot.png`、`03-traj-cleared-disabled.png`）。
- **worldOre 回归：PASS** — 放置 diamond_ore 后 `ores filter=all marks=1 [8,78,11=diamond]`（`04-ore-visible.png`）；stone 遮挡 `marks=0`（`05-ore-occluded.png`）；移除遮挡恢复 `marks=1 [8,78,11=diamond]`（`06-ore-restored.png`）。MISS 过滤未误伤矿石命中。
- **状态/日志/清理：PASS**。

## 环境
- 严格仅隔离桌面 `mcp-niri_cua_isolated`；先停止残留桌面/进程；不提交 git。
- 1.21.1 `probe.jar` + 缓存；存档 `/home/liuyyx/.cache/nocturne-fabric-p00/1.21.1/reference-1.21.1` 复制到 `/tmp/phase1-1211-trajfix/save`；临时 state `/tmp/phase1-1211-trajfix/state`；GUI `--overlay` + `PROBE_QUICKPLAY=1`；未设 `NOCTURNE_FRAMES`/`NOCTURNE_FIXTURE`。
- 首次进入为 Welcome 界面，点击 Continue 后进入世界（出生点 `(8.5,77,8.5)`）；GUI 连接正常（ack/runtime 会话 `c8bf0615-994f-afbe-fb1d-92a5aa741159`）。

## 轨迹测试
- 场景：`/setblock 0/1 109 0 stone` 高台；z=8 石墙 `(x0..2,y104..114,z8)`；清空路径 `(-2..3,y106..116,z1..6)`；`/tp @s 0.5 110 0.5 0 8`；`/give @s minecraft:snowball 16`；`worldTraj=true`。
- 日志（14:18:55）：`[Nocturne] traj preview kind=SNOWBALL axis=z ticks=5 x=0.5000 y=110.1460 z=8.0000`；切空槽后 cleared no throwable；切回雪球后关闭 worldTraj -> cleared disabled。
- 证据：`01-traj-snowball.png`、`02-traj-cleared-slot.png`、`03-traj-cleared-disabled.png`、`launch.log`。

## worldOre 回归
- 返回 `(8.5,77,8.5)`，清空 `(7..10,77..79,9..12)` 后 `setblock 8 78 11 diamond_ore`：
  - `marks=1 [8,78,11=diamond]`（14:19:20）
  - `setblock 8 78 10 stone` -> `marks=0`（14:19:22）
  - `setblock 8 78 10 air` -> `marks=1 [8,78,11=diamond]`（14:19:25）
- 证据：`04-ore-visible.png`、`05-ore-occluded.png`、`06-ore-restored.png`。

## 状态/日志/清理
- 最终 `ack`：`1 c8bf0615-994f-afbe-fb1d-92a5aa741159 worldTraj 41 false`；`runtime` 同会话；`request`/`ack`/`runtime`/`latency.jsonl`/`gui.log`/`overlay-key` 已复制到证据目录；`gui.log` 0 字节。
- 未设 `NOCTURNE_FRAMES`，无 `frames.jsonl`。
- 无 `world tick unavailable`/`world render unavailable`/`product trajectory read failed`/`FATAL`；Exception 18/ERROR 3 为离线认证/资源等既有告警；日志中 `Invalid boolean` 2 次、`Unknown block type` 12 次为测试脚本早期聊天粘贴多出尾随 `v` 的无效命令（非产品异常），改为粘贴后 BackSpace 后所有命令正常执行。
- 已关闭游戏/GUI 并停止隔离桌面，无残留。

## 未覆盖
- 仅单次雪球样本；弓+箭未单独测；仅验证 1.21.1（其他 Fabric 版本未复测）。
- worldOre 仅验证单矿石可见/遮挡/恢复；未测复杂地形/多矿。
- 1.21.1 首次启动的 Welcome 界面需人工点击 Continue（非产品逻辑问题）。
