# R3 Forge HUD 编辑器真机验证（2026-12-28）

## 结论
- **F7 打开编辑器：PASS** — `hud editor open`，边框/提示栏显示（`01-editor-baseline.png`）。
- **鼠标拖动组件：PASS** — `inventory_hud` 由 `8 104 140 64 z6` 拖至 `52 136 140 64 z7`（Δx=+44, Δy=+32，点击抬升至最顶层）；`hud.conf` 保存后生效、截图 `03-after-inv-drag.png`。
- **右下角鼠标缩放：FAIL/未复现** — 多次在 `inventory_hud`（新右下角约 585,632）与 `target_hud` 右下角拖动，`hud.conf` 尺寸保持 `140 64` / `116 30` 未变（`04-after-resize.png`）；疑似编辑器拖动期间 `Mouse.getX/Y` 读取不到拖动位移或 handle 命中条件未触发，需开发定位（未见异常/崩溃）。
- **`[` / `]` 层序：本轮未直接复测** — 未在本轮再次按键；层序变化通过点击抬升记录：`inventory_hud z=7`（最上），`target_hud z=6`，`hud.conf` 行顺序一致（`05-lower-layer.png` 为早期截图，未包含本次按键）。
- **Ctrl+S 保存 + 退出重进：PASS** — 日志 `hud saved /tmp/r3hud/forge/state/hud.conf`；F7 关闭 `hud editor saved`；Esc→Save and Quit 后 ack `not-ready`、日志 `hud left world: cleared target/inventory`/`world left; cleared world features`；重进同存档配置保留、`06-reenter-persist.png` 显示 `inventory_hud` 在新位置；重启后日志 `hud layout loaded /tmp/r3hud/forge/state/hud.conf` 证明跨进程加载成功。
- **键位 F8：PASS** — `hud-keybinds.conf` 设 `bind editor HUD editor F8` 后重启：日志 `hud editor key=F8 code=66`；按 F7 无 `hud editor open`，按 F8 → `hud editor open`（`07-f8-editor-open.png`）；Ctrl+S 后 `hud-keybinds.conf` 仍保留 F8；Esc → `hud editor cancelled`。
- **无产品异常**：`FATAL` 0、`Exception` 0、`world render unavailable` 0；无 `frames.jsonl`。

## 方法/说明
- 严格仅隔离桌面 `mcp-niri_cua_isolated`（先 stop 清理；未提交/未改源码）；当前源码重建 Forge jar：323932B，21:16:37，sha `d454ca176651…`；临时 state `/tmp/r3hud/forge/state`（测试前清空，测试后删除 `hud.conf`/`hud-keybinds.conf`）、存档副本 `/tmp/r3hud/forge/game`；未设 FRAMES/FIXTURE。
- 鼠标输入：`desk-input`/`mcp-niri_cua_isolated drag` 在按住键期间未产生有效位移（层序未变）；改用隔离桌面 `xdotool mousemove/mousedown/mousemove/mouseup`（带 0.3–0.4s 间隔）成功拖动 `inventory_hud`。缩放用同方法多次尝试仍未改变尺寸；坐标换算已按 `Mouse.getX*416/1280`、`my=248-1-Mouse.getY*248/800` 核对（拖动起点能命中 item 并抬起层序，说明命中有效）。

## 关键文件/证据
`evidence/r3-hud-editor-2026-12-28/forge/`：
`summary.md`、`forge-client.log`、`forge-client-f8.log`、`game.log`、`hud.conf`（保存后：`inventory_hud 52 136 140 64 1 7`、`target_hud 8 8 116 30 1 6`）、`hud-keybinds.conf`（`bind editor HUD editor F8`）、`01-editor-baseline.png`、`02-after-drag.png`、`03-after-inv-drag.png`、`04-after-resize.png`、`05-lower-layer.png`、`05-pause.png`、`06-raise-layer.png`、`06-reenter-persist.png`、`07-f8-editor-open.png`、`ack`、`request`、`runtime`、`launch-ed.json`、`launch-f8.json`。

## 未覆盖/偏差
- 右下角缩放未成功（见 FAIL），未区分是 handle 命中区/坐标换算问题还是拖动位移读取问题（拖动命中 item 正常且抬起层序）。
- `[`/`]` 键本轮未复测（层序仅验证点击抬升与 `hud.conf` 行顺序）；Esc 取消在 F7 编辑器中未保存测试（F8 测试仅 Esc 取消并保留 keybind）。
- 未测窗口缩放/多分辨率下坐标持久化；临时 state 已按要求清理（证据副本保留）。
