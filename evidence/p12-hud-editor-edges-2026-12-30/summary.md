# P12.3 HUD 编辑器其余组件/按键真机 - 证据汇总（Forge 1.8.9，2026-12-30）

## 最终结论:PASS
- **编辑器交互（`forge/`）**：F7 打开/退出编辑器；真实鼠标拖动 ArrayList 与 Keybinds；方向键微调；`G` 切换显示/隐藏；`R` 重置默认；`[`/`]` 层序调整；`Ctrl+S` 保存（需持续按住 Control_L 再按 s 才能被游戏 tick 捕获）；Esc 取消不写盘（`hud.conf` 不变/不存在）；`hud.conf` 与 `hud-keybinds.conf` 生成并保留 `.bak`。
- **右下角缩放 + 保存重载（`forge-fix2/`）**：修正坐标后 ArrayList 由 100×68 → **112×80**；Keybinds 由 96×54 → **108×68**（预期 108×66，snap4 对齐 68，允许）；Ctrl+S 日志 `hud saved`；F7 重新打开及停止游戏后用同一 gameDir/state 重启，日志 `hud layout loaded /tmp/p12-hud-fix2/state/hud.conf`，尺寸/坐标/z 层序保留。
- **早期缩放 FAIL 说明**：`forge/` 中记录的“右下角缩放未生效”为**坐标偏移误用**（把屏幕坐标按 `my*3+40` 估算，点落在组件底边之外），非产品 bug；已由 `forge-fix2/` 按正确公式 PASS 取代，`forge/` 保留作历史记录。

## 坐标公式（根因定位）
- `handleProductEditorMouse`：`mx = Mouse.getX() * scaledW / DisplayW`，`my = scaledH - 1 - Mouse.getY() * scaledH / DisplayH`。
- viewport `416×248`、窗口 `1248×744`（scale 3）时，屏幕顶坐标 ≈ **`my*3 + ~2`**（不是 `my*3+40`）。
- 右下角 resize handle 判定：`mx >= x+w-8 && my >= y+h-8`（且 `mx < x+w`、`my < y+h`）。
- 实测坐标：ArrayList `x=288,y=24,w=100,h=68` → handle 右界 x=388（屏幕约 1164）、底界 y=92（屏幕约 278），使用 `(1152,266)`；Keybinds `36,68,96,54` → 右界 132（屏幕约 396）、底界 122（屏幕约 368），使用 `(384,356)`。

## 关键结果/配置
- 构建：`/tmp/nocturne-r4-fix/forge189-probe.jar`（**442660 B**，sha256 `41d4a5de02b98fa13252b3f926c4772f88103f9f94b76dacb49cf34fa7b51ae1`）；独立 state/存档副本；无 FRAMES/FIXTURE/GUI；严格仅隔离桌面。
- 基线 `hud.conf`：viewport 416×248；`array_list 288,24,100,68`、`keybinds 36,68,96,54`、`inventory_hud 68,144,140,64`；默认 target/keystrokes/potions/notifications。
- `forge-fix2` 缩放操作（xdotool：按下保持 0.35s，3 步每步 140ms，释放，Ctrl+S）：
  - ArrayList `(1152,266)` → `(1188,302)`：`array_list 288 24 112 80 1 7`（**112×80**，z=7 因选中 raise）；截图 `01-array-resized.png`。
  - Keybinds `(384,356)` → `(420,392)`：`keybinds 36 68 108 68 1 7`（**108×68**，snap4；预期 66 对齐 68）；截图 `02-keybinds-resized.png`。
  - 保存后最终 `hud.conf`：`target_hud 8 8 116 30 z1`、`keystrokes 336 182 72 58 z2`、`potion_hud 138 8 140 42 z3`、`notifications 133 54 150 66 z4`、`inventory_hud 68 144 140 64 z5`、`array_list 288 24 112 80 z6`、`keybinds 36 68 108 68 z7`；`hud-keybinds.conf` 含 menu/editor/language 绑定。
  - 重开/重启验证：`03-reopen.png`（F7 重新打开，尺寸保留）、`04-restarted.png`（重启重进，`hud layout loaded .../hud.conf`，尺寸/z 保留）。
- `forge/` 关键保留记录：拖动 ArrayList 308,8→288,24、Keybinds 8,44→36,68；方向键微调；`hud toggle array_list=false/true`；`hud layout reset`；Esc `hud editor cancelled` 且文件不变；早期 resize 尝试 w/h 未变（坐标偏移，已由 forge-fix2 解决）。

## 日志/清理/未覆盖
- `FATAL` 0、`Exception` 0、`world render unavailable` 0、无 `frames.jsonl`；无 confirm-mismatch/write_rejected/fault；无旧双路径。
- 已删除被取代的中间目录 `forge-fix/`；保留 `forge/`（交互/按键+早期 FAIL 记录）与 `forge-fix2/`（精确缩放/保存重载 PASS）；游戏与隔离桌面已停止，无残留；未提交；未改源码/P00。
- 未覆盖：仅 Forge 1.8.9；仅 ArrayList/Keybinds 缩放与保存重载；未测其他 HUD 组件（Keystrokes/Target/Inventory/Notifications）编辑器拖动缩放；未测 Fabric HUD 编辑器；Keybinds 高度因 snap4 为 68 非 66；未测多分辨率/窗口尺寸缩放。

## 证据目录
`evidence/p12-hud-editor-edges-2026-12-30/`：
- `summary.md`（本汇总）
- `forge/`：`summary.md`、`forge-client.log`、`game.log`、`hud.conf`、`hud.conf.bak`、`hud-keybinds.conf`、`hud-keybinds.conf.bak`、`request`/`ack`/`runtime`/`latency.jsonl`/`launch.json`、`00`–`17` 过程截图（含 `01-editor-open.png`、`02-arraylist-selected.png`、`03b-drag-xdotool.png`、`05-reset.png`、`06-cancel.png`、`13/14/16/17` 等）。
- `forge-fix2/`：`summary.md`、`forge-client.log`、`relaunch.log`、`game.log`、`hud.conf`、`hud.conf.bak`、`hud-keybinds.conf`、`hud-keybinds.conf.bak`、`request`/`ack`/`runtime`/`latency.jsonl`/`launch.json`/`relaunch.json`、`00-safe.png`、`01-array-resized.png`、`02-keybinds-resized.png`、`03-reopen.png`、`04-restarted.png`。
