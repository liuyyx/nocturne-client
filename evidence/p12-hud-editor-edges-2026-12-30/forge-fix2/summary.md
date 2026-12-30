# P12.3 HUD 编辑器缩放精确坐标重测 - Forge 1.8.9（2026-12-30，forge-fix2）

## 结论:PASS
- 坐标根因确认：`handleProductEditorMouse` 使用 `mx = Mouse.getX()*scaledW/DisplayW`、`my = scaledH-1-Mouse.getY()*scaledH/DisplayH`；viewport 416×248、窗口 1248×744（scale 3）时，屏幕顶坐标 ≈ `my*3 + ~2`（不是 `my*3+40`）。按精确 handle 点按住 0.35s + 3 步移动重测，ArrayList 由 100×68 → **112×80**，Keybinds 由 96×54 → **108×68**（预期 108×66，snap4 对齐 68）；Ctrl+S 保存、重新打开及重启游戏后均保留。

## 环境/构建
- 严格仅隔离桌面 `mcp-niri_cua_isolated`；清理残留；不提交；无 FRAMES/FIXTURE/GUI。
- `/tmp/nocturne-r4-fix/forge189-probe.jar` → `/tmp/p12-hud-fix2/game/mods/nocturne-probe.jar`（mtime 置未来防重建），**442660 B**，sha256 `41d4a5de02b98fa13252b3f926c4772f88103f9f94b76dacb49cf34fa7b51ae1`（核实匹配）。
- 独立 game/state/存档副本（`/tmp/p12-ender-forge/game/saves/Reference`）；基线 `hud.conf` 复制自旧 FAIL 最终布局：viewport 416×248；array `288,24,100,68`；keybinds `36,68,96,54`；inventory `68,144,140,64`；z 顺序 array 6/keybinds 7。启动日志 `hud layout loaded /tmp/p12-hud-fix2/state/hud.conf`。
- 进入世界后立即 `/gamemode creative` + `/fill -2 120 -3 2 120 1 stone` + tp `(0.5,121,0.5)` + survival/resistance（避免旧存档边缘坠落），`00-safe.png`；request 开启 HUD 7 组件。

## 精确坐标缩放操作（xdotool：按下保持 0.35s，3 步每步 140ms，释放）
- **ArrayList**：基线 `288,24,100,68`；按审查公式精确 handle 点 **(1152,266)**（my≈88/mx≈384，位于 x+w-8..x+w-1 / y+h-8..y+h-1）按下保持 0.35s → 3 步移动到 **(1188,302)** → 释放；Ctrl+S（持续 Control_L 0.2s + s 0.3s）：
  - 日志 `[21:43:xx] [Nocturne] hud saved /tmp/p12-hud-fix2/state/hud.conf`
  - `hud.conf`：`item array_list 288 24 112 80 1 7`（**112×80**，符合预期；z=7 因选中 raise）
  - 截图 `01-array-resized.png`：ArrayList 面板明显加宽加高。
- **Keybinds**：基线 `36,68,96,54`；精确 handle 点 **(384,356)**（my≈118/mx≈128）按下保持 0.35s → 3 步移动到 **(420,392)** → 释放；Ctrl+S：
  - 日志 `hud saved /tmp/p12-hud-fix2/state/hud.conf`
  - `hud.conf`：`item keybinds 36 68 108 68 1 7`（**108×68**，宽度 108 符合预期，高度 66 经 snap4 对齐为 68；审查允许 snap4 对应变化）
  - 截图 `02-keybinds-resized.png`：Keybinds 面板加宽加高，绿色角标在右下 handle。
- 保存后文件（备份 `hud.conf.bak`/`hud-keybinds.conf.bak`）：
  ```
  nocturne-hud 1
  viewport 416 248
  item target_hud 8 8 116 30 1 1
  item keystrokes 336 182 72 58 1 2
  item potion_hud 138 8 140 42 1 3
  item notifications 133 54 150 66 1 4
  item inventory_hud 68 144 140 64 1 5
  item array_list 288 24 112 80 1 6
  item keybinds 36 68 108 68 1 7
  ```

## 保存保留验证
- F7 退出编辑器（21:43:17 `hud editor saved`）后 **F7 重新打开**（`03-reopen.png`，日志 `hud editor open`）：ArrayList/Keybinds 仍为放大后的 112×80 / 108×68。
- 停止游戏后使用同一 gameDir/state **重启**并重新进入世界（21:44:12 logged in；`relaunch.log` 日志 `hud layout loaded /tmp/p12-hud-fix2/state/hud.conf`）；F7 打开（`04-restarted.png`）：面板尺寸/坐标保持 112×80 / 108×68，层序 array z6/keybinds z7 保留。
- 保留旧结论：拖动/方向键/G/R/层序/Ctrl+S/Esc 取消见旧 `../forge/summary.md`；旧 `forge/` 与 `forge-fix/` 目录未覆盖。

## 日志/异常/清理/未覆盖
- `forge-client.log` 与 `relaunch.log`：`FATAL` 0、`Exception` 0、`world render unavailable` 0、无 `frames.jsonl`；无 confirm-mismatch/write_rejected/fault；无旧双路径。
- `forge-client.log`/`relaunch.log`/`game.log`/`request`/`ack`/`runtime`/`latency.jsonl`/`launch.json`/`relaunch.json`/`hud.conf`/`hud.conf.bak`/`hud-keybinds.conf`/`hud-keybinds.conf.bak` 及 `00`–`04` 截图已保存；已停止游戏/隔离桌面，无残留；未提交。
- 未覆盖/说明：Keybinds 高度为 snap4 后的 108×68（非精确 66）；仅重测 ArrayList/Keybinds 缩放与保存重载；未重测其他组件/按键（沿用旧目录）；本轮测试世界玩家位置由 creative 平台保证安全。

## 证据
`evidence/p12-hud-editor-edges-2026-12-30/forge-fix2/`：
`summary.md`、`forge-client.log`、`relaunch.log`、`game.log`、`request`、`ack`、`runtime`、`latency.jsonl`、`launch.json`、`relaunch.json`、`hud.conf`、`hud.conf.bak`、`hud-keybinds.conf`、`hud-keybinds.conf.bak`、`00-safe.png`、`01-array-resized.png`、`02-keybinds-resized.png`、`03-reopen.png`、`04-restarted.png`。
