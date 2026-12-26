# Fabric 1.16.5 共享 WorldPresenter/HudPresenter parity（2026-12-27）

## 配置
- 当前 `1.16.5/probe.jar`（213439B，含 `WorldPresenter`/`HudPresenter`/`WorldBindings`/`HudBindings`；旧 `WorldOverlay`/`HudOverlay` 仍编译未实例化；旧 4 模块仍旧 Overlay）；1.16.5 缓存（Java 8、assets 1.16；缓存以 `mods/` 分拆 fabric-api jar，需用 `probe/fabric/1.16.5/run.sh`，通用 `run.sh` 因缺 `fabric-api.jar` 无法启动）+ `/tmp/p14-1165/save` + 临时 state `/tmp/p14-par1165/state`（session `349425db-e28a-4825-aafe-f865fa099375`）；**未设 `NOCTURNE_FRAMES`**。
- 启动：手动 Singleplayer→选存档→Play Selected World（1.16.5 无 quickplay）；入世 `(-51.5,81,-169.5)`，随后在 `y=99` 铺石平台并 tp `(0.5,100,0.5)` survival。

## HUD（PASS）
- `1165-hud.png`：Target（`Player`、`HP 20/20 ARM ...`，FOOD 窄面板截断）、Keybinds **仅 `Menu RSHIFT`**、Potions `No effects`、Notifications `Name Tags enabled`、Keystrokes（WASD/LMB/RMB/Shift/SPC）、Inventory 9×4 网格、右上 ArrayList 面板（被教学 toast 遮挡）。
- Inventory 实际数量：给 dirt 10 / diamond 5 / stone 3 后网格显示 `10`/`5`/`3`（非最大堆叠 64）。
- `/effect give @s minecraft:speed 60 1` 后 `1165-hud-speed.png` 显示 `Speed II`；`1165-names-off.png` 通知 `Name Tags disabled`；`1165-names-on.png` 通知 `Name Tags enabled x2`。

## World（部分异常，待复核）
- **names（PASS）**：`1165-esp-on.png` 鸡显示青色 `Entity` 名牌（左侧远处实体亦有名牌）；`1165-esp-off.png` 关闭后名牌消失；`1165-names-restored.png` 名牌重现。
- **worldEsp 细框（FAIL/待复核）**：`1165-esp-on.png` 未见鸡周围清晰的青色细框（仅名牌）；`1165-ore-on.png` 出现大面积半透明青色矩形块（覆盖天空/矿石周围，异常绘制），`1165-ore-cleared.png` 中消失。疑似 1.16.5 共享 Presenter/WorldBindings 的 ESP/ore 框坐标或 outline 适配回归，需排查。
- **worldOre 逻辑（日志 PASS）**：`/setblock ~ ~1 ~4 minecraft:diamond_ore`（0,101,4）→ `ores filter=all marks=1 [0,101,4=diamond]`；`1165-ore-on.png` 可见 `Diamond Ore` 标签与矿石周围橙色框（但同帧有上述青色异常块）；stone → `marks=0`；关闭 → `world feature ore=false cleared`。
- **worldTraj（PASS）**：雪球槽 4 选中 → `traj preview kind=SNOWBALL axis=z ticks=0 x=0.5000 y=101.1318 z=1.9489`，`1165-traj-on.png` 显示雪球与青色终点框；切槽 5 → `traj preview cleared (no throwable held)`（`1165-traj-cleared.png` 无框）。
- ack 最终 `idle 87819117862433`；工作目录 `/tmp/tmp.oaRBfsMJfL` 无 `frames.jsonl`；日志 134 行；无 `world tick unavailable`/`world render unavailable`/`product trajectory read failed`/产品异常栈。

## 未覆盖
- worldEsp 细框正常渲染复测；worldOre 异常青色块根因；多步轨迹/矿石遮挡/自然实体/ESP 遮挡；1.16.5 KillAura/Scaffold/Stealer/InvManager（仍旧 Overlay，本次未测）；1.16.5 原生新建世界。

## 证据
`evidence/phase1-1165-parity-2026-12-27/`：`summary.md`、`1165-hud.png`、`1165-hud-speed.png`、`1165-names-off.png`、`1165-names-on.png`、`1165-esp-on.png`、`1165-esp-off.png`、`1165-names-restored.png`、`1165-ore-on.png`、`1165-ore-cleared.png`、`1165-traj-on.png`、`1165-traj-cleared.png`、`1165-world-log.txt`、`1165-launch.log`。
