# R3 Forge 产品 HUD 共享 HudPresenter 真机验证（2026-12-28）

## 结论
- **产品 jar 重建：PASS** — `/tmp/r3hud/forge/game/mods/nocturne-probe.jar`，**323932 B**，2026-12-28 21:16:37，sha256 `d454ca176651619aea8ee8d20a121eefd6ce7a9942f5800c83cb16a133d2fdbd`；含 `HudOverlay.class`、`HudBindings.class`、`HudPresenter.class`、`HudCapabilities*.class`（与 `/tmp/nocturne-r3-hud-fix2/forge-game/mods/nocturne-probe.jar` 同大小 323932B、sha `a7a76e9f...`；差异来自重建 zip 时间戳）。
- **HUD 渲染（7 组件中 6 项可见）：PASS（Target 未捕获）** — Keybinds、ArrayList、Keystrokes、Potions、Notifications、Inventory 均渲染；`hud product mode target=real-player`、`hud enabled`、`hud potions active=1`、`hud inventory occupied=2 total=19`、`hud notices active=1 pending=0`。
- **HUD 编辑器：PASS** — F7 open、G 切换、R reset、方向键 nudge、Ctrl+S 保存（`hud.conf`/`hud-keybinds.conf` 落盘）、重开 F7 保存、再次 F7+Esc 日志 `hud editor cancelled`；无崩溃。
- **离世/重进：PASS** — 离世日志 `world left; cleared world features`、`hud left world: cleared target/inventory`，ack 变 `not-ready`（无 active）；重进同存档 ack `active`，HUD 自动恢复（`hud inventory occupied=2 total=19`、`13-reenter-hud.png`），`hud.conf`/`hud-keybinds.conf` 保留。
- 无 `frames.jsonl`、`FATAL` 0、`Exception` 0、`world render unavailable` 0、`world tick unavailable` 0。

## 环境/命令
- 严格仅隔离桌面 `mcp-niri_cua_isolated`（先 stop 清理；未提交/未改源码）；`client.sh --overlay`，临时 state `/tmp/r3hud/forge/state`、临时 game `/tmp/r3hud/forge/game`（`新的世界` 副本为 Reference）；未设 FRAMES/FIXTURE/WORLD_ALIGN；入世后 `pkill nocturne-gui --overlay` 避免 request 竞争。会话 `92b2b1cb-7bb7-8ee9-f659-02b8ab2e0060`。
- 场景：Respawn 后 `/gamemode 1`（creative 防摔）、`/tp NocturneTest -454.5 101 -1333.5 0 5`、`/give stone 16`、`/give apple 3`、`/effect NocturneTest 1 120 1`；世界为原生存档（含野生 Pig/Rabbit）。注：`/fill` 坐标越界失败、`/summon Pig` 报 `Unable to summon object`，故使用世界原有生物样本；一次前期死亡后重开场景（旧 `01` 已覆盖）。

## 关键日志/截图
- 全开：7 项 `hud*` 经 request 置 true（ack `hudTarget 29 true` 等）；`03-target-notice.png` 显示 Keybinds（Menu RSHIFT/HUD editor F7/Language F9）、ArrayList（Ore ESP/ESP）、Potions（Speed II）、Notifications（`ESP enabled x2`）、Inventory（16/3）、Keystrokes（WASD/LMB/RMB/Shift/SPC）；`hud notices active=1`；`worldEsp=false→true` 触发通知。Target HUD 面板在准星未命中实体时未显示（多次对准野生 Pig 未捕获；Forge Target 仅 `target != null` 时绘制，无 self 面板），见未覆盖。
- 全关：`05-hud-all-off.png` 7 项 HUD 全部消失，world ESP/names 仍正常。
- 编辑器：F7 → `hud editor open`，`06-editor-open.png` 显示 7 个组件边框与底部提示 `F7 save Esc cancel R reset G toggle [ ] layer arrows nudge drag/resiz...`；`G` → `hud toggle target_hud=true`；方向键后 `07-editor-nudged.png`；`R` → `hud layout reset`；方向键微调；`Ctrl+S` → `hud saved /tmp/r3hud/forge/state/hud.conf`（`08-editor-saved.png`）；再按 F7 → `hud saved` + `hud editor saved`；再 F7 打开 + Esc → `hud editor cancelled`（`10`、`11`）。`hud.conf` 267B、`hud-keybinds.conf` 94B（含 `bind editor HUD editor F7`）已保存至证据。
- 离世/重进：Esc→Save and Quit（`12-pause.png`、`12-title.png`）→ ack `hudInventory 53 true | not-ready`；重进后 `ack active`、HUD 恢复（`13-reenter-hud.png`），无重复双画/异常。
- 最终 ack `hudInventory 53 true | active`（重进后）；`request`/`ack`/`runtime`/`latency.jsonl`/`game.log`/`forge-client.log`/`gui.log`/`hud.conf`/`hud-keybinds.conf`/`launch.json` 已保存。

## 未覆盖/偏差
- **Target HUD 未捕获**：Forge 未显示 self 回退面板，测试中未能把准星稳定落到野生实体上，故无 Target（准星目标）截图；Fabric 侧同场景可显示 Player self，需确认 Forge `HudBindings.target()` 是否符合“准星目标/self”规格。
- 可选键位改名 F8 测试未执行（`hud-keybinds.conf` 中 editor=F7 已保存；未改 F8 重启）。
- 编辑器拖动鼠标/缩放未测（仅方向键微调）；未测 `[ ]` 层级；未逐一验证 `hud.conf` 数值变化（文件存在+日志 reset/saved）。
- 世界无自建平台/召唤实体（命令受限），使用原生存档野生生物。

## 证据
`evidence/r3-hud-2026-12-28/forge/`：
`summary.md`、`forge-client.log`、`game.log`、`gui.log`、`01-hud-all.png`、`02-aim.png`、`03-target-notice.png`、`04-target.png`、`05-hud-all-off.png`、`06-editor-open.png`、`07-editor-nudged.png`、`08-editor-saved.png`、`09-editor-cancelled.png`、`10-editor-reopen.png`、`11-editor-cancelled.png`、`12-pause.png`、`12-title.png`、`13-reenter-hud.png`、`hud.conf`、`hud-keybinds.conf`、`request`、`ack`、`runtime`、`latency.jsonl`、`overlay-key`、`launch.json`。
