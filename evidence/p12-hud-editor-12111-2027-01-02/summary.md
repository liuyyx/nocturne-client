# P12.3 Fabric 1.21.11 共享 HUD 编辑器真机验证（2027-01-02）

## 结论
- **PASS（仅限 Fabric 1.21.11 产品路径、本次视口 1248×743 / GUI scale 1）**。
- 实际完成：F7 打开共享 HUD 编辑器（`hud editor open`）；真实鼠标拖动移动 + 右下角拖动缩放 **inventory_hud** 与 **target_hud**；`Ctrl+S` 落盘；F9 语言切换回调 `hud language zh/en`；F7 保存关闭（`hud saved` + `hud editor saved`）；重开编辑器后拖动但**单次 Esc 取消**（`hud editor cancelled`）且**不打开 Game Menu/暂停菜单**、`hud.conf` 哈希不变；关闭进程后同 state/gameDir 冷重启，日志 `hud layout loaded /tmp/p123-editor-12111/state/hud.conf`，保存位置保持，F7 重开编辑器坐标/尺寸一致，再单次 Esc 取消仍不弹菜单且磁盘配置哈希不变；全程无 `FATAL`/NPE/`hud save failed`/`load failed`/`module fault`/`tick fault`/`write_rejected`/`world render unavailable`。
- **范围**：仅 Fabric 1.21.11 HUD 编辑器本次视口/scale 下的 inventory_hud + target_hud 移动/缩放/保存/取消/冷重启保持；不外推其它 Fabric 版本（1.21.1 等）、其它分辨率/窗口缩放/高 DPI、Forge、multiplayer、像素 parity；本次未编辑 array_list/keybinds/keystrokes/potions/notifications（仅渲染确认存在）。

## 产物与代码状态
| 项 | 值 |
|---|---|
| HEAD | `3af68434`；工作树已修改 `probe/fabric/1.21.11/Host.java`、`probe/fabric/1.21.11/HudBindings.java`（新编辑器接入，未提交） |
| probe.jar | `~/.cache/nocturne-fabric-p00/1.21.11/probe.jar` |
| 大小 / sha256 | **312570 B** / **`0b6e0138a1ce211a30484692c536494656bb86fce7992fcb9c4622835329028e`**（与任务指定一致；复制到 `/tmp/p123-editor-12111/work/mods/probe.jar` 后复核相同） |
| 旧 jar | 310503 B / `6beba684...`（非本轮使用；已确认为新版 312570 B） |

## 隔离环境与启动
- 全程仅 `mcp-niri_cua_isolated`（launch/window/key/click/drag/screenshot/desktop），未触碰宿主桌面/宿主输入/用户 `~/.minecraft` 真实存档或 state。
- 固定临时目录（保证冷重启同 gameDir/state）：
  - gameDir `/tmp/p123-editor-12111/work`：`mods/probe.jar` + `mods/fabric-api.jar`；`saves/Reference` 从 `/tmp/p123-12111/save` 复制；`options.txt` 仅 `guiScale:1`；
  - state `/tmp/p123-editor-12111/state`（初始仅 `hello`）；
  - Java 21 `KnotClient`（`/usr/lib/jvm/java-21-openjdk/bin/java`）、`assetIndex 29`、`--quickPlaySingleplayer Reference --width 960 --height 600`、`--version 1.21.11`；环境 `NOCTURNE_STATE=NOCTURNE_GUI_STATE=/tmp/p123-editor-12111/state`，`DISPLAY=:3` + 隔离桌面 Xauthority，未设 FRAMES/FIXTURE。
- 启动脚本 `/tmp/p123-editor-12111/launch_cmd.sh`；启动记录 `launch.json`/`launch.log`，冷重启 `relaunch.json`/`relaunch.log`。
- 窗口：`Minecraft* 1.21.11`，`window_size [1248,768]`；截图 `quality original` 为 1280×800；`hud.conf` 记录 `viewport 1248 743`。坐标映射沿用既有 1.21.1 标定：`screen = (16 + logical_x, 41 + logical_y)`；实测拖动/缩放结果与预期逐像素一致。

