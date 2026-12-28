# Forge 1.8.9 HUD 编辑器最终证据汇总（2026-12-28）

## 最终结论：PASS（含 clean-jar 缩放）
- **编辑器打开/键位**：默认 F7 可打开编辑器（日志 `hud editor open`、`01-editor-baseline.png`）；将 `hud-keybinds.conf` 改为 `bind editor HUD editor F8` 后重启，日志 `hud editor key=F8 code=66`，F7 不打开、F8 打开（`07-f8-editor-open.png`），保存后键位保留 F8，Esc `hud editor cancelled`；`hud-keybinds.conf` 保留在证据中。
- **编辑操作**：`G` 切换选中项（`hud toggle ...`）、`R` 重置（`hud layout reset`）、方向键微调、`[`/`]` 改变层序（实测 `inventory_hud` z `7→1→7`，`hud.conf` 行序与截图 `03-layer.png`/`05-lower-layer.png`/`06-raise-layer.png` 一致）；`Ctrl+S` 保存（`hud saved /tmp/.../hud.conf`）。
- **鼠标拖动**：`inventory_hud` 从 `8 104 140 64` 拖至 `52 136 140 64`（Δx=+44、Δy=+32，snap 4；点击时抬升至 z=7；`03-after-inv-drag.png`）；拖动需使用隔离桌面 xdotool 按住→分步移动→释放。
- **clean jar 缩放（最终成功证据）**：`/tmp/nocturne-r3-hud-final/forge-game/mods/nocturne-probe.jar`，323932 B，2026-12-28 22:03，sha256 `002b0a12134b316d78e116528f0c958063fc648746d305ba748eb31b608ec3c7`，jar 无 `hud debug`/`NOCTURNE_HUD_DEBUG` 引用、运行显式 unset；F8 打开编辑器并点选 inventory 内部 `(300,520)` 后，用已验证坐标 xdotool 拖动 `(559,587)` down（0.4s）→ `(585,605)` → `(599,619)` up，`hud.conf` 由 `52 136 140 64 1 7` → **`52 136 152 76 1 7`**（Δ+12/+12，snap 4）。
  - **坐标说明**：此前 resize FAIL 是 xdotool 实际落点相对预期 root 坐标偏移（调试日志显示 `mousemove 575 628` 实际 `raw=575,114 mx=191 my=209` 命中 `null`）；按窗口内容原点/偏移修正为 `(559,587)→(599,619)` 后命中缩放 handle 并成功；不是产品缺陷。
- **保存/离世重进**：Esc→Save and Quit 后 ack `not-ready`（无 active）、日志 `hud left world: cleared target/inventory`/`world left; cleared world features`；重进同存档 `hud.conf` 与布局保持（`06-reenter-persist.png`、`03-rejoin.png`；重启加载日志 `hud layout loaded /tmp/.../hud.conf`）。
- **无异常**：无 `FATAL`、`Exception`、`world render unavailable`；无 `frames.jsonl`。
- 严格仅隔离桌面 `mcp-niri_cua_isolated`；未提交、未改源码；临时 state 配置已清理；游戏/GUI/隔离桌面已停止无残留。

## 证据目录
`evidence/r3-hud-editor-2026-12-28/`：
- `summary.md`（本文件）
- `forge/` — 编辑器主流程（F7/F8、编辑/层序/保存/重进、键位 F8）；`hud.conf`、`hud-keybinds.conf`、日志与截图。**注：其中早期 resize FAIL 截图（`04-after-resize.png`、`02-after-resize.png` 等）仅记录旧坐标失败现象，已被 `forge-resize-clean/` 的修正坐标结果取代。**
- `forge-resize-clean/` — clean jar 缩放最终证据（PASS）：`summary.md`、`forge-client.log`、`game.log`、`hud.conf`、`hud-keybinds.conf`、`ack`/`request`/`runtime`、`launch-clean.json`、`01-before-resize.png`、`02-after-resize.png`、`03-rejoin.png`。

已删除被替代的中间失败/调试目录：`forge-resize/`、`forge-debug/`。

## 未覆盖
- 未测多组件同时缩放/极端分辨率；未测鼠标拖动缩放其他组件；`[`/`]` 仅在 inventory/target 层序验证。
