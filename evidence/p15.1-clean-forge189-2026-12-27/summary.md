# P15.1 Forge 1.8.9 干净复现 + 首次无存档启动（2026-12-27）

## 结论
- **Forge 1.8.9 干净复现：PASS**
- **首次无存档启动：PASS（无自定义新建引导，但 vanilla Create New World 可手动创建并进入，默认 Fatality/RSHIFT/设置保存正常）**

## 隔离桌面环境（严格仅隔离桌面）
- 所有 GUI/游戏/输入/截图仅在 `mcp-niri_cua_isolated` 内完成；未对宿主桌面发送任何输入、聚焦、剪贴板或截图：
  - XWayland `DISPLAY=:3`，`XAUTHORITY=/tmp/niri-cua-fa16dyji/Xauthority`
  - `WAYLAND_DISPLAY=wayland-1`，`XDG_RUNTIME_DIR=/tmp/niri-cua-fa16dyji/run`
  - `NIRI_SOCKET=/tmp/niri-cua-fa16dyji/run/niri.wayland-1.2170392.sock`
- 输入：隔离 xdotool（物理 RShift/标题/菜单点击）、隔离 Wayland desk-input（GUI 点击）；截图：隔离 grim；窗口检查：隔离 niri IPC。

## 1. Forge 1.8.9 干净复现（save-source 副本）
- 干净 state `/tmp/p15.1-clean-forge189/state`（启动前为空，`state-before.txt`）；临时 game `/tmp/p15.1-clean-forge189/game`，`saves/save-source` 复制自 `/tmp/nocturne-prod/game/saves/save-source`（原存档未改；`level.dat` sha256 `070677518d893ee8…`）。
- 实际命令/env（`command.txt`）：`NOCTURNE_STATE=/tmp/p15.1-clean-forge189/state NOCTURNE_GAME_DIR=/tmp/p15.1-clean-forge189/game ./client.sh --overlay`，未设 `NOCTURNE_FRAMES`/`NOCTURNE_FIXTURE`；`probe/forge189/run.sh --product` 首次构建 `game/mods/nocturne-probe.jar`（212662B sha256 `e50b9ac121c8c937…`）；GUI sha256 `3f07f836…`。
- 首次启动：state 无 `gui.conf`/`gui-ui.conf`；标题界面正常（Minecraft 1.8.9）；Singleplayer → save-source 入世（`joined the game` 1）；物理 Right Shift 显示/保持覆盖 GUI（hold open、GUI focused），`forge-01-default-fatality.png` 确认默认 Fatality；`request hudInventory 28 true` ack active。
- Dropdown：点击顶栏 `DarkClient` 切 Dropdown，`gui-ui.conf` 写入 `shell Dropdown`，`forge-02-dropdown.png`；kill 旧进程后同 state/game 重启 `client.sh --overlay` 重新入世；物理 Right Shift 打开覆盖 GUI，`forge-03-dropdown-after-restart.png` 确认 Dropdown 持久。
- 设置保存/恢复：Dropdown 中关闭 Name tags，`gui.conf` 生成 `names false`（sha256 `d4cea13a7056e55f75927deafc0add27299b016cb4df7ac3094404ce9acd0263`），`forge-04-names-off.png`；释放后 `forge-05-game-names-off.png` 显示 `Name Tags disabled`、ArrayList 无 Name Tags、离线世界正常渲染。
- 再次重启：同 state/game 重启并重新入世；`gui.conf` 仍 `names false`、`gui-ui.conf` 仍 `shell Dropdown`；物理 Right Shift 显示 `forge-06-restored.png`（Dropdown、Name tags 未勾选）；释放后 `forge-07-game-restored.png` 游戏正常渲染。
- 日志：`forge-client1/2/3.log` 均 `joined the game` 1；无 `world tick unavailable`/`world render unavailable`/`product trajectory read failed`/FATAL；Exception 0，ERROR 3 为既有离线/音频告警；`gui.log` 0 字节。

## 2. 首次无存档启动
- 空 state `/tmp/p15.1-clean-forge189-nosave/state`（`nosave-state-before.txt`）；临时 game `/tmp/p15.1-clean-forge189-nosave/game`，`saves/` 为空；同样 `client.sh --overlay` 隔离桌面启动（无 FRAMES/FIXTURE）。
- 行为：标题界面正常显示，无崩溃/异常/panic；**无自定义新建世界引导**（保持 vanilla 标题与隐藏 GUI），`nosave-01-title.png`；Singleplayer 世界列表为空并显示 vanilla `Create New World` 按钮，`nosave-02-world-list.png`。
- 手动新建：点击 Create New World → 默认名 `New World`、Survival，`nosave-03-create-world.png`；创建并进入世界成功（`joined the game` 1，`saves/New World/level.dat` 生成，sha256 `d793a882898bfbea…`），`nosave-04-world.png` 离线新世界正常渲染。
- 验证：物理 Right Shift 显示默认 Fatality 覆盖 GUI（`nosave-05-fatality.png`）；关闭 Name tags 保存 `gui.conf`（`names false`，`nosave-06-names-off.png`）；`gui.log` 0 字节；`nosave-client.log` 无产品异常/FATAL，Exception 0，ERROR 3 为既有离线/音频告警。

## 未覆盖/限制
- 首次无存档时产品没有自定义新建世界引导（仅 vanilla Create New World 路径），未伪造引导；未验证自动创建世界。
- 单次干净复现样本；仅验证 `Name tags` 设置；仅 Linux 隔离桌面；离线认证/音频 ERROR 3 为环境既有；临时存档副本未污染原存档。
- 已关闭游戏/GUI 并停止隔离桌面。

## 证据
`evidence/p15.1-clean-forge189-2026-12-27/`：
`summary.md`、`command.txt`、`state-before.txt`、`nosave-state-before.txt`、`hashes.txt`、`forge-client1.log`、`forge-client2.log`、`forge-client3.log`、`nosave-client.log`、`forge-01-default-fatality.png`、`forge-02-dropdown.png`、`forge-03-dropdown-after-restart.png`、`forge-04-names-off.png`、`forge-05-game-names-off.png`、`forge-06-restored.png`、`forge-07-game-restored.png`、`nosave-01-title.png`、`nosave-02-world-list.png`、`nosave-03-create-world.png`、`nosave-04-world.png`、`nosave-05-fatality.png`、`nosave-06-names-off.png`、`clean-gui.conf`、`clean-gui-ui.conf`、`clean-gui.log`、`clean-game.log`、`clean-request`、`clean-ack`、`clean-runtime`、`clean-hold`、`clean-overlay-key`、`clean-latency.jsonl`、`nosave-gui.conf`、`nosave-gui.log`、`nosave-game.log`、`nosave-request`、`nosave-ack`、`nosave-runtime`、`nosave-hold`、`nosave-overlay-key`、`nosave-latency.jsonl`。
