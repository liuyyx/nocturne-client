# 1. --overlay 覆盖窗口模式 结果（PASS）

启动：`NOCTURNE_STATE=/tmp/nocturne-prod/state NOCTURNE_GAME_DIR=/tmp/nocturne-prod/game NOCTURNE_SOFTWARE_GL=1 NOCTURNE_TRACE_INPUT=1 ./client.sh --overlay`，进入已有世界。

- 初始隐藏：`01-title-no-gui.webp`、`02-world-overlay-hidden.webp`；窗口列表仅 `Minecraft 1.8.9`，无 Nocturne GUI 窗口。PASS。
- 按住右 Shift（xdotool keydown Shift_R）：`03-shift-held-gui-2.webp`、`06-overlay-shown.webp`；窗口列表出现 `Nocturne · Controls` 且 focused。游戏未暂停：覆盖打开期间 `/tmp/nocturne-prod/game/frames.jsonl` 1.5s 增长 65536 字节（持续渲染）；game.log 记录 `focus=false shift=false overlay=true` 且 `grabbed=false`。PASS。
- 松开右 Shift（xdotool keyup Shift_R）：`08-shift-released-hidden.webp`，GUI 窗口消失、Minecraft focused，game.log 恢复 `focus=true ... grabbed=true`。PASS。
- 再显示后按 Esc：`09-esc-hidden.webp`，GUI 隐藏，game.log `21:42:08 overlay=true` → `21:42:09 focus=true overlay=false grabbed=true`，鼠标捕获恢复、游戏继续。PASS。
- 外观：
  - Fatality：`03-shift-held-gui-2.webp`（顶栏显示 DarkClient 切换按钮）。
  - Dropdown：`04-dropdown-theme-ok2.webp`（顶栏 Nocturne / EN / Reset UI / Reset Settings / Fatality，深色面板 + 绿色开关），可正常切换并渲染。
  - 偏差：Dropdown 的 Input 面板 Overlay key 显示 `Unbound`（虽然右 Shift 实际可用），疑似仅显示标签未绑定 token，不影响功能。
- 日志：`gui.log` 0 字节；`game.log` 无异常栈、无 `world tick/render unavailable`、无 `product trajectory read failed`；仅 FML 签名提示、Twitch/OpenAL 无声卡环境报错。日志副本：`gui.log`、`game.log`。

备注：测试中角色被僵尸击杀一次，点击 Respawn 后继续完成松开/按 Esc 与鼠标捕获验证；非覆盖模式缺陷。
