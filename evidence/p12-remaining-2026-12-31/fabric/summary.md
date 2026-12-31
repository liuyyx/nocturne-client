# P12.3 Fabric 1.21.1 --overlay 内点击与 FRAMES（2026-12-31）

## 结论:PASS
- 物理 `Shift_R` 打开 overlay 稳定显示；真实点击（desk-input）`Name tags` 复选框→request/ack `names 27 false` 生效、`latency.jsonl` 增长；松开关闭，游戏不暂停；`NOCTURNE_FRAMES=1` 实际在**工作目录生成文件 `1`**（非 `frames.jsonl`），行数持续增长。

## 环境/构建/启动命令
- 严格仅隔离桌面 `mcp-niri_cua_isolated`；清理残留；不提交。
- 当前 jar：`~/.cache/nocturne-fabric-p00/1.21.1/probe.jar`（**296250 B**，sha256 `c7f236d5a9499b151000fd3e65283f8d89313fa8857f26d97b39ffecd0635eb9`）；GUI `gui/target/debug/nocturne-gui`（Dec 27 21:39）。
- 游戏启动：`env -u WAYLAND_DISPLAY -u NOCTURNE_FIXTURE DISPLAY=:3 XAUTHORITY=<root>/Xauthority NOCTURNE_FRAMES=1 NOCTURNE_STATE=/tmp/p12-rem-fabric/state TEST_SAVE=/tmp/p12-rem-fabric/save PROBE_JAR=.../probe.jar PROBE_QUICKPLAY=1 bash probe/fabric/run.sh ~/.cache/nocturne-fabric-p00/1.21.1`；工作目录 `/tmp/tmp.dPFSm8gkFD`（`launch.log` 首行 `Test instance:`）；19:14:13 进入世界 `(4.5,81,9.5)`；`NOCTURNE_FRAMES=1`。
- GUI 启动：`nocturne-gui --overlay`，环境 `DISPLAY=:3 + XAUTHORITY=<isolated>/Xauthority + WAYLAND_DISPLAY=wayland-1 + XDG_RUNTIME_DIR=<isolated>/run + NOCTURNE_STATE=NOCTURNE_GUI_STATE=/tmp/p12-rem-fabric/state`（按隔离桌面启动，避免继承宿主 DISPLAY；`gui.log` 仅 MESA DRI3 环境警告）。

## Overlay 内点击
- GUI 启动后会话 `a6695eea-b704-1615-7981-7e1aadb2c499`；初始 request/ack `hudInventory 26 true`；`overlay-key=RSHIFT`。
- xdotool 物理 `Shift_R` keydown → `hold=open 1890247442462`；`01-overlay-open.png`：全屏 Nocturne Visuals 页稳定显示（Name tags 勾选，125% 等）。
- 按住期间 desk-input 点击 `Name tags` 复选框 `(500,120)`：
  - request：`1 a6695eea-b704-1615-7981-7e1aadb2c499 names 27 false`
  - ack：`1 a6695eea-b704-1615-7981-7e1aadb2c499 names 27 false | 1892036722201`
  - `latency.jsonl` 大小 **2405 → 2492 字节**（增长）
  - `02-overlay-clicked.png`：复选框取消勾选，底部 `Saved · applied in game`。
- `Shift_R` keyup → `hold=closed 1893398242038`；`03-game-after.png`：overlay 隐藏、游戏正常世界无暂停菜单，toast `Name Tags disabled x2`；`launch.log` `Saving and pausing` 0。

## FRAMES 生成与计数
- `NOCTURNE_FRAMES=1`：`FrameLog` 将环境值作为目标文件名，实际生成 **工作目录 `/tmp/tmp.dPFSm8gkFD/1`**（非 `frames.jsonl`，state 目录也无 `frames.jsonl`）；`/tmp/p12-rem-fabric/state` 文件列表无 frames。
- 帧计数增长：该文件 712704 字节；连续 1.0s 读取行数 **2651 → 2894**（+243 行/秒，持续增长）；样本 JSONL `{"protocol":1,...}`；已复制为 `frames-workdir-file-1.jsonl`（完整文件）。
- 说明：若需传统文件名需设 `NOCTURNE_FRAMES=frames.jsonl`；本次按 `=1` 实测其真实路径/增长，工作目录外无帧文件。

## 日志/清理/未覆盖
- `FATAL` 0、`Exception` 18（离线 auth/缺 assets 环境告警）、`world render unavailable` 0；`confirm-mismatch`/`write_rejected`/`fault` 0；无旧双路径。
- `launch.log`/`launch.json`/`gui.log`/`gui.conf`/`request`/`ack`/`runtime`/`latency.jsonl`/`overlay-key`/`hold`/`frames-workdir-file-1.jsonl` 及 `01`–`03` 截图已保存；游戏/GUI/隔离桌面已停止，无残留；未提交。
- 未覆盖：仅点击 `Name tags` 复选框；未用 `NOCTURNE_FRAMES=frames.jsonl` 复测命名路径（按 `=1` 实测为 workdir 文件 `1`）；未测其他 GUI 控件/失焦自动隐藏/Esc 隐藏。

## 证据
`evidence/p12-remaining-2026-12-31/fabric/`：
`summary.md`、`launch.log`、`launch.json`、`gui.log`、`gui.conf`、`request`、`ack`、`runtime`、`latency.jsonl`、`overlay-key`、`hold`、`frames-workdir-file-1.jsonl`、`01-overlay-open.png`、`02-overlay-clicked.png`、`03-game-after.png`。
