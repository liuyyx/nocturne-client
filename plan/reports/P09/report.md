# P09 · HUD 编辑器与七个组件（本机 Forge 1.8.9 范围 PASS）

范围：Linux Niri 1280×800、Forge 1.8.9 离线单人副本、GUI scale 1/2/3。纯布局与组件模型在 `probe/hud/`，Forge 宿主绘制/编辑器/生命周期在 `probe/forge189/HudOverlay.java`。所有现场证据由 `probe/forge189/run.sh --markers` 实际启动 Minecraft 窗口取得；未使用静态图片或预览替代。

- 构建/运行：`run.sh --markers` 用 Java 8 编译 `Probe`、`Settings`、`HudOverlay`、`hud/*`、`Markers`、`ReferenceProjection`、`FrameLog`、`CameraView` 并生成 `mods/probe.jar`；状态目录 `NOCTURNE_STATE`，场景 `NOCTURNE_HUD_SCENARIO=normal|boundary|disabled`，缩放 `PROBE_GUI_SCALE=1|2|3`。
- 纯逻辑检查：`java -ea -cp /tmp/hudtest-check:probe/hud nocturne.hud.HudTest` → `HudTest passed: 109 checks`（[hud-tests.log](hud-tests.log)）；源码/日志摘要见 [hud.sha256](hud.sha256)。

## 09.1 PASS · 编辑器、拖动/缩放/层叠/取消/复位与冷重启

编辑器实际操作（[09.1/](09.1/)）：
- `F7` 打开/保存关闭，`Esc` 取消并恢复快照，`R` 复位默认布局，`G` 停用/启用选中组件，`[`/`]` 降层/升层，方向键 4px 微调，鼠标拖动/右下角手柄缩放，`Ctrl+S` 保存。`G` 替代原始 `E`，避免与游戏背包键冲突；命令栏同步显示。
- 默认打开、四角拖动、缩放、降层/升层、取消：`01-editor-open.png`、`02-corner-tr.png`、`03-corner-br.png`、`04-corner-bl.png`、`05-corner-tl.png`、`06-resize.png`、`07-layer-lower.png`、`08-layer-raise.png`、`09-cancel-defaults.png`、`10-resumed.png`。取消后状态目录仍为空（无 `hud.conf`），日志出现 `hud editor cancelled`。
- 编辑后保存与冷重启：`11-corner-resize-editor.png`、`12-corner-saved.png`，落盘 [corner-hud.conf](09.1/corner-hud.conf)（target_hud `24 308 192 56`，viewport `624 372`）与 [corner-keybinds.conf](09.1/corner-keybinds.conf)。冷启动同缩放（scale 2）[13-restart-s2.png](09.1/13-restart-s2.png)、scale 1 [14-restart-s1.png](09.1/14-restart-s1.png)、更小逻辑视口 scale 3 [15-restart-s3-clamped.png](09.1/15-restart-s3-clamped.png)；日志 `hud layout loaded .../hud.conf`（[restart-s2.log](09.1/restart-s2.log)、[restart-s1.log](09.1/restart-s1.log)、[restart-s3.log](09.1/restart-s3.log)）。渲染直接使用持久化 x/y/w/h，保存后锚点偏差 0 逻辑像素；scale 3 下自动夹紧进视口，不永久移出屏幕。
- 复位/取消实测日志：[restart-s3.log](09.1/restart-s3.log) 记录 `hud editor open` → `hud layout reset` → `hud editor cancelled`；未覆盖已保存布局。适配层在 `HudOverlay`，布局模型 `HudLayout` 的 `beginEdit/cancelEdit/commitEdit/move/resize/raise/lower/ensure/clamp` 由 `HudTest` 覆盖（109 项含取消、网格吸附、四边夹紧、重启后边界内）。

## 2026-12-27 H04 F8 编辑器真机复测（PASS）

- `hud-keybinds.conf` 写入 `bind editor HUD editor F8`，启动日志 `hud editor key=F8 code=66`，Keybinds 面板显示 `HUD editor F8`；F8 打开编辑器，拖动/缩放 Keybinds 面板保存 `hud.conf`（`keybinds` `72 92 96 54`→`72 92 128 80`），退出重启布局保持；`bind editor HUD editor none` 重启后 F8 不打开、F7 回退打开；已恢复 `editor F8` 配置。
- 后续边界复测（见下）已覆盖缺失 editor 行、非法 `INVALID` 回退 F7、非 Keybinds 组件 Target HUD 拖动缩放/Ctrl+S/Esc 取消；仍保留 R/G/层序/方向键/其他非法值/其他组件未覆盖；GUI overlay 交互未测；首轮证据 `evidence/hud-editor-f8-2026-12-27/`。

