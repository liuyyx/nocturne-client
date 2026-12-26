# Fabric 1.20.6 共享 WorldPresenter/HudPresenter parity（2026-12-27）

## 配置
- 当前 `1.20.6/probe.jar`（205342B，含 `WorldPresenter`/`HudPresenter`/`WorldBindings`/`HudBindings`；旧 `WorldOverlay` 仍编译未实例化；`HudOverlay` 不在 jar 中；其他模块仍旧 Overlay）；1.20.6 缓存（Java 21、assets 16）+ `reference-1.21.1` 降级副本 + `PROBE_QUICKPLAY=1` + 临时 state `/tmp/p14-par1206/state`（session `9fcfcccd-5ddc-4a1c-8f41-770b37b32d6b`）；**未设 `NOCTURNE_FRAMES`**。
- 启动：Welcome→Continue → 降级警告 `I know what I'm doing!`（x≈0.69,y≈0.64）→ 入世 `(-8.5,72,-1.5)`。

## HUD（PASS）
- request 打开 HUD 7 组件、关闭 names/worldEsp/worldTraj/worldOre 与模块。
- `1206-hud.png`：Target（`Player`、`HP 20/20 ARM ...`，FOOD 在窄面板截断同旧基线）、Keybinds **仅 `Menu RSHIFT`**（旧 1.20.6 基线含 HUD editor F7 / Language F9，本次共享 HudPresenter 已移除）、Potions `No effects`、Notifications `Name Tags enabled`、Keystrokes（WASD/LMB/RMB/Shift/SPC）、Inventory 9×4 网格、右上 ArrayList 面板（条目被教学 toast 遮挡）。
- **Inventory 数量**：给 dirt 10 / diamond 5 / stone 3 后 `1206-hud.png` 网格显示实际堆叠数 `10`/`5`/`3`（非最大堆叠 64）；旧 1.20.6 HUD 基线未覆盖物品数量显示。
- `/effect give @s minecraft:speed 60 1` 后 `1206-hud-speed.png` 显示 `Speed II`。
- `names=false` 后 `1206-names-off.png` 显示 `Name Tags disabled`；`names=true` 后 `1206-names-on.png` 显示 `Name Tags enabled x2`。

## World（PASS）
- 关闭 HUD、置 `names=true`、`worldEsp=true`；清空区域并 `/summon minecraft:chicken ~ ~1 ~3 {NoAI:1b}`：`1206-esp-on.png` 鸡显示青色 `Entity` 名牌 + 青色细框；`worldEsp=false`+`names=false` 后 `1206-esp-off.png` 框/标签消失；恢复 `names=true` 后 `1206-names-restored.png` 标签重现、框不出现。
- **worldOre**：`/setblock -9 73 2 minecraft:diamond_ore` → `ores filter=all marks=1 [-9,73,2=diamond]`；`1206-ore-on.png` 显示 `Diamond Ore` 标签与橙/青框；改 stone → `marks=0`（`1206-ore-cleared.png`）；关闭 → `world feature ore=false cleared`。
- **worldTraj**：`/give @s minecraft:snowball 16`（因背包已有 dirt/diamond/stone，雪球位于槽 4）选槽 4 → `traj preview kind=SNOWBALL axis=z ticks=0 x=-8.5000 y=73.2595 z=-0.0228`，`1206-traj-on2.png` 显示雪球与青色终点框；切槽 5 → `traj preview cleared (no throwable held)`（`1206-traj-cleared2.png` 无框）。
- ack 最终 `idle 86130215418563`；工作目录 `/tmp/tmp.POY3rbyew8` 无 `frames.jsonl`；日志 409 行；无 `world tick unavailable`/`world render unavailable`/`product trajectory read failed`/产品异常栈。

## 差异/未覆盖
- 差异：Keybinds 不再显示 F7/F9（新设计）；Inventory 显示实际堆叠数（已确认 10/5/3）；默认未写 FrameLog（旧测试设了 NOCTURNE_FRAMES 才有 frames.jsonl）。
- 未覆盖：多步轨迹（ticks=0）；矿石遮挡/隐藏；自然生成实体；ESP 遮挡模式；ArrayList 完整条目与 Target FOOD 文本；1.20.6 KillAura/Scaffold/Stealer/InvManager（仍旧 Overlay）；1.20.6 原生新建世界。

## 证据
`evidence/phase1-1206-parity-2026-12-27/`：`summary.md`、`1206-hud.png`、`1206-hud-speed.png`、`1206-names-off.png`、`1206-names-on.png`、`1206-esp-on.png`、`1206-esp-off.png`、`1206-names-restored.png`、`1206-ore-on.png`、`1206-ore-cleared.png`、`1206-traj-on2.png`、`1206-traj-cleared2.png`、`1206-ore-traj-log.txt`、`1206-traj-log.txt`、`1206-launch.log`、`1206-state-info.txt`。
