# P15.1 其余锚点干净复现（Fabric 1.21.11 / 1.16.5，2026-12-27）

## 结论
- **Fabric 1.21.11：PASS**
- **Fabric 1.16.5：PASS**

两版本均在干净 state + 临时存档副本下启动，默认 Fatality 正常；物理 Right Shift 显示/保持覆盖 GUI；Name tags 关闭保存到 `gui.conf`；重启 GUI+游戏后 `names false` 恢复；离线世界正常渲染，无产品异常/崩溃/panic。

## 隔离桌面环境（严格仅隔离桌面）
- 所有 GUI/游戏/输入/截图仅在 `mcp-niri_cua_isolated` 内完成；未对宿主桌面发送任何输入、聚焦、剪贴板或截图：
  - XWayland `DISPLAY=:3`，`XAUTHORITY=/tmp/niri-cua-3lrdiyp1/Xauthority`
  - `WAYLAND_DISPLAY=wayland-1`，`XDG_RUNTIME_DIR=/tmp/niri-cua-3lrdiyp1/run`
  - `NIRI_SOCKET=/tmp/niri-cua-3lrdiyp1/run/niri.wayland-1.2163609.sock`
- 输入/截图：隔离 xdotool（物理 RShift）、隔离 Wayland desk-input（GUI 点击）、隔离 grim 截图、隔离 niri IPC 窗口检查。

## Fabric 1.21.11
- 干净 state `/tmp/p15.1-clean-12111/state`（启动前为空）；临时存档副本 `/tmp/p15.1-clean-12111/game/saves/Reference`（复制自 cache `reference-p00-20261219`，原存档未改）。
- 命令：GUI `gui/target/debug/nocturne-gui --overlay` + `TEST_SAVE=... PROBE_JAR=.../1.21.11/probe.jar PROBE_QUICKPLAY=1 bash probe/fabric/run.sh /home/liuyyx/.cache/nocturne-fabric-p00/1.21.11`；无 `NOCTURNE_FRAMES`/`NOCTURNE_FIXTURE`；Welcome 点 Continue 入世。
- 首次：无 `gui.conf`/`gui-ui.conf`；物理 Right Shift 显示覆盖 GUI（hold open、GUI focused、未暂停），`12111-01-default-fatality.png` 确认默认 Fatality；`request hudInventory 30 true` ack active。
- 修改：点击 Name tags 关闭，`gui.conf` 生成 `names false`（sha256 `d4cea13a7056e55f75927deafc0add27299b016cb4df7ac3094404ce9acd0263`），`12111-02-names-off.png`；释放 Shift 后 `12111-03-game-names-off.png` 显示 `Name Tags disabled`、ArrayList 无 Name Tags、游戏正常渲染。
- 重启恢复：kill GUI/游戏后同 state 重启并重新入世；`gui.conf` 仍 `names false`；物理 Right Shift 显示 `12111-04-restored.png`（Fatality、Name tags 未勾选）；`12111-05-game-restored.png` 游戏正常渲染。
- 日志：`12111-launch1/2.log` 均 `joined the game` 1，无 `world tick unavailable`/`world render unavailable`/`product trajectory read failed`/FATAL；Exception 25/ERROR 5 为既有离线认证/缺失资源/OpenAL 告警；`gui.log` 0 字节。

## Fabric 1.16.5
- 干净 state `/tmp/p15.1-clean-1165/state`（启动前为空）；临时存档副本 `/tmp/p15.1-clean-1165/game/saves/Reference`（复制自 `/tmp/p14-1165/save`，原存档未改）。
- 命令：GUI `--overlay` + `TEST_SAVE=... PROBE_JAR=.../1.16.5/probe.jar bash probe/fabric/1.16.5/run.sh /home/liuyyx/.cache/nocturne-fabric-p00/1.16.5`；无 `NOCTURNE_FRAMES`/`NOCTURNE_FIXTURE`；手动 Singleplayer → Reference → Play Selected World 入世。
- 说明：1.16.5 缓存使用 `mods/` 布局且无根 `fabric-api.jar`，按既有版本脚本 `probe/fabric/1.16.5/run.sh` 启动（通用 `probe/fabric/run.sh` 不适用于该缓存）。
- 首次：无 `gui.conf`/`gui-ui.conf`；物理 Right Shift 显示覆盖 GUI，`1165-01-default-fatality.png` 确认默认 Fatality；`request hudInventory 29 true` ack active。
- 修改：Name tags 关闭后 `gui.conf` 保存 `names false`（同 sha256 `d4cea13a…`），`1165-02-names-off.png`；释放 Shift 后 `1165-03-game-names-off.png` 显示 `Name Tags disabled`、游戏正常渲染。
- 重启恢复：kill GUI/游戏后同 state 重启并手动入世；`gui.conf` 仍 `names false`；物理 Right Shift 显示 `1165-04-restored.png`（Fatality、Name tags 未勾选）；`1165-05-game-restored.png` 游戏正常渲染。
- 日志：`1165-launch1/2.log` 均 `joined the game` 1，无 `world tick unavailable`/`world render unavailable`/`product trajectory read failed`/FATAL；Exception 1/ERROR 1 为既有离线/音频告警；`gui.log` 0 字节。

## 哈希（`hashes.txt`）
- 1.21.11 `probe.jar` 196744B `6338c203a2e31d8c…`；1.21.11 存档 `level.dat` `830dfdb7…`。
- 1.16.5 `probe.jar` 194608B `2f0a6705a79c2d60…`；1.16.5 存档 `level.dat` `a388e353…`。
- GUI 54211536B `3f07f836…`。

## 未覆盖/限制
- 每版本单次干净复现；仅验证 `Name tags` 一项设置，未遍历全部设置；1.16.5 手动进入世界，1.21.11 使用 `PROBE_QUICKPLAY` 经 Continue 入世；仅 Linux 隔离桌面软件 GL；离线认证/资源告警为环境既有。
- 已关闭游戏/GUI 并停止隔离桌面。

## 证据
`evidence/p15.1-clean-1.21.11-1.16.5-2026-12-27/`：
`summary.md`、`hashes.txt`、`state-before-12111.txt`、`state-before-1165.txt`、`12111-launch1.log`、`12111-launch2.log`、`1165-launch1.log`、`1165-launch2.log`、`12111-01-default-fatality.png`、`12111-02-names-off.png`、`12111-03-game-names-off.png`、`12111-04-restored.png`、`12111-05-game-restored.png`、`1165-01-default-fatality.png`、`1165-02-names-off.png`、`1165-03-game-names-off.png`、`1165-04-restored.png`、`1165-05-game-restored.png`、`12111-gui.conf`、`12111-gui.log`、`12111-request`、`12111-ack`、`12111-runtime`、`12111-hold`、`12111-overlay-key`、`12111-latency.jsonl`、`1165-gui.conf`、`1165-gui.log`、`1165-request`、`1165-ack`、`1165-runtime`、`1165-hold`、`1165-overlay-key`、`1165-latency.jsonl`。
