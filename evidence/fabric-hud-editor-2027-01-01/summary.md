# Fabric 1.21.1 共享 HUD 编辑器真机验证（2027-01-01，HEAD c6e4539b + 未提交 HUD 编辑器工作树）

## 结论：FAIL
- **F7 打开编辑器、键盘方向键移动、G 开关、Ctrl+S 保存、重启加载 hud.conf** 均实际生效；
- **真实鼠标拖动可见 Inventory 组件失败**（两次存活状态尝试后 `hud.conf` 与画面坐标均未变化），按任务标准判 FAIL；
- **Esc 取消/F7 保存关闭/重启后 F7 再次打开未完成干净验证**：Esc 首次打开原版 Game Menu 且编辑器仍在编辑，第二次 Esc 才关闭暂停并记录 `hud editor cancelled`；F7 保存关闭（`hud editor saved`）与重启后 F7 重开因角色被 Superflat 世界 Slime 连续击杀（每次重生约 4–6 秒后死亡）而未能稳定触发/确认，未伪造 PASS。

## 1. 构建与 jar 检查
- 仓库 HEAD `c6e4539b`，未提交改动：`probe/fabric/1.21.1/Host.java`、`probe/fabric/1.21.1/HudBindings.java`、`probe/host/OverlayKeyCodes.java`、`probe/targets.json`、新增 `probe/host/HudEditorInput.java`/`HudEditorInputTest.java`；未提交/推送；未修改源码。
- 用 `probe/fabric/build.sh` 构建到临时缓存（未覆盖原 cache）：`/tmp/hud-fabric-cache/1.21.1/probe.jar`，**301675 B**，sha256 `c50b5bd8e394a68b7ce634bd52a5e4db4e19d9a41f8bc95f64930933c8a45bdb`。
- `unzip -Z1` 确认含 `nocturne/HudEditorInput.class`、`nocturne/HudBindings.class`、`nocturne/Host.class`；`HudBindings.class` 字符串表含 `supportsEditor`（本机无 `javap`，用 class 字符串确认方法名存在；`HudBindings.supportsEditor()` 源码返回 `settings != null`，产品路径生效）。
- 启动：临时 gameDir `/tmp/hud-editor-1211/work`（复制自有 Superflat 存档 `New World`）+ 空临时 state `/tmp/hud-editor-1211/state`；Java 21 KnotClient，`NOCTURNE_STATE=/tmp/hud-editor-1211/state`，**未设** `NOCTURNE_FRAMES`/`NOCTURNE_FIXTURE`/legacy 模块 flags；`--width 960 --height 600`（被桌面平铺为 1280x800，GUI scale 3，HUD 逻辑 viewport 实测 **416x248**）。`launch.log`/`relaunch.log`。

## 2. 初始 hud.conf/布局
- 进入世界前/首次渲染：state 仅 `hello`，**无 `hud.conf`**；日志 `[Nocturne] hud editor key=F7 code=296`、`hud layout loaded defaults`（`00b-in-world.png` 默认 HUD）。默认布局（首次保存后 `hud.conf` 落盘内容）：
  - `nocturne-hud 1` / `viewport 416 248`
  - `target_hud 8 8 116 30 1 z1`；`array_list 308 8 100 68 1 z2`；`keybinds 8 44 96 54 1 z3`；`keystrokes 336 182 72 58 1 z4`；`potion_hud 138 8 140 42 1 z5`；`notifications 133 54 150 66 1 z6`；`inventory_hud 8 104 140 64 1 z7`。
- 物理屏幕坐标与 HUD 逻辑坐标关系实测约 `screen_x = 16 + 3*logical_x`、`screen_y = 44 + 3*logical_y`（由默认组件绘制位置与保存 viewport 反推）。

## 3. 编辑器交互（混合 PASS/FAIL）
- **F7 打开：PASS** — 09:11:53 日志 `[Nocturne] hud editor open`；`01-editor-open.png` 显示全部 7 个组件青色编辑框 + 底部 `F7 save Esc cancel ...` 提示条。
- **鼠标释放：PASS（间接）** — 编辑期间用 desk-input 将指针从 (250,450) 移到 (750,500)，画面视角/准星未旋转，`01-editor-open.png` 与 `02-after-drag.png` 视角一致，说明光标已释放。
- **真实鼠标拖动组件：FAIL** —
  - 存活状态下从可见 Inventory 框中心物理坐标 **(250,450)** 按住左键拖动到 **(520,470)**（中间 (310,452)、(400,458) 采样）；拖动后立即 Ctrl+S，日志 `09:12:44 hud saved .../hud.conf`，但 `hud.conf` 的 `inventory_hud` 仍为 `8 104 140 64`，截图 `02-after-drag.png`/`03-after-save.png` 中 Inventory 位置未变。
  - 09:14:49 再次在另一条命存活状态下做同样可见坐标拖动 (250,450)->(520,470)，保存后 `hud.conf` 仍未变（`06-drag-inventory-visible.png`）。
  - 其余尝试（`03-drag-attempt2.png`）发生在死亡画面期间，视为无效，不计入。鼠标命中是否因 Host `tickHudEditor` 的 `logicalCursor` 参数混用（X 用 `method_4480/method_4486`，Y 用 `method_4507/method_4502`，与 416x248 逻辑 viewport + GUI scale 3 的关系待查）导致坐标偏移，未在源码层最终定位。