## 关键日志（行号）
`launch.log`（255 行）：
- `:59` `hud editor key=F7 code=296`（新 `supportsEditor()` 生效，Keybinds 显示 Menu / HUD editor / Language）
- `:227` `hud layout loaded defaults`（首次无 `hud.conf`）
- `:232`（18:16:43）`hud editor open`
- `:233`、`:234`、`:235`（18:17:11 / 18:17:34 / 18:18:00）`hud saved /tmp/p123-editor-12111/state/hud.conf`
- `:236`、`:237`（18:18:11 / 18:18:22）`hud language zh` / `hud language en`（F9 → `HudBindings.toggleChinese()`）
- `:238`（18:18:22）`hud saved /tmp/p123-editor-12111/state/hud.conf`；`:239` `hud editor saved`（F7 保存关闭）
- `:240`（18:18:37）`hud editor open`（重开）；`:241`（18:18:39）`hud editor cancelled`（单次 Esc）

`relaunch.log`（251 行）：
- `:58` `hud editor key=F7 code=296`
- `:235` `NocturneTest joined the game`；`:246`（18:19:23）`hud layout loaded /tmp/p123-editor-12111/state/hud.conf`
- `:250`（18:19:40）`hud editor open`；`:251`（18:19:41）`hud editor cancelled`

## 配置文件与哈希
- 初始 state 无 `hud.conf`/`hud-keybinds.conf`；首次 `Ctrl+S` 生成：
  - `hud-keybinds.conf`（`hud-keybinds.before.conf` = `.after.conf` = `.before-restart.conf`，sha256 **`387ce800e9f6b10a0e2b207d6b4351463f87cf3eda7e55563b03563079df1a55`**，未损坏）：
```
nocturne-keybinds 1
bind menu Menu RSHIFT
bind editor HUD editor F7
bind language Language F9
```
- 基线 `hud.before.conf`（sha256 `96281582d0b6b518eb02f931b1ac460cb907c159def6b0a792c0282f23b5b959`）：
```
nocturne-hud 1
viewport 1248 743
item target_hud 8 8 116 30 1 1
item array_list 1140 8 100 68 1 2
item keybinds 8 44 96 54 1 3
item keystrokes 1168 677 72 58 1 4
item potion_hud 554 8 140 42 1 5
item notifications 549 54 150 66 1 6
item inventory_hud 8 104 140 64 1 7
```
- 最终 `hud.after.conf`（`hud.before-restart.conf` 同内容，sha256 **`1391f453edb48c7d0d67e80347f5a20df2bb6105f5f85b19d8dbef00f2e39558`**）：
```
nocturne-hud 1
viewport 1248 743
item array_list 1140 8 100 68 1 1
item keybinds 8 44 96 54 1 2
item keystrokes 1168 677 72 58 1 3
item potion_hud 554 8 140 42 1 4
item notifications 549 54 150 66 1 5
item inventory_hud 208 204 172 88 1 6
item target_hud 208 108 140 48 1 7
```
- 变化明细（`snapTo=4` 取整；点击选中自动 raise 层序）：
  - `inventory_hud`：`8 104 140 64 z7` → 移动拖动 `screen (94,177)→(294,277)` → `208 204 140 64`（`hud.after-inventory.conf`，`launch.log:234`）→ 右下角缩放拖动 `screen (360,305)→(392,329)` → **`208 204 172 88 z6`**。
  - `target_hud`：`8 8 116 30 z1` → 移动拖动 `screen (82,64)→(282,164)` → `208 108 116 30` → 右下角缩放 `screen (337,176)→(361,192)` → **`208 108 140 48 z7`**（`hud.after-target.conf`，`launch.log:235`）。
  - 其余 5 组件 x/y/w/h/enabled 未改变；z 顺序因选择性 raise 重排为 array_list 1 / keybinds 2 / keystrokes 3 / potion 4 / notifications 5 / inventory 6 / target 7。
- `Ctrl+S` 首次发送 `key --key ctrl+s`（默认 15ms）未被 tick 采样到（无日志/无文件），改为 `--hold 220` 后正常；`F7`/`F9`/`Esc` 均用 `--hold` 发送以规避 20Hz 轮询。

