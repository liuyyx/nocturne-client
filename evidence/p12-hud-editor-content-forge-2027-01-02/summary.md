# P12.3 HUD 编辑器真实内容 + 二次冷重启边界（Forge 1.8.9，2027-01-02）

## 结论：PASS（已实际看到真实药水效果、活动通知内容、真实实体目标；同一 state/game 完成两次冷重启且保存布局/配置一致；F9 语言切换已触发并验证配置不损坏，但 Keybinds 标签本身为静态英文，未刷新，见限制）

## 环境与产物
- 产品 jar：`/tmp/p123-hud-content/game/mods/nocturne-probe.jar`（复制自 `/tmp/p123-forge-hud/game/mods/`，与 `/tmp/nocturne-r5.6/forge-game/mods/nocturne-probe.jar`、`/tmp/r56-verify/forge-game/mods/nocturne-probe.jar` 一致）
  - 大小 **414698 B**，sha256 `b9b584a1c4158a3a818b289f39aadf42cddabded3106a71afa097d8ff9e7267d`；mtime 设为 2030-01-02 防 `run.sh` 重编；日志无 `Built probe jar`，未改源码/未重编。
- 隔离环境：仅使用 `mcp-niri_cua_isolated`；新独立实例 `/tmp/p123-hud-content/{game,state}`（复制自旧临时实例 `/tmp/p123-forge-hud`，旧 evidence 未改）；`state/hud-keybinds.conf` 保持 menu RSHIFT / editor F7 / language F9。
- 启动命令（`/tmp/p123-hud-content/launch_cmd.sh`）：`env -u WAYLAND_DISPLAY -u NOCTURNE_FRAMES -u NOCTURNE_FIXTURE -u NOCTURNE_STEALER DISPLAY=:3 XAUTHORITY=... NOCTURNE_SOFTWARE_GL=1 NOCTURNE_GAME_DIR=/tmp/p123-hud-content/game NOCTURNE_STATE=/tmp/p123-hud-content/state bash probe/forge189/run.sh --product`；三次运行分别写 `forge-client.log`、`relaunch1.log`、`relaunch2.log`。
- 视图：1280×800 隔离桌面，客户端 1248×744，GUI scale 3，HUD 逻辑视口 416×248；屏幕坐标 = `(16+3*mx, 40+3*my)`。

## 1. 真实药水效果（PASS）
- 单人世界进入（`01-mainmenu.png`/`02-worldlist.png`/`03-inworld.png`），聊天输入 `/effect @p 1 120 1` 成功。
- 服务端/聊天响应：`Given Speed (ID 1) * 1 to NocturneTest for 120 seconds`；HUD 日志 `[Nocturne] hud potions active=1`。
- 截图 `05-potions-speed-inworld.png`：保存布局位置（`potion_hud 152 76 148 52`）显示真实 **Speed II 倒计时（1:59）**，不再显示 `No effects`。
- 120s 效果到期后日志 `hud potions active=0`（18:07:11），随后重新施加 `/effect @p 1 600 1` 成功（`hud potions active=1`，`14-potions-speed-600s-inworld.png`），供重启验证。

## 2. 编辑器内真实内容与保存（PASS）
- 编辑器打开（`hud editor open`）后截图 `09-editor-notice-stacked.png` / `10b-potions-selected.png`：Potions 面板显示真实 `Speed II` 倒计时，Notifications 面板显示真实活动通知文本 `Burst notification with read...`。
- 选中 Potions：点击面板内部（需 hold 120ms 让 20Hz 游戏 tick 采样到鼠标按下）；`10b-potions-selected.png` 可见 Potions 绿色选中柄与 `selected=potion_hud`。
- 缩放保存：拖动 Potions 右下角把手（screen 905,412 → 929,436，900ms），随后用 `Control_L down + s hold 150ms` 触发 Ctrl+S；日志 `[Nocturne] hud saved /tmp/p123-hud-content/state/hud.conf`；`hud.conf` 中 `item potion_hud 152 76 148 52 1 7` → **`item potion_hud 152 76 156 60 1 7`**（w+8/h+8），其余 item 未变。
- 退出 F7 后 `13-after-exit-editor.png`：HUD 保持保存位置（Potions 156×60）。
- 说明：早期一次 19ms 点击/`--key ctrl+s` 未命中编辑器 tick，未产生保存；改用 hold/显式 Control 按下后成功，不计入结论。