## 2026-12-27 HUD 编辑器边界复测（PASS）

- 证据 `evidence/hud-editor-f8-edges-2026-12-27/`：缺失 editor 行时 F8 不打开/F7 打开；非法 `INVALID` 日志 `hud editor key invalid=INVALID fallback=F7`，F7 打开；Target HUD（非 Keybinds 组件）拖动+缩放 `8 8 116 30 → 40 28 140 44`，Ctrl+S 与 F7 保存 `hud saved`，Esc 取消 `hud editor cancelled` 且无 `hud.conf`（附带原版暂停菜单已记录）；无 `frames.jsonl`/异常。
- 未覆盖/限制：本轮未逐一验证 R/G/层序/方向键/其他非法值/其他组件；GUI overlay 交互未测；P12.3/P15.2 仍非 PASS。

## 09.2 PASS · Target HUD

- 固定角色 A/B：`09.2/normal.png`（Aria 14/20，头像 A）、`09.2/target-b.png`（BartholomewLongName 0/40，头像 B、长名截断）。`normal.log` 记录 `hud target B`、`hud target none`、`hud target A`（F10 切换）。
- 无目标淡出与消失：`09.2/no-target-fade.png`、`09.2/no-target-gone.png`；世界切换立即清空由 `TargetHud.setWorld` 与 `HudTest.target` 断言（重复空状态不重置淡出，世界切换清空）。
- 名称、头像、血量来自同一 `Target` 快照；上限变化 `B` 40 与 `0/40` 验证；无旧值串入。

## 09.3 PASS · ArrayList

- 启用三项不同长度、两项等宽名称、禁用一个项：`HudTest.arrayList` 断言按真实文字宽度降序、同宽按稳定 ID 固定顺序、禁用项不出现、切语言取中文文本、禁用再启用无重复。
- 实际游戏：`09.3/normal.png` 英文列表、`09.3/chinese-arraylist.png` 中文列表、`09.3/chinese.png` 切语言场景；`normal.log` 记录 `hud language zh`/`en`。黑底行、右侧强调色；超长项截断且可读（boundary [boundary-all.png](boundary-all.png)）。

## 09.4 PASS · Keybinds

- 边界场景（`NOCTURNE_HUD_SCENARIO=boundary`）：`boundary-all.png` 显示 `Sprint V`、`Menu V`、`! conflict`（红色）；`ArrayList` 为禁用/解绑后无残留。日志 `hud fixture ... keybinds=2 conflicts=2`（[boundary.log](boundary.log)）。
- 保存/重启：`09.4/boundary-saved-keybinds.conf`、`09.4/restart.png`、`09.4/restart.log`；`HudTest.keybinds` 覆盖新增、改键、解绑、冲突提示、落盘与重启保持冲突、空表往返。

## 09.5 PASS · Keystrokes

- 游戏焦点内实际按下 W/A/Space 组合：`09.5/pressed-combo.png`；失焦（切到 kitty）释放：`09.5/focus-loss.png`（窗口切出，游戏日志 `hud keystrokes focused=false`）；切回后无卡键：`09.5/focus-return.png` 与 `normal.log` 的 `focused=false → true` 序列。
- 只采集游戏动作：`KeystrokesHud` 仅接受 W/A/S/D/Space/Shift/LMB/RMB 的按键状态，聊天文本不参与；`HudTest.keystrokes` 覆盖组合、单键释放、失焦清空、失焦输入忽略、重新聚焦后正常。

## 09.6 PASS · Potion HUD

- 正常宽度：`09.6/normal.png`（Speed II 1:05、Night Vision ∞）。边界：`boundary-all.png`（Mining Fatigue III 0:13、Night Vision ∞），日志 [boundary.log](boundary.log) 出现 `hud potions active=2` → `active=1`，`09.6/expired.png` 只剩 Night Vision ∞；[09.7/drain.log](09.7/drain.log) 保留完整衰减日志。
- 无期限标记 `∞`；有限时长 `durationText` 由 tick 累计，`PotionHud` 与 `HudTest.potions` 覆盖刷新、升级等级、部分 tick 保留、过期移除、clear 清空。
- 窄宽度：编辑器中缩小到落盘 `potion_hud 0 8 60 44`（[narrow-editor.png](09.6/narrow-editor.png)、[narrow.png](09.6/narrow.png)）；名称按可用宽度截断，等级与倒计时保留并保证至少 4 逻辑像素间隔。渲染修复后最小宽度 `HudLayout.MIN_W=56`，极窄时优先保留倒计时、必要时省略名称/等级，避免文字重叠（正常宽度 140 的输出核对见 [normal.png](09.6/normal.png)，与修复前布局一致）。

