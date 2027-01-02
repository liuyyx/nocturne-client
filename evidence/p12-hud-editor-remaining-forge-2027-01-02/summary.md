# P12.3 HUD 编辑器剩余组件真机补测（Forge 1.8.9，2027-01-02）

## 结论：PASS（Forge 1.8.9 HUD 编辑器当前实际组件中，Keystrokes / Notifications / Potions 均完成选中、移动、缩放、Ctrl+S 保存、冷重启持久化）
- 源码事实：`probe/hud/HudLayout.java` 的 `IDS` 为 7 个组件：`target_hud / array_list / keybinds / keystrokes / potion_hud / notifications / inventory_hud`，编辑器均为可绘制、可命中、可移动/缩放组件；未发现“不可编辑/未绘制”的额外组件。
- 既有证据已覆盖 Target、Inventory、ArrayList、Keybinds（含 F7/方向键/G/R/层序/Ctrl+S/Esc 等）；本次按源码清单剩余组件正是 **Keystrokes、Notifications、Potions**，本次全部实测 PASS。
- 三个组件均完成：编辑器内真实鼠标点击选中 → 真实鼠标拖动移动 → 右下角拖动缩放 → Ctrl+S 写入 `hud.conf` → 关闭游戏进程冷重启 → 重新进入世界加载 `hud.conf` 并保持布局（通过游戏内 HUD、F12 通知、重启后 F7 编辑器轮廓与日志确认）。
- 日志无 `FATAL` / `Exception` / `NPE` / `hud save failed` / `load failed` / `confirm-mismatch` / `write_rejected` / `world render unavailable`；无 `frames.jsonl`。

## 产物 / 环境
- 产品 jar：`/tmp/nocturne-r5.6/forge-game/mods/nocturne-probe.jar` → `/tmp/p123-forge-hud/game/mods/nocturne-probe.jar`
  - 大小 **414698 B**，sha256 `b9b584a1c4158a3a818b289f39aadf42cddabded3106a71afa097d8ff9e7267d`（与任务指定及 `/tmp/r56-verify/forge-game/mods/nocturne-probe.jar` 一致）。
  - 为防 `run.sh` 自动重编，jar 复制后 mtime 设为 2030-01-02；启动后实际运行即同一 sha 产物，未改源码、未重编不同源码产物。
- 隔离环境：仅使用 `mcp-niri_cua_isolated`；独立目录 `/tmp/p123-forge-hud/{game,state,out}`；存档副本复制自 `~/.minecraft/saves/新的世界`（仅复制读取，未写真实存档）；state 初始仅预置 `hud-keybinds.conf`（menu RSHIFT / editor F7 / language F9）。
- 启动命令（`launch_cmd.sh`）：
  ```bash
  cd /home/liuyyx/项目/nocturne-client && exec env -u WAYLAND_DISPLAY -u NOCTURNE_FRAMES \
    -u NOCTURNE_FIXTURE -u NOCTURNE_STEALER DISPLAY=:3 XAUTHORITY="$d/Xauthority" \
    NOCTURNE_SOFTWARE_GL=1 NOCTURNE_GAME_DIR=/tmp/p123-forge-hud/game \
    NOCTURNE_STATE=/tmp/p123-forge-hud/state bash probe/forge189/run.sh --product
  ```
  由隔离桌面 `launch --shell --command "bash /tmp/p123-forge-hud/launch_cmd.sh > .../forge-client.log 2>&1"` 启动；重启同命令写 `relaunch.log`。启动/重启返回见 `launch.json` / `relaunch.json`。
- 请求协议：`state/runtime` 写入 session `7ab2c3d4-1111-2222-3333-444455556666`，逐条写 `1 <session> <key> <revision> true` 并等待 `ack`；7 个 `hud*` 组件全部 ack（见 `enable-ack.json`、`request`、`ack`、`runtime`、`latency.jsonl`）。
- 坐标标定：游戏窗口客户端 1248×744，GUI scale 3，HUD 逻辑视口 416×248（`hud.conf` 中 `viewport 416 248`）；截图 1280×800 逻辑屏幕中客户端原点约 `(16,40)`，故屏幕坐标 ≈ `(16 + 3*mx, 40 + 3*my)`。所有点击/拖动前均用 original 质量截图保持 1280×800 视图坐标；早期 low 质量视图导致点击越界只作校准，未计入结果。

