# Forge 1.8.9 H04 F8 HUD 编辑器真机复测（2026-12-27）

## 结论：PASS
- 自定义 `hud-keybinds.conf` 格式有效，`editor F8` 生效：启动日志 `hud editor key=F8 code=66`，HUD Keybinds 显示 `HUD editor F8`、`Menu RSHIFT`、`Language F9`（`01-world-f8-keybind.png`）。
- 按 F8 打开编辑器（`hud editor open`），拖动并缩放 Keybinds 面板后保存：日志 `hud saved /tmp/hud-editor-f8/state/hud.conf`、`hud editor saved`；`hud.conf` 中 keybinds 由 `72 92 96 54` 变为 `72 92 128 80`（`A-hud.conf`）。
- 退出重启同一 state/game 进入世界：日志 `hud layout loaded /tmp/hud-editor-f8/state/hud.conf`，F8 再次打开编辑器（`hud editor open`），Esc 取消（`hud editor cancelled`）；布局保持（`05-restart-persisted.png`、`06-restart-f8-open.png`）。
- 回退测试：写入 `bind editor HUD editor none` 后重启，F8 不再打开（`hud editor open` 计数保持 0），F7 打开（计数变为 1，`08-fallback-f7-open.png`）；已恢复 `editor F8` 配置（`A-restored-hud-keybinds.conf`）。

## 配置格式与文档核对
- `KeybindHud` 格式：首行 `nocturne-keybinds 1`，后续 `bind <action> <label> <key>`；`none` 映射空键，`keyFor(action,fallback)` 回退默认。
- 写入文件（保留默认 menu/language）：
  ```
  nocturne-keybinds 1
  bind menu Menu RSHIFT
  bind editor HUD editor F8
  bind language Language F9
  ```
- `HudOverlay` 当前实现：构造时 `loadKeybinds()` -> `ensureDefaultKeybinds()`（缺失 menu/editor/language 补默认）-> `refreshEditorKey()`（`keyFor("editor","F7")`，无效回退 F7）；`handleKeys` 用 `pressed(editorKeyCode)` 打开/保存，Esc 取消，Ctrl+S 保存，鼠标左键拖动/右下角手柄缩放。P09 report.md 与 `evidence/hud-align-2026-12-25/C-summary.md` 已核对；此前 C 记录的“F7 硬编码”在当前代码中已改为读取 keybinds（实测 F8/F7 回退均通过）。

## 操作与证据
- 环境：严格仅隔离桌面 `mcp-niri_cua_isolated`（XWayland :3）；`NOCTURNE_SOFTWARE_GL=1 ./client.sh --overlay`（GUI 已启动，`gui.log` 0 字节）；临时 state `/tmp/hud-editor-f8/state`、临时 game `/tmp/hud-editor-f8/game`（复制 1.8.9 存档为 `Reference`）；未设 `NOCTURNE_FRAMES`/`NOCTURNE_FIXTURE`。
- 操作：F8 打开编辑器（需保持约 180ms，LWJGL 轮询按键；瞬间 xdotool key 未触发）→ 鼠标拖动 Keybinds 面板（约 180,250 -> 300,330）→ 右下角手柄缩放（约 512,465 -> 610,540）→ F8 保存关闭。
- 关键日志（`forge-client.log` / `A-game-fallback.log`）：
  - `[14:11:21] hud editor key=F8 code=66`
  - `[14:12:32] hud editor open`；`[14:12:44] hud saved .../hud.conf`；`[14:12:44] hud editor saved`
  - `[14:13:11] hud saved .../hud.conf`（最终 keybinds `72 92 128 80`）
  - 重启：`hud layout loaded /tmp/hud-editor-f8/state/hud.conf`、`hud editor open`、`hud editor cancelled`
  - 回退：F8 后 open 计数 0；F7 后 open 计数 1，随后 cancelled。
- 截图：`01-world-f8-keybind.png`、`02-editor-open.png`、`03-editor-dragged-resized.png`、`03b/03c-editor-resized.png`、`04-saved.png`、`05-restart-persisted.png`、`06-restart-f8-open.png`、`07-fallback-world.png`、`08-fallback-f7-open.png`。
- 保存文件：`A-hud.conf`、`A-hud-keybinds.conf`、`A-restored-hud-keybinds.conf`、`A-request`、`A-ack`、`A-runtime`、`A-gui.log`、`A-overlay-key`。
- 未设 FRAMES，无 `frames.jsonl`；未提交 git；结束时关闭游戏/GUI 并停止隔离桌面。

## 未覆盖/说明
- 仅验证 Keybinds 面板的拖动与手柄缩放；未逐项验证其他 6 个组件、`G/R/[/]`/方向键/Ctrl+S 快捷键。
- 回退仅测 `editor none`（未测缺失 editor 行）；恢复 F8 配置后未再重启验证。
- GUI overlay 交互未测（仅以 `--overlay` 启动）；Forge 离线环境既有资源/音频告警未逐条清理。
