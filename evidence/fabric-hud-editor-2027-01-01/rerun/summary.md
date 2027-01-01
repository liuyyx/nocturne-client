# Fabric 1.21.1 共享 HUD 编辑器复测（2027-01-01，HEAD c6e4539b + 未提交 HUD 编辑器回调修复）

## 结论：PASS
- F7 打开（`hud editor open`）、真实鼠标拖动可见 Inventory HUD 生效（`hud.conf` 位置 8,104 → 132,112 → 140,112，截图可见移动）；方向键/G/R/层序、Ctrl+S、**单次 Esc 直接取消且不打开 Game Menu**、关闭后鼠标捕获恢复且不暂停、重启后保存布局持久化并 F7 可再次打开，全部通过。
- 发现并说明一个工具差异：`desk-input` Wayland 虚拟指针的点击可选中间组件（点击 (250,450)+G 日志 `inventory_hud=false/true`），但其 `move` 未触发 GLFW 光标回调；使用 `xdotool mousemove`/XTest 指针执行真实拖动后坐标正确变化。属于测试输入路径差异，非产品失败。

## 构建/环境
- 当前工作树重建 jar：`/tmp/fix-fabric-cache/1.21.1/probe.jar`，**306071 B**，sha256 `9e2a0bdd9d59c59009f4248a9df19456e3eb44f27b9de44434d5949decf82b18`；`unzip -Z1` 确认含 `nocturne/HudEditorInput.class`、`nocturne/ProjectileLifecycle.class`、`nocturne/HudBindings.class`。
- 严格仅隔离桌面；先清理残留；临时 gameDir `/tmp/hud-rerun/work`（复制 `New World` 存档）+ 空临时 state `/tmp/hud-rerun/state`；无 FRAMES/FIXTURE/legacy flags；Java 21 KnotClient；`launch.log`/`relaunch.log`。
- 进入世界后用原版聊天（`h.chat`）执行并成功：`/gamemode creative`（日志 09:36:50 `Set own game mode to Creative Mode`）、`/difficulty peaceful`（09:36:51 `The difficulty has been set to Peaceful`），全程未被 Slime 击杀、无死亡画面。
- 初始状态：进入世界时 state 无 `hud.conf`；日志 `hud editor key=F7 code=296`、`hud layout loaded defaults`；默认 viewport **416x248**，默认项 `target_hud 8 8 116 30`、`array_list 308 8 100 68`、`keybinds 8 44 96 54`、`keystrokes 336 182 72 58`、`potion_hud 138 8 140 42`、`notifications 133 54 150 66`、`inventory_hud 8 104 140 64`。物理屏幕映射约 `screen=(16+3*logical_x, 44+3*logical_y)`。

## 实测结果
1. **F7 打开/鼠标释放**：
   - 09:36:52 `[Nocturne] hud editor open`；`c01-editor-open.png` 显示全部编辑框与底部提示栏。
   - 编辑期间拖动指针视角不旋转（光标释放）；`desk-input` 点击可见 Inventory (250,450) 后按 G 日志 `hud toggle inventory_hud=false/true`（09:37:24），确认点击命中 `inventory_hud`。
2. **真实鼠标拖动可见 Inventory HUD**：
   - 使用 XTest 指针物理坐标 **(250,450)→(650,475)** 按住左键分段移动松开；截图 `c03-xdotool-drag.png` 显示 Inventory 面板移到屏幕中部；Ctrl+S 日志 09:37:26 `hud saved /tmp/hud-rerun/state/hud.conf`，`hud.conf` 中 `inventory_hud 8 104 → 132 112 140 64`。
   - 之后完整复测保存路径：F7 打开、拖动物理 **(250,450)→(650,475)**；F7 保存关闭 09:38:23 日志 `hud saved ...` + `hud editor saved`；`hud.conf` 为 **`inventory_hud 140 112 140 64 1 z7`**；`c10-f7-saved-closed.png` 可见 Inventory 在逻辑 (140,112)（屏幕约 x=436..856, y=380..572）且编辑器已关闭。
   - `desk-input` 移动路径在 09:36:53 未产生位移（`hud.conf inventory_hud 8 104`，`c02-after-drag.png` 未动）；换用 XTest `xdotool mousemove` 后成功，记录为输入工具差异。
