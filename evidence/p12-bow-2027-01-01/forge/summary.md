# P12.3 Forge 1.8.9 拉弓发射/消耗/轨迹清除验证（2027-01-01，HEAD c6e4539b）

## 结论:PASS
- 满蓄力拉弓预览出现；松开发射后箭数 **5→4**、轨迹日志出现 **`traj preview cleared (projectile ended)`**、终点标记框消失（青色像素 70→0）、无红棕色异常；无箭拉弓不发射/不消耗。

## 环境/构建
- 严格仅隔离桌面 `mcp-niri_cua_isolated`；清理残留；不提交；无 FRAMES/FIXTURE/GUI。
- 仓库 HEAD `c6e4539b`（工作树干净）；使用现有最新修复 jar `/tmp/nocturne-arrow-traj/forge-game/mods/nocturne-probe.jar`（未重建）→ `/tmp/p12-bow-forge/game/mods/`，**444542 B**，sha256 `f433536fd1fb88c878a7b8e892e7034499b3cedd4ebf739027e769cf43d20830`（核实匹配）。
- 独立 game/state/存档副本（`新的世界`）；`probe/forge189/run.sh --product` + `NOCTURNE_SOFTWARE_GL=1`；进入世界后 creative、tp `(0.5,151,0.5) yaw0`、铺 y150 地板、目标墙 `(0,151/152,8)` stone；survival（**未给 Resistance，避免药水粒子干扰红棕阈值**）；`worldTraj=true`，其他模块 false。

## 操作/日志/截图
- `/clear nocturnetest`；`/give nocturnetest bow 1`、`/give nocturnetest arrow 5`；tp、按 `1` 选弓槽。
- 拉弓：xdotool 右键 `mousedown 3` 保持 0.6s 时截图 `01-draw-preview.png`：弓已拉弓，箭数 5，目标墙中心有青色终点框（青色像素 70）；日志：
  - `[09:00:25] [Nocturne] traj preview kind=ARROW axis=Z ticks=2 x=0.5000 y=152.4182 z=8.0000`
- 继续按住至约 1.3s 后 `mouseup 3` 发射：
  - `[09:00:28] [Nocturne] traj preview cleared (projectile ended)`（明确清除）
  - 截图 `02-after-1s.png`/`03-after-2s.png`/`04-after-5s.png`：热键栏箭数 **5→4**；目标墙中心青色终点框**消失**（青色像素均 0）；红棕像素 459（正常基线，无异常尖峰；拉弓帧 1553 为弓/手/教程书正常棕色）。
- 无箭补测：`/clear nocturnetest`、`/give nocturnetest bow 1`（无 arrow）；按住右键 1.3s 松开（`05-no-arrow-draw.png`/`06-no-arrow-after.png`）：未发射、无箭消耗；仍显示 `traj preview kind=ARROW ...`（09:00:35 日志，青色 64）——**无箭时仅预览不消耗**，无 `projectile ended` 清除日志；无异常。
- 全程 `FATAL` 0、`Exception` 0、`world render unavailable` 0、无 `frames.jsonl`；无 confirm-mismatch/write_rejected/fault。

## 未覆盖/清理
- 未用命令直接计数箭数（截图 hotbar 5→4）；未测雪球/末影珍珠/其他弹射物；未测无箭 preview 在产品上是否应隐藏（本轮观察为仍显示预览但不可发射）；未测网络/多人/其他药水粒子。
- `forge-client.log`/`game.log`/`request`/`ack`/`runtime`/`latency.jsonl`/`launch.json` 及 `01`–`06` 截图已保存；游戏与隔离桌面已停止，无残留；未提交。

## 证据
`evidence/p12-bow-2027-01-01/forge/`：
`summary.md`、`forge-client.log`、`game.log`、`request`、`ack`、`runtime`、`latency.jsonl`、`launch.json`、`01-draw-preview.png`、`02-after-1s.png`、`03-after-2s.png`、`04-after-5s.png`、`05-no-arrow-draw.png`、`06-no-arrow-after.png`。
