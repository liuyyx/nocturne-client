# P12.3 HUD 编辑器 Keystrokes/Notifications 干净默认布局真机 - Forge 1.8.9（2026-12-31）

## 结论:PASS
- 干净默认布局（无 `hud.conf`）下：Keystrokes 真实拖动+右下角缩放保存为 **316,164,60,48**；Notifications 真实拖动+右下角缩放保存为 **152,76,164,80**；Ctrl+S 保存、F7 重开与**重启游戏**加载均保持，无崩溃/异常。

## 环境/构建
- 严格仅隔离桌面 `mcp-niri_cua_isolated`；清理残留；不提交；无 FRAMES/FIXTURE/GUI。
- 复用当前源码重建 jar `/tmp/p12-rem3-arrow/game/mods/nocturne-probe.jar`（**442660 B**，sha256 `0b8e73c2d02c326749aca51605721cb9f7523666fc501f5d10255cd509c54a38`）→ `/tmp/p12-rem3-hud/game/mods/`；独立 game/state/存档副本（初始无 `hud.conf`/`hud-keybinds.conf`）；`probe/forge189/run.sh --product` + `NOCTURNE_SOFTWARE_GL=1`。
- 启动日志 `hud layout loaded defaults`，viewport **416×248**；进入世界后 creative、先 tp 再铺 y120 地板、survival+resistance；request 开启 HUD 7 组件（names/worldEsp 关闭）。

## 坐标公式与操作（screen_x = mx*3, screen_y = my*3+2）
- 默认布局：keystrokes **336,182,72,58**；notifications **133,54,150,66**（不重叠）。
- **Keystrokes**（先拖动再缩放）：
  - 拖动 center 屏幕 (1116,635)→(1056,575)（逻辑 -20,-20）→ x316,y162；
  - 右下角缩放 handle (1152,650)→(1116,614)（逻辑 -12,-12）→ w60,h46（snap4）；
  - 最终 `hud.conf`：**keystrokes 316 164 60 48 1 6**（x -20、y -18、w -12、h -10，snap4 对齐；z=6 因选中 raise）。
- **Notifications**（先拖动再缩放）：
  - 拖动 center 屏幕 (624,263)→(684,323)（逻辑 +20,+20）→ x153,y74；
  - 右下角缩放 handle (894,410)→(930,446)（逻辑 +12,+12）→ w162,h78（snap4）；
  - 最终 `hud.conf`：**notifications 152 76 164 80 1 7**（x +19、y +22、w +14、h +14，snap4 对齐；z=7）。
- 保存：Ctrl+S（持续 Control_L 0.2s + s 0.3s）→ 日志 `[Nocturne] hud saved /tmp/p12-rem3-hud/state/hud.conf`；`02-edited.png` 显示 Notifications 面板扩大并右移、Keystrokes 面板上移左移缩小；`01-default-editor.png` 为修改前默认。
- 重新打开：F7 退出再 F7 打开（`03-reopen.png`）显示已保存布局；**重启游戏**（同 gameDir/state，19:53:54 logged in，`relaunch.log` 日志 `hud layout loaded /tmp/p12-rem3-hud/state/hud.conf`）后 F7 打开（`04-restarted.png`）：Keystrokes/Notifications 位置与尺寸保持不变，`hud.conf` 内容一致（其余组件默认值不变）。

## 日志/清理/未覆盖
- `FATAL` 0、`Exception` 0、`world render unavailable` 0、无 `frames.jsonl`；无 confirm-mismatch/write_rejected/fault；无旧双路径。
- `forge-client.log`/`relaunch.log`/`game.log`/`hud.conf`/`hud-keybinds.conf`/`request`/`ack`/`runtime`/`latency.jsonl`/`launch.json`/`relaunch.json` 及 `01`–`04` 截图已保存；游戏与隔离桌面已停止，无残留；未提交。
- 未覆盖：仅验证 Keystrokes 与 Notifications（其他组件沿用之前证据）；未叠加非法配置（见 forge-hud 证据）；未测 F8/层序/隐藏等按键（见 forge/forge-fix2 证据）；未测多分辨率。

## 证据
`evidence/p12-remaining3-2026-12-31/hud/`：
`summary.md`、`forge-client.log`、`relaunch.log`、`game.log`、`hud.conf`、`hud-keybinds.conf`、`request`、`ack`、`runtime`、`latency.jsonl`、`launch.json`、`relaunch.json`、`01-default-editor.png`、`02-edited.png`、`03-reopen.png`、`04-restarted.png`。
