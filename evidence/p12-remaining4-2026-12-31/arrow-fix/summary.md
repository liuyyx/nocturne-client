# P12.3 Forge 1.8.9 弓箭轨迹清除修复复测（2026-12-31）

## 结论:FAIL（核心清除/终点框/箭数/重预览均 PASS；但红棕色方块渲染异常在重新持弓 preview 时仍复现）
- 日志出现 `[Nocturne] traj preview cleared (projectile ended)`；箭数 5→4；2s/8s 截图命中处青色终点标记消失；切槽 2→1 重新持弓可恢复 preview。
- **但**重新持弓后截图 `07-repreview.png` 再次出现大量红棕色方块渲染异常（像素统计棕色区域约 39856 px，正常场景约 459 px），该异常仍复现 → 按检查项如实 FAIL。

## 环境/构建
- 严格仅隔离桌面 `mcp-niri_cua_isolated`；清理残留；不提交；无 FRAMES/FIXTURE/GUI。
- 使用指定修复 jar `/tmp/nocturne-arrow-traj/forge-game/mods/nocturne-probe.jar` → `/tmp/p12-rem4-arrow/game/mods/nocturne-probe.jar`（mtime 置未来防重建；未自行重建），**444494 B**，sha256 `8c4157c8b1dd5e99cd835ea82c071ca823539bbb76d5dda7e3d1f884d8f366cf`（核实匹配）。
- 独立 game/state/存档副本（`新的世界`）；`probe/forge189/run.sh --product` + `NOCTURNE_SOFTWARE_GL=1`；进入世界后 creative、先 tp 再铺 y150 地板，survival+resistance，tp `(0.5,151,0.5) yaw0`；目标墙 `(0,151,8)`、`(0,152,8)` stone。

## 操作/关键日志/截图
- `/clear nocturnetest`；`/give nocturnetest bow 1`、`/give nocturnetest arrow 5`（聊天确认）；按 `1` 选弓槽；`worldTraj=true`。
- 初始 preview（`01-preview.png`）：
  - 日志 `[20:19:52] [Nocturne] traj preview kind=ARROW axis=Z ticks=2 x=0.5000 y=152.4182 z=8.0000`
  - 画面命中墙中心见青色终点框（像素统计 64 个青色标记点），无红棕色异常（棕色区域 473 px 为正常 HUD/树等）。
- 发射：xdotool 物理右键 `mousedown 3` 保持 1.25s → `mouseup 3`；热键栏箭数 **5→4**（`03-after-2s.png`/`06-after-8s.png`）。
- 清除日志（`forge-client.log` 20:19:54）：
  - **`[Nocturne] traj preview cleared (projectile ended)`**（仅 1 条，20:19:54）。
- 2s/8s 追踪后截图：
  - `03-after-2s.png`、`06-after-8s.png`：命中墙中心青色标记像素 **0**（终点框消失）；棕色异常像素 459（正常）；无残留终点框；`06` 时箭已不在飞行路径，墙完好。
- 重新持弓恢复 preview：按 `2`（箭槽）→ `1`（弓槽），20:20:03 日志再次出现 `[Nocturne] traj preview kind=ARROW axis=Z ticks=2 x=0.5000 y=152.4182 z=8.0000`，`07-repreview.png` 青色终点框恢复（64 px）。
  - **但 `07-repreview.png` 同时出现大量红棕色方块异常（棕色像素 39856 px，远高于正常 459）**，与旧版异常现象一致；即红棕色方块渲染异常在重新持弓 preview 路径仍复现。
- 异常：`confirm-mismatch`/`write_rejected`/`fault` 0；`FATAL` 0、`Exception` 0、`world render unavailable` 0、无 `frames.jsonl`。

## 清理/未覆盖
- `forge-client.log`/`game.log`/`request`/`ack`/`runtime`/`latency.jsonl`/`launch.json` 及 `01`–`07` 截图已保存；游戏与隔离桌面已停止，无残留；未提交。
- 未覆盖：仅单箭单目标墙；未测箭落地/自然 despawn/水面/生物命中；未定位红棕色方块异常在重新 preview 复现的根因（仅记录截图/像素统计）；未测多次连续发射/其他槽位切换顺序。

## 证据
`evidence/p12-remaining4-2026-12-31/arrow-fix/`：
`summary.md`、`forge-client.log`、`game.log`、`request`、`ack`、`runtime`、`latency.jsonl`、`launch.json`、`01-preview.png`、`02-after-1s.png`、`03-after-2s.png`、`04-after-4s.png`、`05-after-6s.png`、`06-after-8s.png`、`07-repreview.png`。