## 3. 通知（活动内容 PASS；多条并发未覆盖）
- F12（需 hold ≥80ms 否则 20ms tick 可能漏采）产生通知日志：`[Nocturne] hud notice burst visible=1 pending=0`、`[Nocturne] hud notices active=1 pending=0`。
- 截图 `09-editor-notice-stacked.png`（编辑器中）、`17-notice-target-potion-inworld.png`（退出编辑器后游戏内）可见 `Burst notification with read...`；4s 后日志 `hud notices active=0 pending=0` + `hud notices cleared`。
- 第二次冷重启后 `22-relaunch1-editor-notice-potion.png`、`26-relaunch2-editor-notice-potion.png` 再次触发 F12，通知面板在保存位置正常显示活动文本。
- **未覆盖**：多条同时可见/排队 +N queued（`09` 仅捕获单条；两次 F12 间隔超过 4s 生命周期，第二次触发时第一条已清除）。

## 4. 真实实体目标（PASS，Pig）
- 聊天 `/summon Pig ~ ~ ~1`（首次 `/summon Pig ~ ~ ~2` 也成功）生成真实 Pig；聊天与后续视图截图 `19-target-pig-healthy.png` 显示目标面板真实实体 **`Pig`、HP 条、`8/10`**（此前 `chat_summon2.png` 中同实体曾显示 `2/10`，实体死亡后目标面板消失，说明动态刷新正常）。
- 未使用任何假数据/自选目标；日志无 `hud target unavailable`。

## 5. 两次冷重启（PASS）
- 重启前 `hud.conf` sha256 `4bbe87b4bd137692873379f6ad349e1fb5a85504eecbf9c2eb9a13761edd65fa`；`hud-keybinds.conf` sha256 `387ce800e9f6b10a0e2b207d6b4351463f87cf3eda7e55563b03563079df1a55`。
- **第一次冷重启**：关闭窗口（`window close`，`pgrep` 确认 java 退出）→ 同一 game/state 启动（`relaunch1.json`、`relaunch1.log`、`relaunch1.png`）→ 重新进入同一世界。
  - 日志：`hud potions active=1`（18:11:04）、`hud layout loaded /tmp/p123-hud-content/state/hud.conf`。
  - 截图 `21-relaunch1-inworld.png`：Speed II `8:14` 在保存的 156×60 Potions 面板内正常显示（真实药水效果跨重启保持）。
  - `22-relaunch1-editor-notice-potion.png`：F7 编辑器轮廓与保存后的 Potions/Notifications 位置一致，F12 通知和 Speed 真实内容可见；Esc 取消后 `hud.conf`/`hud-keybinds.conf` sha 均未变。
- **第二次冷重启**：再次关闭窗口并 `pgrep` 确认无残留 → 同一 game/state 启动（`relaunch2.json`、`relaunch2.log`、`relaunch2.png`）→ 重新进入同一世界。
  - 日志：`hud potions active=1`（18:12:29）、`hud layout loaded /tmp/p123-hud-content/state/hud.conf`。
  - 截图 `25-relaunch2-inworld.png`：Speed II `7:53` 位于保存的 Potions 面板，HUD 布局保持。
  - `26-relaunch2-editor-notice-potion.png`：F7 编辑器 + F12 通知再次验证成功。
  - 结束后 `hud.conf` sha 仍为 `4bbe87b4...`、`hud-keybinds.conf` sha 仍为 `387ce800...`，与重启前完全一致。

## 6. F9 语言切换 / Keybinds 刷新（PARTIAL / Keybinds 静态）
- 编辑器内按 F9（hold 100ms）日志：`[Nocturne] hud language zh`；截图 `12-f9-language-zh-editor.png`。
- 源码事实：Forge `HudBindings.toggleChinese()` 仅切换 `chinese` 标志，`HudPresenter.syncLanguage()` 只更新 `arrayHud.setChinese()`（ArrayList 模块名中英）；`keybinds` 标签来自启动时 `KeybindHud.load()` / 默认 `Menu/HUD editor/Language`，**不随 F9 刷新**（Keybinds 显示仍为英文 Menu / HUD editor / Language）。
- `hud-keybinds.conf` 前后 sha256 一致且可正常加载（重启后 menu RSHIFT / editor F7 / language F9 生效），未损坏。
- 结论：F9 语言切换与配置持久化 PASS；“Keybinds 文本随语言刷新”未实现/未发生，标 PARTIAL（非环境污染）。

