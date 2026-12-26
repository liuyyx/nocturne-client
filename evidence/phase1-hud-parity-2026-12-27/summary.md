# Phase 1 共享 HudPresenter parity（1.21.1 / 1.21.2，2026-12-27）

## 配置
- 1.21.1：`probe.jar` 164079B（含 `HudPresenter`/`HudBindings`，旧 `HudOverlay` 仍编译未实例化）+ 1.21.1 缓存 + `reference-1.21.1` + `PROBE_QUICKPLAY=1` + 临时 state `/tmp/p14-hp1211/state`（session `447beddf-7c01-4700-8268-785cce28ecf2`）；未设 `NOCTURNE_FRAMES`。
- 1.21.2：`probe.jar` 164077B（同结构）+ 1.21.2 缓存 + `/tmp/nocturne-1212-mapped` + 同存档 + quickplay + 临时 state `/tmp/p14-hp1212/state`（session `07a9f312-fbd5-41d7-aa36-7b5c7f934ec7`）；未设 `NOCTURNE_FRAMES`。
- 两版本均写 `state/runtime`（同 session UUID），request 打开 HUD 7 组件、关闭 names/worldEsp/worldTraj/worldOre 与模块。

## 结果：两版本均 PASS（parity 一致）
- **HUD 布局**：1.21.1 `1211-hud.png`、1.21.2 `1212-hud.png` 一致：Target（`Player`、`HP 20/20 ARM ...`；FOOD 在窄面板内被截断，与旧 1.21.1 基线 `evidence/fabric-hud-1.21.1-2026-12-26/01-hud.png`/`07-hud-final.png` 表现相同）；Keybinds 仅 `Menu RSHIFT`（已无 F7/F9）；Potions `No effects`；Notifications `Name Tags enabled`；Inventory 9×4 网格；Keystrokes（W/A/S/D、LMB/RMB、Shift/SPC）；右上 ArrayList 面板存在（条目被原版教学 toast 遮挡）。
- **Potions**：`/effect give @s minecraft:speed 60 1` 后两版本 `1211-hud-speed.png`/`1212-hud-speed.png` 均显示 `Speed II`。
- **Notifications**：`names=false` 后 `*-names-off.png` 显示 `Name Tags disabled`；`names=true` 后 `*-names-on.png` 显示 `Name Tags enabled x2`。
- **runtime token/ack**：两版本 HUD 刚启用时为 `idle`（1.21.1 `79038222676508`、1.21.2 `79222715311453`，无目标/通知空）；names 通知切换后为 `active`（1.21.1 `79114724044146`、1.21.2 `79240971792213`），符合「有内容 active、空 idle」语义；target 无准星实体时 Target 面板回退显示玩家自身（旧行为），ack 初始 idle。
- **默认无 FrameLog**：两版本工作目录（`/tmp/tmp.T9ykamP6Ck`、`/tmp/tmp.edQjKytT5E`）均无 `frames.jsonl`。
- 日志：1.21.1 380 行、1.21.2 376 行；无 `world tick unavailable`/`world render unavailable`/`product trajectory read failed`/产品异常栈。

## 未覆盖/备注
- Target 的 `FOOD` 文本在窄面板被截断（旧基线同现象，未确认完整 FOOD 文本）；ArrayList 条目文字被教学 toast 遮挡；HUD 编辑器拖拽/F7；其他药水效果；准星实体目标时 Target HUD 切换（本次仅自身回退）；1.21.1/1.21.2 模块（killAura/scaffold/stealer/invManager）与原生新建世界。

## 证据
`evidence/phase1-hud-parity-2026-12-27/`：`summary.md`、`1211-hud.png`、`1211-hud-speed.png`、`1211-names-off.png`、`1211-names-on.png`、`1212-hud.png`、`1212-hud-speed.png`、`1212-names-off.png`、`1212-names-on.png`、`1211-launch.log`、`1212-launch.log`、`1211-state-info.txt`、`1212-state-info.txt`。
