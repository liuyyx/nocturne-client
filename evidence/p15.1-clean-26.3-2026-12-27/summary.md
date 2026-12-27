# P15.1 干净复现（Linux / Fabric 26.3，2026-12-27）

## 结论
**PASS** — 干净 state + 临时 game/存档副本启动成功；默认 Fatality 首屏正常；物理 Right Shift 显示/保持覆盖 GUI；切 Dropdown 后重启 GUI+游戏仍持久；Name tags 关闭保存到 `gui.conf`，再次重启后 Dropdown 与 Name tags=false 均恢复；离线世界正常渲染，无产品异常/崩溃/panic。

## 隔离桌面环境（仅隔离桌面）
- 所有 GUI/游戏/输入/截图仅在 `mcp-niri_cua_isolated` 隔离桌面内进行，未对宿主桌面发送任何输入、聚焦、剪贴板或截图操作：
  - XWayland `DISPLAY=:3`，`XAUTHORITY=/tmp/niri-cua-5ggwq8j_/Xauthority`
  - `WAYLAND_DISPLAY=wayland-1`，`XDG_RUNTIME_DIR=/tmp/niri-cua-5ggwq8j_/run`
  - `NIRI_SOCKET=/tmp/niri-cua-5ggwq8j_/run/niri.wayland-1.2153836.sock`
- 输入：物理 Right Shift 用隔离 `DISPLAY=:3` xdotool keydown/up；GUI 点击用隔离 Wayland `desk-input` 虚拟指针；截图用隔离 `grim`；窗口检查用隔离 niri IPC。

## 干净启动与命令
- 干净 state：`/tmp/p15.1-clean-263/state`（启动前为空，`state-before.txt`）；临时 game 存档副本：`/tmp/p15.1-clean-263/game/saves/Reference`（复制自 `/tmp/p14-263/save`，原存档未改）。
- 实际命令/env 见 `command.txt`：GUI `gui/target/debug/nocturne-gui --overlay` + `probe/fabric/run.sh /home/liuyyx/.cache/nocturne-fabric-p00/26.3`；未设 `NOCTURNE_FRAMES`/`NOCTURNE_FIXTURE`。
- 哈希（`hashes.txt`）：`probe.jar` 198418B sha256 `f768a7e94502ba90b00618cfa8691fafe5bf01ae7f36be76d99c4924e82162e4`；存档 `level.dat` `830dfdb7…`；GUI `3f07f836…`。
- 首次启动：GUI 先启动（仅生成 `gui.log/overlay-key/request/runtime`，无 `gui.conf`/`gui-ui.conf`/`ack`）；游戏经 Welcome→升级确认→进入世界，`request hudInventory 29 true`、`ack active`；无 `gui.conf`/`gui-ui.conf` 时默认 Fatality（`01-default-fatality.png`）。

## 验证步骤与结果
1. **默认 Fatality**：物理 Right Shift 显示覆盖 GUI（hold open、GUI focused、游戏未暂停），截图 `01-default-fatality.png` 确认 Fatality 顶部分类、左侧索引、三列分组、中央预览与底部工具条；`gui-ui.conf` 不存在。
2. **Dropdown 持久**：点击顶栏 `DarkClient`（1095,37）切 Dropdown，截图 `02-dropdown.png`；`gui-ui.conf` 写入 `shell Dropdown`。释放 Shift 隐藏，kill GUI/游戏后同 state 重启 GUI + `run.sh` 重新入世；物理 Right Shift 打开覆盖 GUI，截图 `03-dropdown-after-restart.png` 确认 Dropdown 持久，`gui-ui.conf` 仍 `shell Dropdown`。
3. **设置保存与恢复**：Dropdown 中点击 `Name tags`（190,135）关闭，`gui.conf` 生成并保存 `names false`（sha256 `d4cea13a7056e55f75927deafc0add27299b016cb4df7ac3094404ce9acd0263`），`latency.jsonl` 1 行（names rev30 ms11）；截图 `04-dropdown-names-off.png`；释放 Shift 后游戏画面 `05-game-names-off.png` 显示 `Name Tags disabled`、ArrayList 无 Name Tags、游戏正常渲染。
4. **再次重启恢复**：kill GUI/游戏后同 state 重启，重新入世；`gui.conf` 仍 `names false`、`gui-ui.conf` 仍 `shell Dropdown`；物理 Right Shift 打开覆盖 GUI 截图 `06-dropdown-restored-setting.png`（Dropdown、Name tags 未勾选）；释放后 `07-game-restored.png` 显示离线世界正常渲染、Name Tags 关闭、无异常。

## 日志与清理
- 三次入世均 `joined the game` 1；`launch1/2/3.log` 均无 `world tick unavailable`/`world render unavailable`/`product trajectory read failed`/FATAL；Exception 33/ERROR 9 为既有离线认证/缺失资源/Narrator/OpenAL 告警。
- `gui.log` 0 字节，无 panic/异常栈；游戏离线世界正常渲染（截图 05/07）。
- 已关闭游戏/GUI 并停止隔离桌面。

## 未覆盖/限制
- 单次干净复现样本；仅 Linux/Fabric 26.3 隔离桌面软件 GL；只修改并验证 `Name tags` 一个设置，未遍历全部设置；离线认证/资源告警为环境既有。

## 证据
`evidence/p15.1-clean-26.3-2026-12-27/`：
`summary.md`、`command.txt`、`state-before.txt`、`hashes.txt`、`launch1.log`、`launch2.log`、`launch3.log`、`01-default-fatality.png`、`02-dropdown.png`、`03-dropdown-after-restart.png`、`04-dropdown-names-off.png`、`05-game-names-off.png`、`06-dropdown-restored-setting.png`、`07-game-restored.png`、`gui.conf`、`gui-ui.conf`、`gui.log`、`request`、`ack`、`runtime`、`hold`、`overlay-key`、`latency.jsonl`。
