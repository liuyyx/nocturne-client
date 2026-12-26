# Fabric 26.3 共享 WorldPresenter/HudPresenter parity（2026-12-27）

## 配置
- 当前 `26.3/probe.jar`（218152B，含 `WorldPresenter`/`HudPresenter`/`HudBindings`/`WorldBindings`，旧 `WorldOverlay`/`HudOverlay` 仍编译未实例化；其他模块仍为旧 Overlay）；26.3 缓存（Java 25、assets 34）+ `/tmp/p14-263/save`（P00 盔甲架世界，经 `TEST_SAVE` 复制）+ `PROBE_QUICKPLAY=1` + 临时 state `/tmp/p14-par263/state`（session `f18a284c-34a2-44cb-8c84-40789684b015`）；**未设 `NOCTURNE_FRAMES`**；Welcome→Continue → 升级确认 `I Know What I'm Doing!`（x≈0.69,y≈0.62）→ 入世 `(0.5,4,0.5)`。
- 26.3 聊天粘贴无尾换行，命令发送不加 BackSpace（否则会截掉末字符）。

## HUD（PASS）
- 写 `state/runtime`（同 session UUID），request 打开 HUD 7 组件、关闭 names/worldEsp/worldTraj/worldOre 与模块。
- `263-hud.png`：Target（`NocturneTest`、`HP 20/20 ARM ...`，FOOD 窄面板截断同旧基线）、Keybinds 仅 `Menu RSHIFT`（无 F7/F9）、Potions `No effects`、Notifications `Name Tags enabled`、Inventory 9×4 网格、Keystrokes（W/A/S/D、LMB/RMB、Shift/SPC）、右上 ArrayList（`Name Tags` 条目可见于 toast 下）。
- `/effect give @s minecraft:speed 60 1`（命令因 26.3 粘贴截断末位 `1` 实际为 Speed I）后 `263-hud-speed.png` 显示 `Speed 0:59`。
- `names=false` 后 `263-names-off.png` 显示 `Name Tags disabled`（P00 标签消失）；`names=true` 后 `263-names-on.png` 显示 `Name Tags enabled x2`（标签恢复）。
- ack：初始 `idle 84554299762286` → names 切换后 `active 84571425875800`，语义合理。

## World（PASS）
- 关闭 HUD、置 `names=true`、`worldEsp=true`；`/tp @s 0.5 4 0.5 0 15`、`/summon minecraft:chicken 0.5 4 3.5 {NoAI:1b}`：`263-esp-on.png` 鸡显示青色名牌 `Chicken`（26.x 显示实际实体名，非通用 `Entity`）+ 青色细框；P00 fixture `Right`/`Left` 标签与框亦正常。
- 关闭 `worldEsp` 与 `names` 后 `263-esp-off.png` 鸡框/标签消失（仅余 fixture 框）；恢复 `names`（`worldEsp` 仍关）后 `263-ore-cleared.png` 中 `Chicken` 标签重现、无框。
- **worldOre**：`worldOre=true` 后日志 `ores filter=all marks=3 [2,9,-5=redstone, 3,10,-5=redstone, 3,11,-4=redstone]`（P00 既有红石矿）；`/setblock 0 5 3 minecraft:diamond_ore` 后 `marks=4 [0,5,3=diamond, ...]`，`263-ore-on.png` 显示 `Diamond Ore` 标签与橙/青框；改 stone 后 `marks=3`（`263-ore-cleared.png` 无矿石框/标签）；关闭后 `world feature ore=false cleared`。
- **worldTraj**：`/give @s minecraft:snowball 16` 选槽 1 后日志 `traj preview kind=SNOWBALL axis=z ticks=0 x=0.5000 y=5.1318 z=1.9489`，`263-traj-on.png` 石方块处有青色终点框；切槽 2 后 `traj preview cleared (no throwable held)`（`263-traj-cleared.png` 无框）。
- ack 最终 `idle 84633980292725`；工作目录 `/tmp/tmp.irbRimvBj5` 无 `frames.jsonl`；日志 477 行；无 `world tick unavailable`/`world render unavailable`/`product trajectory read failed`/产品异常栈。

## 未覆盖
- 多步飞行轨迹（雪球立即命中，ticks=0）；矿石遮挡/隐藏；自然生成实体；ESP 遮挡模式；26.3 KillAura/Scaffold/Stealer/InvManager（仍为旧 Overlay）；26.3 原生新建世界。

## 证据
`evidence/phase1-263-parity-2026-12-27/`：`summary.md`、`263-hud.png`、`263-hud-speed.png`、`263-names-off.png`、`263-names-on.png`、`263-esp-on.png`、`263-esp-off.png`、`263-ore-on.png`、`263-ore-cleared.png`、`263-traj-on.png`、`263-traj-cleared.png`、`263-ore-log.txt`、`263-traj-log.txt`、`263-launch.log`、`263-state-info.txt`。
