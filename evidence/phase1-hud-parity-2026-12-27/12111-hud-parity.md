# 1.21.11 共享 HudPresenter parity（2026-12-27）

- 当前 `1.21.11/probe.jar`（163582B，含 `HudPresenter`/`HudBindings`，旧 `HudOverlay` 仍编译未实例化）；1.21.11 缓存（Java 21、assets 29）+ `reference-1.21.1` 降级副本 + `PROBE_QUICKPLAY=1` + 临时 state `/tmp/p14-hp12111/state`（session `c7bb1e16-da82-45ad-ac70-3fb327d196fa`）；**未设 `NOCTURNE_FRAMES`**；Welcome→Continue 后入世 `(0.5,86,-5.5)`。
- 写 `state/runtime`（同 session UUID），request 打开 HUD 7 组件、关闭 names/worldEsp/worldTraj/worldOre 与模块。
- **PASS**：`12111-hud.png` 布局与 1.21.1/1.21.2 parity 一致：Target（`Player`、`HP 20/20 ARM ...`，FOOD 在窄面板被截断，同旧基线）、Keybinds 仅 `Menu RSHIFT`（无 F7/F9）、Potions `No effects`、Notifications `Name Tags enabled`、Inventory 9×4 网格、Keystrokes（W/A/S/D、LMB/RMB、Shift/SPC）、右上 ArrayList 面板存在（条目被教学 toast 遮挡）。
- `/effect give @s minecraft:speed 60 1` 后 `12111-hud-speed.png` 显示 `Speed II`；`names=false` 后 `12111-names-off.png` 显示 `Name Tags disabled`；`names=true` 后 `12111-names-on.png` 显示 `Name Tags enabled x2`。
- **ack/runtime token**：HUD 启用初始 `idle 79460808703891`（无目标/通知空）；names 通知切换后 `active 79475253473043`（有内容 active），语义合理。
- **无 frames.jsonl**：工作目录 `/tmp/tmp.hJW3tZJXAs` 未生成；日志 282 行；无 `world tick unavailable`/`world render unavailable`/`product trajectory read failed`/产品异常栈。

## 未覆盖
- Target 完整 FOOD 文本（窄面板截断，旧基线同）；ArrayList 条目文字（toast 遮挡）；准星实体 Target 切换；HUD 编辑器/F7；其他药水效果；1.21.11 模块与原生新建世界。

## 证据
`evidence/phase1-hud-parity-2026-12-27/`：`12111-hud-parity.md`、`12111-hud.png`、`12111-hud-speed.png`、`12111-names-off.png`、`12111-names-on.png`、`12111-launch.log`、`12111-state-info.txt`。