- **方向键：PASS** — 默认选中 `target_hud`，按 Right×2 + Down 后 Ctrl+S，`hud.conf` 09:16:07 更新 `target_hud 8 8 -> 16 12`（x+8/y+4，对应每次 NUDGE=4）。
- **G 开关：PASS（日志）** — 09:16:06 `hud toggle target_hud=false`、随后 `hud toggle target_hud=true`；`12-keys-alive.png` 为开回后画面。关闭瞬间截图 `07-toggle-off.png`/`11-g-toggle-off.png` 被 Slime 死亡画面覆盖，不能作为关闭视觉证据。
- **`[` / `]`：部分** — 按 `bracketleft` 后保存，`target_hud` z 仍为 1（该组件已是最低 z，预期归一化后不变）；`]` 与 R 未测。
- **Ctrl+S 保存：PASS（无独立日志区分，仅 `hud saved`）** — 09:12:44、09:14:49、09:16:04、09:16:07 日志 `[Nocturne] hud saved /tmp/hud-editor-1211/state/hud.conf`，`hud.conf` 存在且内容更新，无 `hud save failed`。
- **Esc 取消：FAIL/异常** — 编辑中第一次按 Esc 打开原版 **Game Menu**（`13-esc-cancel.png`），编辑器仍处于 editing（底栏/编辑框仍在），此时**未记录** `hud editor cancelled`；第二次按 Esc 关闭 Game Menu 后同一阶段才输出 09:16:23 `hud editor cancelled`，`16-pause-after-close.png` 显示编辑器关闭且目标 HUD 仍在已保存的 (16,12)。无法证明单次 Esc 能取消；未保存改动回滚也未在有效存活窗口内验证。
- **F7 保存关闭（`hud editor saved`）：未验证** — 一次尝试因点击 Back to Game 坐标偏低(248)仍停在 Game Menu，随后被 Slime 击杀；`14-f7-saved-closed.png` 实为 Game Menu（非编辑器关闭）；未取得 `hud editor saved` 日志。
- **关闭后鼠标捕获恢复/游戏不暂停：部分** — `16-pause-after-close.png` 显示无暂停菜单、世界继续且编辑器提示条消失；未做关闭后的相机移动/转头验证。

## 4. 重启持久化
- 第一次退出前已于 09:16:07 将 `hud.conf` 写为 `target_hud 16 12`；终止游戏/重启同一 gameDir/state：
  - `relaunch.log` 09:17:39：`logged in ... at (15.54, -60.0, 0.73)`；`[Nocturne] hud layout loaded /tmp/hud-editor-1211/state/hud.conf`（非 defaults），说明持久化加载成功。
  - `18-rejoin-persisted.png` 为死亡画面但可见 Player 组件左缘相对默认右移约 24px（x 16*3），与保存的 x=16 一致（被击杀前已加载布局）。
  - **重启后 F7 再次打开：未验证** — 重进后约 4 秒即被 Slime 击杀，09:17:43 的 F7 输入落在死亡画面（`18`/`20-before-f7.png`/`21-f7-reopen.png` 均为 You Died），日志无 `hud editor open`/`saved`；未取得重启后 F7 打开截图。
- 异常：`launch.log` `FATAL` 0、Exception 18（离线 auth/环境既有）、`world render unavailable` 0、无 `frames.jsonl`；`relaunch.log` `FATAL` 0、Exception 16、render 0、无 `frames.jsonl`。
- 现场干扰：复制存档为 Superflat 草地，出生点周围大量 Slime；该存档无作弊权限（`/gamemode`/`/difficulty` 输入回显 `Unknown or incomplete command`，且 chat 粘贴工具会追加字符），重生后 4–6 秒即被击杀，导致后半段 F7/取消/重开多次落在死亡画面。所有死亡画面截图（`03-drag-attempt2`、`07`、`08-after-keys-save?`、`09`、`10`、`11`、`17`、`18`、`19`、`20`、`21`）及对应尝试已如实剔除，不伪造 PASS。

## 5. 未覆盖/清理
- 未覆盖：成功的拖拽（核心 FAIL）；单次 Esc 取消与未保存改动回滚；F7 保存关闭日志 `hud editor saved`；重启后 F7 重开；`]`、R、右键/触控板；多组件遮挡命中；关闭后鼠标捕获的主动相机移动验证。
- 已保存 `launch.log`/`relaunch.log`/`launch.json`/`relaunch.json`/`hud.conf` 及 `00`–`21` 截图；游戏/GUI/隔离桌面已停止，无残留；未提交/推送。

## 证据
`evidence/fabric-hud-editor-2027-01-01/`：
`summary.md`、`launch.log`、`relaunch.log`、`launch.json`、`relaunch.json`、`hud.conf`、`00-current.png`、`00b-in-world.png`、`01-editor-open.png`、`02-after-drag.png`、`03-after-save.png`、`03-drag-attempt2.png`、`04-respawned.png`、`05-peaceful.png`、`06-drag-inventory-visible.png`、`07-toggle-off.png`、`08-after-keys-save.png`、`09-creative-peaceful.png`、`10-ran-away.png`、`11-g-toggle-off.png`、`12-keys-alive.png`、`12-after-keys-save.png`、`13-esc-cancel.png`、`14-f7-saved-closed.png`、`15-mouse-captured.png`、`16-pause-after-close.png`、`17-title.png`、`17b-title.png`、`18-rejoin-persisted.png`、`19-esc-cancel-restored.png`、`20-before-f7.png`、`21-f7-reopen.png`。
