# P12.3 Forge 1.8.9 弓箭命中/落地后轨迹清除真机（2026-12-31）

## 结论:FAIL（等待 8s 无 `traj cleared`，命中处残留标记；箭数减少/无异常）
- Preview 与发射/消耗正常；但箭命中目标墙后等待 8s，日志始终无 `traj cleared`（仅 `straj start id=1`/`traj start id=1`），截图中命中处仍见轨迹终点/标记框（`04-after-8s.png`/`05-final.png`）；按任务标准“无 cleared 且残留终点框”如实 FAIL。

## 环境/构建
- 严格仅隔离桌面 `mcp-niri_cua_isolated`；清理残留；不提交；无 FRAMES/FIXTURE/GUI。
- 当前源码重建（`NOCTURNE_BUILD_ONLY=1 bash probe/forge189/run.sh --product`）到 `/tmp/p12-rem3-arrow/game/mods/nocturne-probe.jar`，**442660 B**，sha256 `0b8e73c2d02c326749aca51605721cb9f7523666fc501f5d10255cd509c54a38`。
- 独立 game/state/存档副本（`新的世界`）；进入世界后 creative、tp y151、铺 y150 地板（避免 chunk 未加载）后 survival+resistance，tp `(0.5,151,0.5) yaw0`；前方目标墙 `(0,151,8)`、`(0,152,8)` stone。

## 操作/日志
- `/clear nocturnetest`；`/give nocturnetest bow 1`、`/give nocturnetest arrow 5`（聊天确认）；按 `1` 选弓槽；`worldTraj=true`。
- Preview 日志：`[Nocturne] traj preview kind=ARROW axis=Z ticks=2 x=0.5000 y=152.4182 z=8.0000`；`01-preview.png` 显示弓、箭数 5 与轨迹目标点（伴随红色/棕色方块渲染异常，见下）。
- 发射：xdotool 物理右键 `mousedown 3` 保持 1.25s → `mouseup 3`；箭数热键栏 **5→4**（`05-final.png`）。
- 发射后 1–8s 轮询日志（`forge-client.log` 19:51:02）仅有：
  - `straj start id=1 kind=ARROW x=0.3373 y=152.4863 z=3.5576`
  - `traj start id=1 kind=ARROW x=0.3099 y=152.4351 z=6.5888 mx=-0.0026 my=-0.0833 mz=3.0269`
  - **直到 t+8s 无 `traj cleared`/追踪结束日志**；箭应已命中 z=8 墙（z=6.59、mz=3.03，约 0.5s 命中），但追踪状态未清除。
- 截图：`02-after-2s.png` 墙中心可见小终点标记；`03-after-5s.png`、`04-after-8s.png`、`05-final.png` 标记仍在（且 5s/8s 画面出现大量红色/棕色方块渲染异常，疑似轨迹/实体渲染问题，非本次修复范围）；箭已不在飞行路径，但终点框残留 → FAIL。
- 日志无 `confirm-mismatch`/`write_rejected`/`fault`；`FATAL` 0、`Exception` 0、`world render unavailable` 0、无 `frames.jsonl`。

## 未覆盖/清理
- 未测试箭真正消失（如 60s 僵尸射箭 despawn/落入虚空）后的清除；未测试水面/生物命中；未定位红色/棕色方块渲染异常根因；未测试多次箭连续发射。
- `forge-client.log`/`request`/`ack`/`runtime`/`latency.jsonl`/`launch.json` 及 `01`–`05` 截图已保存；游戏与隔离桌面已停止，无残留；未提交。

## 证据
`evidence/p12-remaining3-2026-12-31/arrow/`：
`summary.md`、`forge-client.log`、`request`、`ack`、`runtime`、`latency.jsonl`、`launch.json`、`01-preview.png`、`02-after-2s.png`、`03-after-5s.png`、`04-after-8s.png`、`05-final.png`。
