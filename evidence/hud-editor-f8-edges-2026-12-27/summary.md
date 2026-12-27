# Forge 1.8.9 HUD 编辑器边界小项复测（2026-12-27）

## 结论
- **缺失 editor 行：PASS** — F8 不打开（`hud editor open` 计数 0），F7 打开（计数 1）；`hud editor open` / `cancelled` 日志与 `01-missing-f7-open.png`。
- **非法 editor 值 INVALID：PASS** — 启动日志 `hud editor key invalid=INVALID fallback=F7`；F8 不打开（计数 0），F7 打开（计数 1）；`02-invalid-f7-open.png`（HUD Keybinds 显示 `HUD editor INVALID`，实际回退 F7）。
- **非 Keybinds 组件操作/保存/取消：PASS** — Target HUD 拖动+缩放后从默认 `8 8 116 30` 变为 `40 28 140 44`；Ctrl+S 实际生效（`hud saved`），F7 保存关闭（`hud saved` + `hud editor saved`）；Esc 取消恢复（`hud editor cancelled`，取消时无 `hud.conf`）。
- **状态/清理：PASS** — 无 `frames.jsonl`、无 FATAL/Exception/加载失败；配置已恢复 `editor F8`。

## 源码核对
- `probe/forge189/HudOverlay.java`：
  - 构造：`loadKeybinds()` -> `ensureDefaultKeybinds()`（缺失 `menu`/`editor`/`language` 分别补 `overlayKeyLabel()`/`F7`/`F9`）-> `refreshEditorKey()`。
  - `refreshEditorKey()`：`keybinds.keyFor("editor", "F7")`（空/`none` 返回 fallback）；`Keyboard.getKeyIndex(KeybindHud.lwjglKeyName(key)) == KEY_NONE` 时 `editorKeyCode = KEY_F7` 并打印 `hud editor key invalid=<key> fallback=F7`。
  - `handleKeys()`：`pressed(editorKeyCode)` 切换打开/保存；`Esc` -> `layout.cancelEdit()` + `hud editor cancelled`；`R` 复位、`G` toggle、`[`/`]` 层序、方向键 4px 微调、`Ctrl+S` -> `saveLayout()`；鼠标左键拖动/右下角手柄缩放（`handleEditorMouse()`）。
- 说明：`Esc` 取消编辑器后会同时触发 1.8.9 原版暂停菜单（截图 `05-edited-resized.png` 初次尝试时出现），需点 `Back to Game` 恢复；非保存失败。

## 环境/流程
- 严格仅隔离桌面 `mcp-niri_cua_isolated`；先停止残留；不提交 git。
- Forge 1.8.9 `client.sh --overlay`（GUI 启动，`gui.log` 0 字节；`NOCTURNE_SOFTWARE_GL=1`）；临时 state `/tmp/hud-editor-f8-edges/state`、临时 game `/tmp/hud-editor-f8-edges/game`（1.8.9 存档副本 `Reference`）；未设 `NOCTURNE_FRAMES`/`NOCTURNE_FIXTURE`。
- 两次启动：
  1. `hud-keybinds.conf` 仅 `nocturne-keybinds 1` + `bind menu Menu RSHIFT` + `bind language Language F9`（缺失 editor）。
  2. `bind editor HUD editor INVALID`。

## 1. 缺失 editor 行
- 启动后进入世界，`hud layout loaded defaults`；无 `hud editor key` 日志（默认 token F7 未变化）。
- F8 保持 200ms：`hud editor open` 计数保持 0；F7 保持 200ms：计数变为 1，日志 `hud editor open`（15:03:42），截图 `01-missing-f7-open.png`；Esc -> `hud editor cancelled`（15:03:43）。

## 2. 非法值 INVALID
- 启动日志（15:04:06）：`[Nocturne] hud editor key invalid=INVALID fallback=F7`；`hud layout loaded defaults`。
- F8：`hud editor open` 计数 0；F7：计数 1；截图 `02-invalid-f7-open.png` 显示编辑器已打开、Keybinds 行显示 `HUD editor INVALID`（实际按键回退 F7）。

## 3. 非 Keybinds 组件操作（Target HUD）
- **Esc 取消**：F7 打开后拖动 Target HUD（约 200,110 -> 300,170），截图 `03-edited-before-cancel.png`；Esc -> 日志 `hud editor cancelled`；状态目录无 `hud.conf`（取消未落盘）；原版暂停菜单弹出，截图 `04-after-cancel.png`；点 Back to Game 返回。
- **拖动/缩放 + Ctrl+S**：重新 F7 打开（15:05:38）；拖动 Target HUD 并拖右下角手柄放大（约 475,205 -> 550,250），截图 `05-edited-resized.png`；按 Ctrl+S -> 15:05:40 日志 `hud saved /tmp/hud-editor-f8-edges/state/hud.conf`（编辑器仍保持打开）；再按 F7 -> 15:05:41 `hud saved .../hud.conf`、`hud editor saved`，截图 `06-saved.png`。
- 落盘 `edge-hud.conf`：`item target_hud 40 28 140 44 1 7`（默认 `8 8 116 30`），确认拖动+缩放生效；其他组件未变（array_list/keybinds/keystrokes/potion_hud/notifications/inventory_hud 保持默认）。

## 4. 恢复/日志/清理
- 已恢复 state `hud-keybinds.conf` 为 `editor F8`（`edge-restored-hud-keybinds.conf`）。
- 当前日志统计：`hud editor open` 2、`hud editor cancelled` 1、`hud editor saved` 1、`hud saved` 2、`hud editor key invalid=INVALID fallback=F7` 1、`hud keybinds load failed` 0、FATAL 0、Exception 0。
- 未设 FRAMES，无 `frames.jsonl`。
- 游戏/GUI 已关闭、隔离桌面已停止，无残留。

## 未覆盖/说明
- 仅操作 Target HUD；未逐一验证 `R`/`G`/`[`/`]`/方向键及鼠标其他组件。
- 未测试其他非法值（如空值/`none`）；本次覆盖“缺失行”和 `INVALID`。
- Esc 取消后附带原版暂停菜单为 1.8.9 实际行为，已记录；恢复 F8 配置后未再启动验证。
- GUI overlay 交互未测（仅随 `client.sh --overlay` 启动）。

## 证据
`evidence/hud-editor-f8-edges-2026-12-27/`：
`summary.md`、`forge-client.log`、`edge-game.log`、`edge-hud.conf`、`edge-hud-keybinds.conf`、`edge-restored-hud-keybinds.conf`、`01-missing-f7-open.png`、`02-invalid-f7-open.png`、`03-edited-before-cancel.png`、`04-after-cancel.png`、`05-edited-resized.png`、`06-saved.png`、`request`、`ack`、`runtime`、`gui.log`、`overlay-key`、`hold`。