## 09.7 PASS · Notifications

- 20 条边界连续通知：`boundary-all.png` 显示前 5 条可见、`+15 queued`、重复 `Notification 0 merged duplicate x2`、失败提示红色 `Notification 1 ...`；`NotificationHud` 有界（可见 5 + 队列 15），重复合并计数。
- 清空：`09.7/cleared.png` 通知面板与队列全部消失；`boundary.log` / `09.7/drain.log` 记录 `active=15 pending=10` → `active=10 pending=5` → `active=5 pending=0` → `active=0 pending=0`、`hud notices cleared`。
- `HudTest.notifications` 覆盖顺序、上限、重复合并、失败标记、溢出丢最旧、队列最终归零。长文本按面板宽度截断，计数后缀优先保留。

## 09.8 PASS · Inventory HUD

- 空背包：`09.8/empty.png`；叠加数变化：`09.8/stack-15.png`（10→15）；半满：`09.8/half.png`（18 格、1152 个）；满格：`09.8/full.png`（36 格、2304 个）；日志 `normal.log` 对应 `occupied=18 total=1152`、`occupied=36 total=2304`。
- 显示只读：`InventoryHud.setInventory` 复制槽位，`HudTest.inventory` 断言 `setCount` 不改源列表；退出世界清除旧数据：`09.8/left-world.png` 标题界面不显示 HUD，`normal.log` 记录 `hud left world: cleared target/inventory`；切到第二存档 `09.8/world-switch.png` 显示该存档自己的 2 格而非旧满背包。

## 过关项 PASS（本机范围）

- 各组件独立关停：编辑器中依次对 target_hud/array_list/keybinds/keystrokes/potion_hud/notifications/inventory_hud 执行 `G` → `F7` 保存；[ind-off-1-target.png](09.1/ind-off-1-target.png) 到 [ind-off-7-inventory.png](09.1/ind-off-7-inventory.png) 每次只移除当前组件、其余保持；最终 [ind-off-all.conf](09.1/ind-off-all.conf) 七项 enabled=0，[ind-off.log](09.1/ind-off.log) 逐项 `hud toggle <id>=false` 并保存。默认状态下 `09.1/17-final-s2-all.png` 七个组件全部显示。
- 两种显示比例无遮挡原版计分板/聊天/快捷栏：GUI scale 2 与 scale 1 实际打开 `/scoreboard` 侧栏与 `/say` 聊天，截图 [scales/gui2-vanilla.png](scales/gui2-vanilla.png)、[scales/gui1-vanilla.png](scales/gui1-vanilla.png)：右侧 sidebar、左下聊天、底部热键栏均未被 HUD 面板覆盖；无计分板/聊天时的全开对照 [scales/gui2-all.png](scales/gui2-all.png)、[scales/gui1-all.png](scales/gui1-all.png)。`HudTest.layout` 对 640×360/960×540/1280×720 默认布局断言避开三类原版区域。
- 冲突可调整并保存：boundary 的 `Sprint V`/`Menu V` 冲突在编辑器与重启后均保留提示，用户可在编辑器中改键/解绑后保存（`09.4/restart.log` 加载同一冲突配置；配置格式与 `HudTest.keybinds` 往返通过）。
- 实际编辑后冷启动复核：见 09.1 的保存→scale 2/1/3 冷启动截图与 `hud layout loaded` 日志。

## 限制与未覆盖

- 仅在 Linux Niri/XWayland 窗口化、Forge 1.8.9 离线单人、1280×800 输出实测；Fabric 1.21.11、Fabric 26.3、1.16.5、Windows/macOS、其他 GUI scale 以外分辨率组合未实测（P12/P13）。
- 编辑器当前绑定在 Forge 适配探针 `probe/forge189/HudOverlay.java`，不是最终发布模组接入；P12 补做未接入版本的完整联调。
- 键盘编辑快捷键 `G/R/F7/[ ]/方向键` 在 Minecraft 1.8.9 默认键位下验证；自定义游戏键位冲突不在本轮范围。
- 通知、Potion、Inventory 的视觉效果只在 960×600 截图清晰度下核对，未做逐字形像素回归；纯逻辑/边界由 `HudTest` 与落盘配置保证。
