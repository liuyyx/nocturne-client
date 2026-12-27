# P14.4 rerun — Forge 1.8.9 scoreboard/HUD screenshot (PASS)

## 环境
- 同一 Forge 1.8.9 场景与 `nocturne-probe.jar`；临时 state `/tmp/p14.4-rerun/state`；`names=true`、`worldEsp=true`、HUD 7 组件开启，模块关闭。
- 原版计分板：`/scoreboard objectives add test dummy Test`、`/scoreboard objectives setdisplay sidebar test`、`/scoreboard players set Nocturne test 1`；聊天：`/say Nocturne sidebar chat hotbar check`。
- F2 原图 `1920×1080`：`scoreboard-hud.png`。

## 观察
- 原版右侧 sidebar 正常显示 `Test / Nocturne 1`，未被任何 HUD 面板覆盖或改写。
- 原版左下聊天栏显示命令回执与 `/say` 消息，未被覆盖。
- 原版底部快捷栏（9 格 + 选中框 + 饥饿值）正常显示，未被 Keystrokes/Inventory 面板遮挡。
- HUD 同时可见：Keybinds（Menu RSHIFT / HUD editor F7 / Language F9）、Potions（No effects）、ArrayList（Name Tags / ESP）、Inventory 网格、Keystrokes；`Left`/`Right` ArmorStand 显示青色 ESP 框与名牌，`Hidden` 被石墙遮挡不显示。
- Target HUD 未显示：准星落在中央石墙而非实体（无目标实体）；不影响本项 sidebar/chat/hotbar 结论。

## 证据
`evidence/p14.4-rerun-2026-12-27/scoreboard-hud.png`；日志 `launch.log`、`game.log`。

## 未覆盖
- 未验证 sidebar 动态分数变化/多行；未验证聊天输入框打开态截图。
