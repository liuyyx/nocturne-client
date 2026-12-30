# P12.3 Fabric 1.21.1 --overlay 焦点抖动复测（2026-12-30）

## 结论:PASS
- 按 r3 focus 方式，用 **xdotool 物理 `Shift_R` keydown 保持 1.9s 再 keyup**（非 mcp key down）：`hold` 从 `closed` → `open ...` 后全程保持 open，无 open→closed 抖动；GUI overlay 在 650ms/1300ms 截图均稳定全屏显示；松开后 `hold=closed`，overlay 隐藏、焦点回游戏、无暂停菜单；`Saving and pausing` 计数 0，无 FATAL/render unavailable/frames。

## 环境/构建
- 严格仅隔离桌面 `mcp-niri_cua_isolated`；清理残留；不提交；无 FRAMES/FIXTURE。
- `/tmp/nocturne-r4-fix/fabric/1.21.1/probe.jar` → `/tmp/p12-ovfocus-1211/probe.jar`，**296250 B**，sha256 `c7f236d5a9499b151000fd3e65283f8d89313fa8857f26d97b39ffecd0635eb9`（核实匹配）。
- 独立 save 副本（`/tmp/p12-ovfocus-1211/save`）+ 临时 state；`probe/fabric/run.sh ~/.cache/nocturne-fabric-p00/1.21.1` + `PROBE_QUICKPLAY=1`；进入世界（21:51:04，`(-3.5,75,8.5)`），ack 会话 `509740e1-09cc-c2cf-b017-1613a4229e19`。
- 外置 GUI：`gui/target/debug/nocturne-gui --overlay`，**按隔离桌面环境启动**：`DISPLAY=:3` + `XAUTHORITY=/tmp/niri-cua-*/Xauthority` + `WAYLAND_DISPLAY=wayland-1` + `XDG_RUNTIME_DIR=/tmp/niri-cua-*/run`，`NOCTURNE_STATE=NOCTURNE_GUI_STATE=/tmp/p12-ovfocus-1211/state`；`overlay-key=RSHIFT`；`gui.log` 仅 MESA DRI3 环境警告（无 panic）。

## 物理 Shift_R 时序/证据
- 起始 `hold=NONE`；`xdotool keydown Shift_R` 后轮询（40ms）：
  - `hold` 序列：`(0, NONE)` → `(80ms, open 7775405471509)`，之后整个 1.8–1.9s 保持 `open`，无 `closed` 抖动。
  - 650ms 截图 `11-overlay-held-650ms.png`：全屏 Nocturne overlay（Visuals / Rendering: Name tags、Name size 125%、Frame style Solid；底部 `Right Shift overlay`、`Saved · running in game`），游戏窗口在后方。
  - 1300ms 截图 `12-overlay-held-1300ms.png`：overlay 仍稳定显示，无闪烁/关闭。
  - `keyup Shift_R` 后 `hold=closed ...`；`13-game-after-release.png`：overlay 消失，直接回到正常游戏世界/HUD（Player 20/20 等），无暂停菜单。
- 游戏未暂停：`launch.log` 中 `Saving and pausing` 0；无 FATAL、`world render unavailable` 0、Exception 18（离线 auth/缺 assets 环境告警）、无 `frames.jsonl`（未设 FRAMES，未做帧计数；以无暂停日志与前后截图确认未暂停/未退世界）。
- 过程诊断：本轮前几次 GUI 启动因继承非隔离 `DISPLAY`，GUI 窗口未出现在隔离桌面（`hold` 虽 open 但截图仅游戏，`01`–`10` 为诊断）；按隔离桌面 `DISPLAY=:3`/`XAUTHORITY` + Wayland 环境启动后一次 PASS（`11`–`13`）。

## 清理/未覆盖
- `launch.log`、`launch.json`、`gui.log`、`gui-trace.log`、`request`/`ack`/`runtime`/`latency.jsonl`/`overlay-key`/`hold` 及 `00`–`13` 截图已保存；游戏/GUI/隔离桌面已停止，无残留；未提交。
- 未覆盖：本轮仅验证物理 RSHIFT 保持显示/松开隐藏/不暂停/焦点回游戏；未在 overlay 内点击 Toggle（独立窗口已完成 Stealer GUI 点击验证）；未启用 FRAMES 做帧率/帧计数测量；未测窗口失焦自动隐藏与 Esc 隐藏路径。
- 与旧记录关系：早期 `p12-gui-stealer-2026-12-30/1211/` 的 `--overlay` 失败记录为测试启动/输入环境差异（非产品焦点抖动）；xdotool 物理 `Shift_R` 复测 PASS，见本目录。

## 证据
`evidence/p12-gui-stealer-2026-12-30/1211-overlay-focus/`：
`summary.md`、`launch.log`、`launch.json`、`gui.log`、`gui-trace.log`、`request`、`ack`、`runtime`、`latency.jsonl`、`overlay-key`、`hold`、`00-ingame.png`、`11-overlay-held-650ms.png`、`12-overlay-held-1300ms.png`、`13-game-after-release.png`（`01`–`10` 为诊断启动截图）。