## 基线 `hud.conf`（F7 打开编辑器后 Ctrl+S，`hud.before.conf`）
```text
nocturne-hud 1
viewport 416 248
item target_hud 8 8 116 30 1 1
item array_list 308 8 100 68 1 2
item keybinds 8 44 96 54 1 3
item keystrokes 336 182 72 58 1 4
item potion_hud 138 8 140 42 1 5
item notifications 133 54 150 66 1 6
item inventory_hud 8 104 140 64 1 7
```
- 进入世界日志：`[Nocturne] hud layout loaded defaults`；F7：`[Nocturne] hud editor open`；基线 Ctrl+S：`[Nocturne] hud saved /tmp/p123-forge-hud/state/hud.conf`。
- 当时 Potions 无效果显示 `No effects`，Notifications 无通知时编辑器中显示空面板轮廓，Keystrokes 显示 W/A/S/D/LMB/RMB/Shift/SPC 键位；其余已覆盖组件默认布局正常。

## 本次编辑操作与实际结果
| 组件 | 选中点击（屏幕） | 移动拖动（屏幕，900–1000ms） | 缩放拖动（右下角，900ms） | 保存后变化 |
|---|---|---|---|---|
| Keystrokes | (1132,673)，面板 336,182,72,58 中心 | (1132,673)→(1030,610) | (1132,694)→(1162,724) | `336 182 72 58 z4` → **`304 164 80 68 z5`**（移动 -32,-18；缩放 +8,+10） |
| Notifications | (640,301)，面板 133,54,150,66 中心 | (640,301)→(697,535) | (910,634)→(936,660) | `133 54 150 66 z6` → **`152 136 160 76 z6`**（移动 +19,+82；缩放 +10,+10） |
| Potions | (640,127)，面板 138,8,140,42 中心 | (640,127)→(682,343) | (880,382)→(906,408) | `138 8 140 42 z5` → **`152 76 148 52 z7`**（移动 +14,+68；缩放 +8,+10） |

- 每次点击组件都会因编辑器选中 `raiseItem` 提升层序，最终保存顺序变为 target z1 / array z2 / keybinds z3 / inventory z4 / keystrokes z5 / notifications z6 / potion z7；除被编辑组件外，其余组件 x/y/w/h 均未变且 enabled=1。
- 坐标存在选区/拖动整数取整与 snap4 对齐（例如 Potions 目标 y≈80 实际保存 76），均属预期 snap4/像素取整；w/h 全部实际变化并落盘。
- Ctrl+S 每次均产生 `[Nocturne] hud saved /tmp/p123-forge-hud/state/hud.conf`（17:18:17 至 17:20:32 共 7 次保存）；F7 退出编辑器日志 `[Nocturne] hud saved ...` + `[Nocturne] hud editor saved`。当前 `HudLayout.save` 采用 `.new` 原子替换，不生成 `.bak`（state 目录确无 `.bak`）；`hud.before.conf` 为第一次保存的基线人工快照。

## 最终 `hud.conf`（`hud.after.conf`，sha256 `2f4eb9285817547b2575b424a020ceb0d3e37fece46c84aa6d49482cf9f907f9`）
```text
nocturne-hud 1
viewport 416 248
item target_hud 8 8 116 30 1 1
item array_list 308 8 100 68 1 2
item keybinds 8 44 96 54 1 3
item inventory_hud 8 104 140 64 1 4
item keystrokes 304 164 80 68 1 5
item notifications 152 136 160 76 1 6
item potion_hud 152 76 148 52 1 7
```
- `hud-keybinds.conf` 前后一致（menu RSHIFT / editor F7 / language F9），无损坏。
- 退出编辑器后截图 `20-after-f7-exit.png` 可见移动/缩放后的 Keystrokes、Potions（Notifications 无活动通知时按源码不绘制，属正常）。