3. **方向键/G/层序/R/Ctrl+S**：
   - 选中 inventory_hud 后按 Right、Down：`132 112 → 136 116`；`G` 日志 `hud toggle inventory_hud=false` / `=true`（09:37:43）；`bracketleft`（`[`）降层序后 Ctrl+S（09:37:44 `hud saved`）：`inventory_hud 136 116 140 64 1 1` 且 `target_hud` 等 z 依次后移为 2..7，证明层序修改落盘。
   - `R` 按下日志 09:37:45 `hud layout reset`；`c04-after-reset.png` 显示布局回到默认。
   - `]` 未单独保存验证（`[` 降层序与保存已验证；R 重开后 z 恢复默认）。
4. **单次 Esc 取消（不打开 Game Menu）**：
   - 在 R 重置后（相对本会话打开时快照有未保存改动）按 **一次 Esc**：日志 09:37:45 `[Nocturne] hud editor cancelled`；`c05-esc-cancel.png` 显示游戏世界、编辑器框/提示条消失、**无 Game Menu/暂停菜单**；布局恢复到本次 F7 打开时快照（Inventory 回到默认 8,104）。注意：取消恢复的是打开编辑器时快照，会撤销本会话内 Ctrl+S 的拖动（磁盘 `hud.conf` 当时仍为 136,116，直到后续 F7 重开并再次保存才覆盖，符合本次设计/测试观察）。
   - 重启后复测单次 Esc：F7 打开（09:39:24）→ 一次 Esc（09:39:25 `hud editor cancelled`），`c14-esc-cancelled.png` 显示世界无暂停菜单、Inventory 保持持久化的移动位置。
5. **F7 保存关闭/鼠标捕获恢复/游戏不暂停**：
   - F7 打开后再次 F7：09:37:47 日志 `hud saved ...`、`hud editor saved`；`c07-f7-saved-closed.png` 世界无暂停菜单、编辑器关闭。
   - 取消/关闭后 `xdotool mousemove 640,400 → 900,420`，`c15-camera-restored.png` 视角明显下转/移动，确认鼠标捕获恢复且游戏未暂停。
6. **保存退出/重启持久化/F7 再次打开**：
   - 09:38:23 保存移动布局（inventory_hud 140,112）；Esc → Game Menu（`c11` 前），点击 Save and Quit to Title（`c11-title.png` 回到标题），日志 `ThreadedAnvilChunkStorage: All dimensions are saved`。
   - 重启同一临时 gameDir/state：`relaunch.log` 09:39:18 `[Nocturne] hud layout loaded /tmp/hud-rerun/state/hud.conf`（加载持久化文件）；`c12-rejoin.png` 显示 Inventory 在移动后位置 (140,112)；
   - F7 再次打开：09:39:24 `[Nocturne] hud editor open`，`c13-f7-reopen.png` 显示编辑框；随后单次 Esc 取消（见上）正常。
   - `hud.conf` 重启后仍为 `inventory_hud 140 112 140 64 1 7`，其余默认项不变。
7. **异常/清理**：
   - `launch.log` `FATAL` 0、`Exception` 18（离线认证/资源既有环境告警）、`world render unavailable` 0、无 `frames.jsonl`；`relaunch.log` `FATAL` 0、`Exception` 16、render 0、无 `frames.jsonl`；无 confirm-mismatch/write_rejected/hud save failed。
   - 游戏/GUI/隔离桌面已停止，无残留；未提交/推送；未改源码。

## 未覆盖/说明
- 仅用 XTest 指针完成拖动（`desk-input` 的 Wayland 虚拟指针仅点击/选中生效、move 未送入 GLFW 回调）；未在宿主真实物理鼠标上验证（按规则不操作宿主桌面）。
- 未测缩放边缘手柄 resize、右键拖动、`]` 升层序单独保存、触控板/高 DPI；仅 1 次重启复测。
- Esc 取消语义已确认恢复到打开编辑器时快照（非最后一次 Ctrl+S），不是 FAIL 但需产品预期一致；F7 关闭为保存并提交。

## 证据
`evidence/fabric-hud-editor-2027-01-01/rerun/`：
`summary.md`、`launch.log`、`relaunch.log`、`launch.json`、`relaunch.json`、`hud.conf`、`c01-editor-open.png`、`c02-after-drag.png`、`c03-xdotool-drag.png`、`c04-after-reset.png`、`c05-esc-cancel.png`、`c06-f7-reopen.png`、`c07-f7-saved-closed.png`、`c08-pause.png`、`c08b-title.png`、`c09-drag-saved.png`、`c10-f7-saved-closed.png`、`c11-title.png`、`c12-rejoin.png`、`c13-f7-reopen.png`、`c14-esc-cancelled.png`、`c15-camera-restored.png`。
