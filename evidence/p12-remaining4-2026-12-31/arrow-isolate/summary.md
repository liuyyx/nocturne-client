# P12.3 Forge 1.8.9 红棕色方块隔离诊断（2026-12-31）

## 结论:FAIL（红棕色异常仍可复现；已隔离为世界层/轨迹绘制导致，非 HUD 状态）
- A（HUD 全关 + `worldTraj=true`）初次 preview 即出现红棕色方块（棕色像素 **3597**；`hud-off-preview.png` 右上可见红棕色螺旋状方块）；2→1 重新 preview 恢复正常（466）。
- B（HUD 全开 + `worldTraj=false`）无红棕色异常（459；`traj-off-hud.png`）。
- 附加 C（HUD 全开 + `worldTraj=true`）：初次 preview 正常（466）；2→1 重新 preview 出现红棕色（**6092**；`hud-on-repreview.png`）。
- 因 A（HUD 全关）仍出现红棕色而 B（traj 关闭）无，且 HUD 开关两种状态下均可在 worldTraj preview/重预览复现，结论为**世界层/轨迹绘制状态导致**（preview 切换/重绘时异常），非 HUD 绘制状态单独导致；异常本身仍存在（诊断性 FAIL）。

## 环境/构建
- 严格仅隔离桌面 `mcp-niri_cua_isolated`；清理残留；不提交；无 FRAMES/FIXTURE/GUI。
- 现有修复 jar `/tmp/nocturne-arrow-traj/forge-game/mods/nocturne-probe.jar`（未重建）→ `/tmp/p12-rem4-iso/game/mods/`，**444494 B**，sha256 `8c4157c8b1dd5e99cd835ea82c071ca823539bbb76d5dda7e3d1f884d8f366cf`（核实匹配）。
- 独立 game/state/存档副本（`新的世界`）；`probe/forge189/run.sh --product` + `NOCTURNE_SOFTWARE_GL=1`；进入世界后 creative、tp y151、铺 y150 地板与 `(0,151/152,8)` 目标墙；survival+resistance；`/give bow 1`、`/give arrow 5`、选弓槽 1；names/worldEsp/killAura/scaffold/stealer/invManager 全 false。

## 步骤/像素统计（阈值：r>90,g<80,b<80，区域 x30–1250,y30–650）
- **A. HUD 全关（hudTarget/hudArrayList/hudKeybinds/hudKeystrokes/hudPotions/hudNotifications/hudInventory=false）+ worldTraj=true**：
  - 按 1 选弓：日志 `[Nocturne] traj preview kind=ARROW axis=Z ticks=2 x=0.5000 y=152.4182 z=8.0000`；`hud-off-preview.png` 棕色像素 **3597**（画面右上红棕色螺旋方块，青色终点框存在）。
  - 按 2（箭槽）日志 `traj preview cleared (no throwable held)` → 按 1 重新持弓日志 `traj preview kind=ARROW ...`；`hud-off-repreview.png` 棕色像素 **466**（正常，无红棕色）。
- **B. HUD 全开 + worldTraj=false**：
  - `traj-off-hud.png` 棕色像素 **459**（正常；HUD/世界无红棕色异常），日志 `world feature traj=false`。
- **C（附加对照）. HUD 全开 + worldTraj=true**：
  - 初次 preview（`hud-on-preview.png`）棕色 **466** 正常；2→1 重预览（`hud-on-repreview.png`）棕色 **6092**（红棕色异常复现）。
- 日志无 `confirm-mismatch`/`write_rejected`/`fault`；`FATAL` 0、`Exception` 0、`world render unavailable` 0、无 `frames.jsonl`。

## 未覆盖/清理
- 未定位具体绘制代码/状态变量（仅隔离到世界层 worldTraj preview/重预览）；未测试不同 FOV/分辨率/多次切换槽位；未在 HUD 部分组件开关组合下穷举；未重测发射后（本诊断只持弓/切槽 preview）。
- `forge-client.log`/`game.log`/`request`/`ack`/`runtime`/`latency.jsonl`/`launch.json` 及 `hud-off-preview.png`、`hud-off-repreview.png`、`traj-off-hud.png`、`hud-on-preview.png`、`hud-on-repreview.png` 已保存；游戏与隔离桌面已停止，无残留；未提交。

## 证据
`evidence/p12-remaining4-2026-12-31/arrow-isolate/`：
`summary.md`、`forge-client.log`、`game.log`、`request`、`ack`、`runtime`、`latency.jsonl`、`launch.json`、`hud-off-preview.png`、`hud-off-repreview.png`、`traj-off-hud.png`、`hud-on-preview.png`、`hud-on-repreview.png`。