## 冷重启持久化
- 关闭游戏窗口，旧游戏进程退出；用同一 `/tmp/p123-forge-hud/game` 与 `/tmp/p123-forge-hud/state` 重新启动（`relaunch.log`、`relaunch.json`；`pgrep` 确认新 java 进程 pid 165023；`relaunch.json` 中 window.pid=160690 为隔离工具返回的陈旧字段，实际进程以 pgrep/日志为准）。
- 重新进入世界关键日志：
  - `[Nocturne] hud layout loaded /tmp/p123-forge-hud/state/hud.conf`
  - `[Nocturne] hud notice burst visible=1 pending=0` / `hud notices active=1 pending=0`（F12 触发通知，用于验证 Notifications 持久化位置）
  - `[Nocturne] hud editor open`（F7 重启后打开编辑器，`29-restarted-editor-open.png` 可见三个组件轮廓均位于保存后的坐标/尺寸）
  - Esc 取消：`[Nocturne] hud editor cancelled`，随后 `sha256(state/hud.conf) == sha256(hud.after.conf)` 未变。
- 截图 `27-restarted-inworld.png`（冷重启后 HUD：Keystrokes 304,164,80,68 位于右下；Potions 152,76,148,52 位于中上；已覆盖组件在各自保存位置）、`28-restarted-notice.png`（F12 通知出现在 Notifications 152,136,160,76 面板内）、`29-restarted-editor-open.png`（重启后 F7 编辑器轮廓确认三项布局持久化）。

## 日志/异常检查
- `forge-client.log`（首轮 142 行）、`relaunch.log`（重启 145 行）、`game.log`（131 行）：`FATAL 0`、`Exception 0`、`NullPointer/NPE 0`、`hud save failed 0`、`load failed 0`、`confirm-mismatch 0`、`write_rejected 0`、`world render unavailable 0`；`fault` 关键词仅命中 `default` 字样的启动日志，无真实 fault。
- 无 `frames.jsonl`；无模块/tick fault 日志。

## 通过 / 部分 / 未覆盖
- **PASS**：Forge 1.8.9 HUD 编辑器当前 7 个实际组件中，本次剩余 3 个（Keystrokes、Notifications、Potions）全部完成选中、移动、缩放、Ctrl+S 保存、冷重启持久化；`hud.conf` 读写正常；重启后编辑器轮廓与 HUD 渲染位置一致。
- **限制/未覆盖**：仅验证 Forge 1.8.9、当前 416×248 视口（1280×800 桌面/scale 3），不外推 Fabric、其他版本、多分辨率/窗口缩放或全组件像素 parity；未触发真实药水效果（Potions 显示 `No effects`，仅验证布局组件，未测药水内容渲染）；Notifications 内容仅通过 F12 Burst 通知在重启后验证，未在编辑中构造多条通知；本次未重测既有已覆盖的 Target/Inventory/ArrayList/Keybinds；未单组件分别冷重启（三个组件同一次冷重启全部保持）；未测 `.bak`（当前实现不生成）；编辑后 Esc 取消同时出现游戏暂停/自动保存日志，但不影响 `hud.conf` 未变的结果。

## 证据文件清单（`evidence/p12-hud-editor-remaining-forge-2027-01-02/`）
- `summary.md`（本文件）
- `launch.json`、`relaunch.json`、`00-launch.png`、`relaunch.png`
- `forge-client.log`、`relaunch.log`、`game.log`
- `hud.before.conf`、`hud.after.conf`、`hud-keybinds.before.conf`、`hud-keybinds.after.conf`
- `enable-ack.json`、`request`、`ack`、`runtime`、`latency.jsonl`、`hello`
- 截图：`09-inworld-hud-before-edit.png`（低分辨率预览）、`10-editor-open.png`、`11-keystrokes-selected.png`、`12-keystrokes-moved.png`、`13-keystrokes-resized.png`、`14-notifications-selected.png`、`15-notifications-moved.png`、`16-notifications-resized.png`、`17-potions-selected.png`、`18-potions-moved.png`、`19-potions-resized.png`、`20-after-f7-exit.png`、`27-restarted-inworld.png`、`28-restarted-notice.png`、`29-restarted-editor-open.png`

## 清理
- 隔离桌面已执行 `mcp-niri_cua_isolated desktop --action stop`，状态 `stopped`；`pgrep` 确认无 `p123-forge-hud`/`net.minecraft.launchwrapper.Launch`/Java 1.8.9 残留进程。
- 未修改产品源码/测试/文档，未 commit/push，未派生子代理；临时脚本仅位于 `/tmp/p123-forge-hud/`（`launch_cmd.sh`、`req.py`、`ctrl_s.sh`），证据目录外仅新增本次 evidence 文件。
