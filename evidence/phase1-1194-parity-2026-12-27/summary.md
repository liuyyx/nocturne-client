# Fabric 1.19.4 共享 WorldPresenter/HudPresenter parity（2026-12-27）

## 配置
- 当前 `1.19.4/probe.jar`（207831B，含 `WorldPresenter`/`WorldBindings`/`HudPresenter`/`HudBindings`；旧 `WorldOverlay` 已移至 legacy、旧 `HudOverlay` 编译未实例化；旧 4 模块仍旧 Overlay）；1.19.4 缓存 + `1.21.1/reference-1.21.1` 降级副本 + 临时 state `/tmp/p14-par1194/state`（session `0b8c544a-2375-40da-aff9-615466f00117`）；**未设 `NOCTURNE_FRAMES`**。
- 手动 Singleplayer→Reference→Play Selected World→`Downgrading a world is not supported`→`I know what I'm doing!` 加载；入世 `(-3.5,75.0,7.5)`，`nameScale 100 fontHeight 9`；随后在 `y=74` 铺石平台并 tp `(-3.5,75,0.5)` survival。

## HUD（PASS）
- `1194-hud.png` / `1194-hud-speed.png`：Target（`Player`、`HP 20/20 ARM ...`）、Keybinds **仅 `Menu RSHIFT`**、Potions `No effects`→`Speed II`、Inventory 9×4 网格且实际堆叠数 `10/5/3`（非 64）、Keystrokes（WASD/LMB/RMB/Shift/SPC）、Notifications 可见；`1194-hud-array.png` 在移动关闭教程 toast 后可见右上 ArrayList（`ESP`）与 `Name Tags enabled x2` 通知。
- `1194-names-off.png` 通知 `Name Tags disabled`；`1194-names-on.png` 通知 `Name Tags enabled x2`（画面右侧青色螺旋为原版 Speed II 药水粒子，非 mod；World 阶段已 `/effect clear @s`）。

## World（PASS）
- **names/worldEsp**：`1194-esp-on.png` 鸡显示青色 `Entity` 名牌 + 1px 青色细框；`1194-esp-off.png`（names=true/worldEsp=false）青框消失、名牌保留；`1194-names-world-off.png`（两者 false）名牌与框均消失。
- **worldOre**：`/setblock ~ ~1 ~2 minecraft:diamond_ore`（-5,76,2）→ `ores filter=all marks=1 (-5,76,2=diamond)`；`1194-ore-on.png` 矿石 1px 橙框；后退重拍 `1194-ore-label.png` 显示 `Diamond Ore` 标签与框；改 stone → `marks=0`，`1194-ore-cleared.png` 清除；关闭 → `world feature ore=false cleared`（`1194-ore-off.png`）。
- **worldTraj**：雪球槽 4 选中 → `traj preview kind=SNOWBALL axis=z ticks=0 x=-3.5000 y=76.1318 z=-1.2511`，`1194-traj-on.png` 显示雪球与青色终点框；切空槽 5 → `traj preview cleared (no throwable held)`，`1194-traj-cleared.png` 无终点框。
- ack 最终 `active 89638012905668`（names=true）；runtime 同 session；工作目录 `/tmp/tmp.adDj9jVY3t` 无 `frames.jsonl`；日志 420 行；无 `world tick unavailable`/`world render unavailable`/`product trajectory read failed`/产品异常栈（仅降级世界数据包 MapLike 非致命告警）。

## 未覆盖
- 多步飞行轨迹（雪球立即命中，ticks=0）；矿石射线遮挡/隐藏分支；自然生成实体路径；ESP 遮挡模式；1.19.4 KillAura/Scaffold/Stealer/InvManager（仍旧 Overlay，本次未测）；1.19.4 原生存档新建。

## 证据
`evidence/phase1-1194-parity-2026-12-27/`：`summary.md`、`1194-hud.png`、`1194-hud-speed.png`、`1194-hud-array.png`、`1194-names-off.png`、`1194-names-on.png`、`1194-esp-on.png`、`1194-esp-off.png`、`1194-names-world-off.png`、`1194-ore-on.png`、`1194-ore-label.png`、`1194-ore-cleared.png`、`1194-ore-off.png`、`1194-traj-on.png`、`1194-traj-cleared.png`、`1194-world-log2.txt`、`1194-log.txt`、`1194-launch.log`。
