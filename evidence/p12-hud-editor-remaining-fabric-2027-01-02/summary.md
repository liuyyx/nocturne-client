# P12.3 Fabric 1.21.1 HUD 编辑器剩余组件真机补测（2027-01-02）

## 结论：PASS（仅限 Fabric 1.21.1 HUD 编辑器当前 7 组件与本次视口/scale）
- 源码事实：`probe/hud/HudLayout.java` 的 `IDS` 为 7 个组件：`target_hud / array_list / keybinds / keystrokes / potion_hud / notifications / inventory_hud`；编辑器对 7 个组件都绘制轮廓、可命中、可移动、可缩放（`HudEditorInput.RESIZE_HANDLE=8`，右下角 8×8 逻辑像素进入 drag-resize；`MIN_W=56`、`MIN_H=24`、`SNAP=4`）。
- 源码行为确认：`HudEditorInput` 默认/可配置编辑键 `F7`（GLFW 296），编辑中 `Ctrl+S` 保存 `hud.conf` 并写 `hud-keybinds.conf`，`F7` 保存并提交退出（日志 `hud saved ...` + `hud editor saved`），单次 `Esc` 取消（`hud editor cancelled`）并由 `Host` 回调吞掉、不打开 Game Menu；`G/R/[ ]/方向键` 保持既有行为。Fabric 1.21.1 `HudBindings.supportsEditor()` 仅在产品路径 `settings != null` 为 true，`stateDir` 取 `NOCTURNE_STATE`，因此 `hud.conf` 路径为 `$NOCTURNE_STATE/hud.conf`，文件格式与 Forge 相同（`nocturne-hud 1` / `viewport` / `item <id> x y w h enabled z`）。
- 本次在 Fabric 1.21.1 产品路径实测了此前未覆盖的 **target_hud、keystrokes、notifications、potion_hud、array_list、keybinds** 6 个组件：均完成真实鼠标点击选中（编辑器轮廓/选中高亮）→ 真实鼠标拖动移动 → 右下角拖动缩放 → `Ctrl+S` 落盘 → 同一 state/gameDir 关闭进程冷重启 → 重新进入世界后 `hud layout loaded <state>/hud.conf`，HUD 与 F7 编辑器轮廓保持保存坐标；重启后 F7 打开再单次 Esc 取消，`hud.conf` 哈希不变且不打开 Game Menu。
- 既有历史证据已覆盖的 `inventory_hud` 本次未再次拖动（保持基线 `8 104 140 64 1`），仅因选中其它组件 raise 层序导致 z 变化，x/y/w/h/enabled 未变。

## 产物核对
| 项 | 值 |
|---|---|
| 代码 HEAD | `881fc12c` |
| probe.jar | `~/.cache/nocturne-fabric-p00/1.21.1/probe.jar` |
| 大小 | **313135 B** |
| sha256 | **`8e0b53f231bba177dd4b4db73cf1ee739716b768b5844abfaa522b90fe5c1380`**（与任务指定一致，未重编/未改源码） |

## 隔离环境与启动
- 全程仅用隔离桌面 `mcp-niri_cua_isolated`（`launch/key/click/drag/screenshot/window/desktop`）；输入点击/拖动/按键均由隔离工具发送，未触碰宿主桌面/宿主 niri/用户真实存档或 state。
- 临时目录 `/tmp/p123-fabric-hud/`：
  - gameDir `/tmp/p123-fabric-hud/work`（使用固定目录，冷重启同一 gameDir）；`saves/Reference` 从 `/tmp/r55-verify/fabric-save/Reference` 复制（仅读取复制）。
  - state `/tmp/p123-fabric-hud/state`（初始仅预置 `hud-keybinds.conf`：`menu RSHIFT` / `editor F7` / `language F9`）。
  - `mods/probe.jar`（与上述 sha 一致）+ `mods/fabric-api.jar`；`options.txt` 为 `guiScale:1`（等价 `PROBE_GUI_SCALE=1`，未用 `run.sh` 的 mktemp 工作目录以保证冷重启同一 gameDir；Java 命令与 `probe/fabric/run.sh` 相同：Java 21 KnotClient、`--quickPlaySingleplayer Reference --width 960 --height 600`、assetIndex 17）。
  - 启动方式：`mcp-niri_cua_isolated launch --shell --command "bash /tmp/p123-fabric-hud/launch_cmd.sh > .../launch.log 2>&1"`（`launch.json`）；冷重启同命令写 `relaunch.log`/`relaunch.json`。脚本含 `Xauthority` 自动查找与 `DISPLAY=:3`，`NOCTURNE_STATE`/`NOCTURNE_GUI_STATE` 指向临时 state，`env -u WAYLAND_DISPLAY -u NOCTURNE_FRAMES -u NOCTURNE_FIXTURE -u NOCTURNE_STEALER`。