## 日志 / 异常检查
- 对 `client.log`、`relaunch1.log`、`relaunch2.log` 检索：`FATAL`、`Exception`、`NullPointer`/`NPE`、`hud save failed`、`load failed`、`confirm-mismatch`、`write_rejected`、`world render unavailable`、`module fault`、`tick fault`、`Built probe jar` **全部 0 命中**。
- 既有离线告警仅：`FML appears to be missing any signature data`、`Couldn't initialize twitch stream`、OpenAL pulse 目录告警、启动 SplashProgress 调试信息（与旧证据一致）。
- 早期输入工具问题已记录：过快 `type` 末字符偶尔被替换（如 `/effect ... 1` 变 `o`、末尾 `1` 变 `s`/`a1`），通过 Backspace + 单独键补齐并截图确认后提交；日志存在 2 条早期无效命令回复 `'120yo' is not a valid number`、`'a1' is not a valid number`，随后均以正确命令成功，不影响结论。20ms 短按/短点击可能漏过 20Hz tick，已用 hold 修正。

## 范围与限制
- 仅验证 Forge 1.8.9、当前 416×248 视口（1280×800 桌面 / scale 3）单人世界；不外推 Fabric、其他版本、多分辨率/窗口缩放、像素 parity 或多人。
- Notifications 只验证单条活动通知内容，未验证多条并发列表与 `+N queued`。
- F9 Keybinds 文本刷新未发生（仅 ArrayList 随语言切换），按实际记录。
- 未修改产品源码/测试/文档，未 commit/push，未派生子代理；临时脚本仅在 `/tmp/p123-hud-content/`。
- 隔离桌面已 `desktop --action stop`（状态 `stopped`）；`pgrep` 确认无 `net.minecraft.launchwrapper.Launch`/`p123-hud-content` 残留游戏进程。

## 证据文件清单（`evidence/p12-hud-editor-content-forge-2027-01-02/`）
- `summary.md`
- 配置/哈希：`hud.before-restart.conf`、`hud.final.conf`、`hud.after-restart2.conf`、`hud-keybinds.conf`
- 日志：`client.log`、`relaunch1.log`、`relaunch2.log`
- 启动：`launch.json`、`relaunch1.json`、`relaunch2.json`、`00-launch.png`、`relaunch1.png`、`relaunch2.png`
- 截图：
  - 初始/入世界/真实药水：`01-mainmenu.png`、`02-worldlist.png`、`03-inworld.png`、`04-chat-effect-typed.png`、`05-potions-speed-inworld.png`、`14-potions-speed-600s-inworld.png`
  - 通知/编辑器真实内容：`06-notification-burst-inworld.png`、`07-editor-with-real-potion-notice.png`、`08-editor-real-notice-potion.png`、`09-editor-notice-stacked.png`、`10-potions-selected-real-content.png`、`10b-potions-selected.png`、`11-potions-resized-saved.png`、`11b-potions-resized-saved.png`、`11c-potions-resized-saved2.png`、`12-f9-language-zh-editor.png`、`13-after-exit-editor.png`
  - 目标：`15-target-pig-spawned.png`、`16-target-pig-and-speed-inworld.png`、`17-notice-target-potion-inworld.png`、`18-target-pig-clean.png`、`19-target-pig-healthy.png`
  - 两次重启：`20-relaunch1-mainmenu.png`、`20b-relaunch1-mainmenu.png`、`21-relaunch1-inworld.png`、`22-relaunch1-editor-notice-potion.png`、`23-relaunch2-mainmenu.png`、`24-relaunch2-mainmenu-ready.png`、`25-relaunch2-inworld.png`、`26-relaunch2-editor-notice-potion.png`
