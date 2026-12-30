# P12.3 HUD 编辑器其余组件/按键真机 - Forge 1.8.9（2026-12-30）

## 结论:FAIL（右下角缩放未生效；其余操作 PASS）
- **PASS**：F7 打开/关闭编辑器；ArrayList 真实鼠标拖动、方向键微调、`G` 切换显示/隐藏、`R` 重置、`[`/`]` 层序、Ctrl+S 保存、Esc 取消不写盘；Keybinds 真实鼠标拖动并保存；`hud.conf`/`hud-keybinds.conf` 生成与备份；无异常/FATAL/frames。
- **FAIL**：ArrayList 与 Keybinds 多次在右下角区域按下拖动（已选中显示绿色角标），但 **w/h 未变化**（array 始终 100×68，keybinds 始终 96×54）；未实现“右下角缩放保存”。原因未定位（可能为角落坐标/按住拖动事件在隔离桌面未按预期传递；无产品异常日志）。

## 环境/构建
- 严格仅隔离桌面 `mcp-niri_cua_isolated`；清理残留；不提交；无 FRAMES/FIXTURE/GUI。
- `/tmp/nocturne-r4-fix/forge189-probe.jar` → `/tmp/p12-hud-ed/game/mods/nocturne-probe.jar`（mtime 置未来防重建），**442660 B**，sha256 `41d4a5de02b98fa13252b3f926c4772f88103f9f94b76dacb49cf34fa7b51ae1`（核实匹配）。
- 独立 game/state/存档副本；`probe/forge189/run.sh --product` + `NOCTURNE_SOFTWARE_GL=1`；进入世界后 request 开启 HUD 7 组件（`hudTarget/hudArrayList/hudKeybinds/hudKeystrokes/hudPotions/hudNotifications/hudInventory=true`），其余 names/worldEsp/模块 false。
- 初始 state 无 `hud.conf`/`hud-keybinds.conf`（备份记录：初始均不存在；首次保存后复制 `.bak`）；`hud layout loaded defaults`，viewport **416×248**。

## 默认坐标（hud.conf 模型）
- target_hud 8,8,116,30 z1；array_list **308,8,100,68 z2**；keybinds **8,44,96,54 z3**；keystrokes 336,182,72,58 z4；potion_hud 138,8,140,42 z5；notifications 133,54,150,66 z6；inventory_hud 8,104,140,64 z7。

## 操作/按键效果与证据
- **F7 打开**（`01-editor-open.png`）：日志 `[Nocturne] hud editor open`；底部提示 `F7 save Esc cancel R reset G toggle [ ] layer arrows nudge drag/resize selected=...`。
- **选择 ArrayList**：点击右上 ArrayList 面板中心 (1090,160) → `02-arraylist-selected.png`，绿色角标位于 ArrayList 右下角。
- **鼠标拖动**：xdotool 拖动 (1090,160)→(1000,200)（`03b-drag-xdotool.png`），ArrayList 从默认 (308,8) 移至 **288,24**；Keybinds 拖动 (180,250)→(260,320)，从 (8,44) 移至 **36,68**（`16-mdrag-keybinds.png` 显示 Keybinds 选中角标）。
- **方向键微调**：ArrayList 选中后 Right×2（+8 逻辑 x，与拖动合计 x=288）；Keybinds Left/Up 各一次（拖动 +32,+28 后微调 -4,-4 → 最终 36,68）。
- **G 切换**：`hud toggle array_list=false`（21:24:16）→ 再次 G `=true`（21:24:17）；最终保存 enabled=1。
- **R 重置**：`hud layout reset`（21:24:18，`05-reset.png` 面板回默认位置/大小）。
- **`[`/`]` 层序**：ArrayList 按 `[` 降至最低 z，点击选择/`]` 会 raise；最终 `hud.conf` 顺序 `target z1 / keystrokes z2 / potion z3 / notifications z4 / inventory z5 / array z6 / keybinds z7`（保存了层序变化，非默认顺序）。
- **Esc 取消**：编辑中拖动 ArrayList 后按 Esc → `hud editor cancelled`（21:24:19 / 21:27:06），`hud.conf` 不存在/内容与取消前一致（`before==after True`，`06-cancel.png`/`11-after-cancel.png`），确认不写盘。
- **Ctrl+S 保存**：需持续按住 Control_L 再按 s（快速 chord 未被游戏 tick 捕获）；21:29:13 日志 `hud saved /tmp/p12-hud-ed/state/hud.conf`，`hud.conf` 与 `hud-keybinds.conf` 写入并备份 `.bak`。
- **右下角缩放（FAIL）**：对 ArrayList 右下角尝试 (1170,307)/(1160,300)/(1172,290) 等多点拖动、对 Keybinds 右下角尝试 (406,400)/(405,398)/(395,385) 拖动；均仅选中/提升层序（`13/14/16/17` 截图绿色角标在选中面板右下角），但 `w/h` 始终未变（100×68 / 96×54）；`hud.conf` 无宽度/高度变化。
- **最终保存布局（`hud.conf`）**：viewport 416×248；target 8,8,116,30 z1；keystrokes 336,182,72,58 z2；potion 138,8,140,42 z3；notifications 133,54,150,66 z4；inventory 68,144,140,64 z5（额外被拖动）；array_list **288,24,100,68 z6**；keybinds **36,68,96,54 z7**；全部 enabled=1。`hud-keybinds.conf`：`bind menu Menu RSHIFT`、`bind editor HUD editor F7`、`bind language Language F9`。
- **重新打开**：保存后 F7 退出再 F7 打开（同进程）确认编辑器显示已保存布局/层序（`hud editor open`，`13-array-resize-test.png` 等）；未重启游戏进程做磁盘冷重载（未覆盖）。

## 日志/异常/清理/未覆盖
- `FATAL` 0、`Exception` 0、`world render unavailable` 0、无 `frames.jsonl`；`confirm-mismatch`/`write_rejected`/`fault` 0；编辑器命令栏/日志无异常；无旧双路径。
- `forge-client.log`/`game.log`/`request`/`ack`/`runtime`/`latency.jsonl`/`launch.json`/`hud.conf`/`hud.conf.bak`/`hud-keybinds.conf`/`hud-keybinds.conf.bak` 已保存；已停止游戏/隔离桌面，无残留；未提交。
- 未覆盖/限制：右下角缩放未成功（核心 FAIL）；仅验证 ArrayList 与 Keybinds（未测 Keystrokes/Target/Inventory/Notifications 编辑器操作）；未做重启后磁盘重载（仅同进程重新打开+F7 exit 保存文件核对）；测试中部分拖动误命中 inventory_hud 导致其位置 68,144（记录在最终文件）；快捷键 Ctrl+S 需长按才能被 20 TPS 捕获。

## 证据
`evidence/p12-hud-editor-edges-2026-12-30/forge/`：
`summary.md`、`forge-client.log`、`game.log`、`request`、`ack`、`runtime`、`latency.jsonl`、`launch.json`、`hud.conf`、`hud.conf.bak`、`hud-keybinds.conf`、`hud-keybinds.conf.bak`、`01-editor-open.png`、`02-arraylist-selected.png`、`03b-drag-xdotool.png`、`04-edit-ops.png`、`05-reset.png`、`06-cancel.png`、`11-after-cancel.png`、`13-array-resize-test.png`、`14-resize-final.png`、`16-mdrag-keybinds.png`、`17-resize-corrected.png`。