- 请求/ack：未发送 `request`（7 个 HUD 组件默认 `enabled=1`，编辑器选中的组件始终可绘制；无需 runtime/request 开启），因此无 request/ack 记录；state 中 `hello` 已复制。编辑不依赖 Forge 的配置路径/按键假设。
- 视口/坐标标定：隔离桌面 1280×800 软件渲染；Minecraft 窗口标题 `Minecraft* 1.21.1`，客户端区域 1248×743，GUI scale 1，`hud.conf` `viewport 1248 743`；原始质量截图（1280×800）坐标映射为 **screen = (16 + logical_x, 41 + logical_y)**。首次缩放 potion 时按旧证据 y 偏移 44 取点 (809,171) 落在面板 1px 外未触发缩放（截图未变），校正为偏移 41 后 (809,168)→(841,192) 重做成功；以下结果均为校正后重做结果。

## 基线 `hud.conf`（`hud.before.conf`，sha256 `96281582d0b6b518eb02f931b1ac460cb907c159def6b0a792c0282f23b5b959`）
```text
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
- 首次进入世界日志 `hud layout loaded defaults`；预置 keybind 下 `hud editor key=F7 code=296`；按 F7 日志 `hud editor open`，截图 `02-editor-open.png` 显示 7 个组件轮廓与底部提示栏（`selected=target_hud`）。
- 基线 `Ctrl+S` 日志 `hud saved /tmp/p123-fabric-hud/state/hud.conf`（17:35:33）并写出 `hud-keybinds.conf`。

## 实测编辑操作与结果
坐标均为 1280×800 屏幕坐标；拖动/缩放均为真实鼠标按下—移动—释放（隔离桌面 `drag`/`click`），每次编辑后 `Ctrl+S` 保存并读取 `hud.conf` 核对（中间快照 `hud.after-potion.conf` / `hud.after-target.conf` / `hud.after-keystrokes.conf` / `hud.after-notifications.conf` / `hud.after-array.conf` / `hud.after-keybinds.conf`）。
| 组件 | 选中点击 | 移动拖动 | 缩放拖动（右下角） | 保存后 `x y w h z` 变化 |
|---|---|---|---|---|
| potion_hud | (640,73) | (640,73)→(740,153) | (809,168)→(841,192) | `554 8 140 42 z5` → `656 88 140 42 z7` → **`656 88 172 68 z7`** |
| target_hud | (82,64) | (82,64)→(282,164) | (337,176)→(361,192) | `8 8 116 30 z1` → `208 108 116 30 z7` → **`208 108 140 48 z7`** |
| keystrokes | (1220,747) | (1220,747)→(1100,647) | (1133,673)→(1153,693) | `1168 677 72 58 z4` → `1048 576 72 58 z7` → **`1048 576 92 80 z7`** |
| notifications | (640,128) | (640,128)→(720,188) | (791,220)→(815,236) | `549 54 150 66 z6` → `628 116 150 66 z7` → **`628 116 176 84 z7`** |
| array_list | (1206,83) | (1206,83)→(1106,283) | (1153,314)→(1177,334) | `1140 8 100 68 z2` → `1040 208 100 68 z7` → **`1040 208 124 88 z7`** |
| keybinds | (72,112) | (72,112)→(232,192) | (277,216)→(301,232) | `8 44 96 54 z3` → `168 124 96 54 z7` → **`168 124 120 68 z7`** |
- 取整/对齐按源码 `snapTo=4`：如 target 缩放 h 30+16=46→48，keystrokes w 72+20=92 / h 58+20=78→80，keybinds h 54+16≈70→68（指针采样偏移 1px 导致实际 dy≈15），均符合 snap4/像素取整预期。
- 每次点击选中会 `raiseItem` 把所选组件升到最高层，最终层序变为 `inventory z1 / potion z2 / target z3 / keystrokes z4 / notifications z5 / array z6 / keybinds z7`；除被编辑组件外，其余组件 x/y/w/h/enabled 均未改变。各组件 `enabled=1`。
- 每次 `Ctrl+S` 日志 `hud saved /tmp/p123-fabric-hud/state/hud.conf`（首轮共 9 次保存，含 potion 首次未命中缩放的中间保存；编辑结束 F7 保存关闭日志 `hud editor saved`）。
- `hud-keybinds.conf` 前后内容与 sha256 完全一致：`387ce800e9f6b10a0e2b207d6b4351463f87cf3eda7e55563b03563079df1a55`（未损坏）。
- `21-after-f7-exit.png`：编辑器关闭后世界 HUD 可见 target（屏幕约 x=224,y=149）、keybinds（x=184,y=165）、keystrokes（右下 x=1064,y=617）、potion `No effects`（x=672,y=129）、array_list 空面板（x=1056,y=249）、inventory 左上也可见；notifications 无活动通知时按源码不绘制。

## 最终 `hud.conf`（`hud.after.conf`，sha256 `5909f936063afa8e9f703e3473ee64c2589144b8d665a5eff9b57eeaa6adfa2d`）
```text
nocturne-hud 1
viewport 1248 743
item inventory_hud 8 104 140 64 1 1
item potion_hud 656 88 172 68 1 2
item target_hud 208 108 140 48 1 3
item keystrokes 1048 576 92 80 1 4
item notifications 628 116 176 84 1 5
item array_list 1040 208 124 88 1 6
item keybinds 168 124 120 68 1 7
```

## 冷重启与 Esc 取消
- 通过隔离窗口管理 `window --action close --id 2` 正常关闭首轮游戏窗口；日志尾部 `Stopping!`、`ThreadedAnvilChunkStorage: All dimensions are saved`，进程退出后 `pgrep` 无残留。
- 同一 `/tmp/p123-fabric-hud/work` 与 `/tmp/p123-fabric-hud/state` 重新执行同一启动脚本（`relaunch.log`/`relaunch.json`）。
- 重启后关键日志：`NocturneTest joined the game`、`[Nocturne] hud layout loaded /tmp/p123-fabric-hud/state/hud.conf`、`hud notices active=0 pending=0`。
- 截图 `27-restarted-inworld.png`：HUD 可见组件位于保存后的位置/尺寸（target 208,108；keybinds 168,124；keystrokes 1048,576；potion 656,88；array_list 1040,208；inventory 8,104）。
- F7 重新打开编辑器（日志 17:39:51 `hud editor open`，`28-restarted-editor-open.png`）：7 个组件轮廓均位于保存后的坐标/尺寸（notifications 轮廓 628,116,176,84 与 potion 重叠可见）。
- 单次 Esc（17:39:52 `hud editor cancelled`，`29-restarted-esc-cancel.png`）：编辑器关闭、无 Game Menu/暂停菜单，场景/视角保持；Esc 前/后 `hud.conf` sha256 均为 `5909f936063afa8e9f703e3473ee64c2589144b8d665a5eff9b57eeaa6adfa2d`（`hud-before-esc.sha256` / `hud-after-esc.sha256`），未修改磁盘文件。

## 日志/异常检查
- `launch.log`（258 行）：`FATAL` 0、`NullPointerException`/`NPE` 0、`hud save failed` 0、`hud layout load failed` 0、`hud keybinds load failed` 0、`module fault` 0、`tick fault` 0、`write_rejected` 0、`world render unavailable` 0、`confirm-mismatch` 0；`Exception` 字符串出现 16 次全部来自 3 条既有离线/环境栈：图标资源缺失 `NoSuchFileException`（cache assets objects）、Narrator `libflite.so` 缺失、`en_us`/vanilla 翻译资源缺失；无 `frames.jsonl`（默认关闭）。
- `relaunch.log`（257 行）：上述关键字同样全 0；`Exception` 字符串 18 次来源为同样的图标/Narrator/翻译告警，外加离线认证 `sessionserver.mojang.com` 读取超时（`SocketTimeoutException`），均为既有离线环境告警，非产品模块/渲染/存档错误；无 `frames.jsonl`。
- 所有编辑保存日志：`hud saved /tmp/p123-fabric-hud/state/hud.conf` 9 次、`hud editor open` 首轮 1 + 重启 1、`hud editor cancelled` 重启 1、`hud editor saved` 首轮 1。

## 覆盖范围与限制
- **PASS 覆盖**：仅 Fabric 1.21.1 产品路径 HUD 编辑器当前 7 组件中，本次实测的 6 个剩余组件（target_hud、keystrokes、notifications、potion_hud、array_list、keybinds）的选中/移动/缩放/Ctrl+S/冷重启持久化；inventory_hud 沿用历史证据结论，本次未再次拖动。
- **范围限制**：仅本隔离桌面 1280×800、游戏窗口 1248×743、GUI scale 1、viewport 1248×743；不外推其它 Fabric 版本（1.21.2+/1.21.11/26.x）、其它分辨率/窗口缩放/高 DPI、Forge、multiplayer、像素 parity。
- **内容限制**：Potions 无真实药水效果（编辑器/退出后显示 `No effects`）；Notifications 无活动通知（编辑态显示空面板轮廓，退出后按源码不绘制），未构造通知内容；Target 为单人自身 `Player` 回退，未构造真实实体目标；未触发 `R`/`G`/`[`/`]`/方向键（历史 Fabric 证据已覆盖该输入路径），未测 `.bak`（实现不生成 .bak）；未单组件分别冷重启（6 组件同一次冷重启后全部保持）；未测 `frames.jsonl`。
- 测试输入说明：全部点击/拖动使用隔离工具 `mcp-niri_cua_isolated click/drag` 完成；旧证据的 desk-input `move` 不触发 GLFW 回调问题本轮未复现（`drag` 直接生效）。potion 首次缩放因 y 偏移假设 44 而非实际 41 导致 1px 落空，已保留失败说明并用校正坐标重做，最终仅计入成功结果。

## 收尾
- 第二轮游戏窗口已用隔离工具关闭（窗口 id 3），`mcp-niri_cua_isolated desktop --action stop` 返回 `{"state":"stopped","keep":false,...}`；`pgrep -af 'p123-fabric-hud|KnotClient|nocturne-fabric-p00|minecraft'` 无输出（NO_PROCESS）。
- 未修改产品源码/测试/文档，未 commit/push，未派生子代理；临时脚本仅在 `/tmp/p123-fabric-hud/`（`launch_cmd.sh` 等）。

## 证据文件清单（`evidence/p12-hud-editor-remaining-fabric-2027-01-02/`）
- `summary.md`（本文件）、`launch.json`、`relaunch.json`、`launch.log`、`relaunch.log`、`hello`
- `hud.before.conf`、`hud.after.conf`、`hud.after-potion.conf`、`hud.after-target.conf`、`hud.after-keystrokes.conf`、`hud.after-notifications.conf`、`hud.after-array.conf`、`hud.after-keybinds.conf`
- `hud-keybinds.before.conf`、`hud-keybinds.after.conf`、`hashes-summary.txt`、`hashes-after-edit.txt`、`hud-before-esc.sha256`、`hud-after-esc.sha256`
- 截图：`01-ingame.png`、`02-editor-open.png`、`03-potion-selected.png`、`04-potion-moved.png`、`05-potion-resized.png`、`06-target-selected.png`、`07-target-moved.png`、`08-target-resized.png`、`09-keystrokes-selected.png`、`10-keystrokes-moved.png`、`11-keystrokes-resized.png`、`12-notifications-selected.png`、`13-notifications-moved.png`、`14-notifications-resized.png`、`15-array-selected.png`、`16-array-moved.png`、`17-array-resized.png`、`18-keybinds-selected.png`、`19-keybinds-moved.png`、`20-keybinds-resized.png`、`21-after-f7-exit.png`、`27-restarted-inworld.png`、`28-restarted-editor-open.png`、`29-restarted-esc-cancel.png`