## 真机操作与截图
1. `02-editor-open.png`：F7 打开编辑器，7 个组件轮廓 + 底部提示栏 `selected=target_hud`，世界正常渲染；`02b-baseline-saved.png` 基线 Ctrl+S 后。
2. `03-inventory-moved.png`、`04-inventory-resized.png`：真实鼠标拖动移动与右下角 handle 缩放 inventory_hud，选中高亮/handle 跟随。
3. `05-target-moved.png`、`06-target-resized.png`：移动与缩放 target_hud，右下角 handle 命中（`selected=target_hud`），缩放后尺寸 140×48。
4. `07-after-f7-exit.png`（F7 保存关闭后）：编辑器轮廓消失，世界 HUD 中 target（新位置 208,108）与 inventory（新位置 208,204，放大 172×88）保持，keybinds/potions/keystrokes 仍正常渲染（HUD 新能力未破坏既有渲染）。
5. `08-editor-reopen-saved.png`：重开编辑器显示已保存坐标/尺寸；`09-unsaved-move.png`：拖动 inventory 但未保存（内存位置变化）；`10-after-esc-cancel.png`：单次 Esc 后编辑器关闭、世界画面正常、**无 Game Menu/暂停菜单**，HUD 回到已保存位置；`hud-before-esc.sha256` = `hud-after-esc.sha256` = `1391f453...`（磁盘未改）。
6. 冷重启（关闭窗口日志 `Stopping!` / `All dimensions are saved`，进程退出）→ `11-restarted-inworld.png`：世界 HUD 位于保存后位置；`12-restarted-editor-open.png`：F7 重开编辑器，inventory 轮廓 208,204,172,88、target 轮廓 208,108,140,48（selected=target_hud）与磁盘一致；`13-restarted-after-esc.png`：单次 Esc 取消无菜单，`hud-relaunch-before-esc.sha256` = `hud-relaunch-after-esc.sha256` = `1391f453...`。

## 日志/异常检查
| 项 | `launch.log`（255 行） | `relaunch.log`（251 行） |
|---|---|---|
| `FATAL` / `NullPointerException` / `NPE` / `hud save failed` / `load failed` / `module fault` / `tick fault` / `write_rejected` / `world render unavailable` / `confirm-mismatch` | 0 / 0 / 0 / 0 / 0 / 0 / 0 / 0 / 0 / 0 | 0 / 0 / 0 / 0 / 0 / 0 / 0 / 0 / 0 / 0 |
| `hud keybinds load failed` | 0 | 0 |
| `Exception` 字符串计数 | 15（全部为既有离线/环境栈：图标资源缺失、Narrator `libflite.so`、离线认证 401、Realms `SignedJWT`、`en_us`/翻译资源缺失） | 17（同左，另加 sessionserver 读取超时 `SocketTimeoutException`） |

无 `frames.jsonl`（未启用）。

## 收尾
- 已执行 `mcp-niri_cua_isolated desktop --action stop` → `{"state":"stopped","keep":false,...}`；`pgrep -af 'KnotClient|nocturne-fabric-p00|net.fabricmc.loader|minecraft'` 无输出，无残留进程。
- 未修改产品源码/测试/文档（工作树的 `Host.java`/`HudBindings.java` 为任务开始前已存在的改动，本轮未触碰），未 commit/push。

## 证据文件清单（`evidence/p12-hud-editor-12111-2027-01-02/`）
- `summary.md`、`launch.json`、`relaunch.json`、`launch.log`、`relaunch.log`、`hello`
- 配置与哈希：`hud.before.conf`、`hud.after-inventory.conf`、`hud.after-target.conf`、`hud.after.conf`、`hud.before-restart.conf`、`hud-keybinds.before.conf`、`hud-keybinds.after.conf`、`hud-keybinds.before-restart.conf`、`hud-before-esc.sha256`、`hud-after-esc.sha256`、`hud-relaunch-before-esc.sha256`、`hud-relaunch-after-esc.sha256`
- 截图：`02-editor-open.png`、`02b-baseline-saved.png`、`03-inventory-moved.png`、`04-inventory-resized.png`、`05-target-moved.png`、`06-target-resized.png`、`07-after-f7-exit.png`、`08-editor-reopen-saved.png`、`09-unsaved-move.png`、`10-after-esc-cancel.png`、`11-restarted-inworld.png`、`12-restarted-editor-open.png`、`13-restarted-after-esc.png`
