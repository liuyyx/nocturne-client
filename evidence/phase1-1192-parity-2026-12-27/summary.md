# Fabric 1.19.2 全部 6 个共享 Presenter parity（2026-12-27）

## 配置
- 当前 `1.19.2/probe.jar`（221563B，含 World/Hud/KillAura/Scaffold/Stealer/InvManager 6 套 Presenter+Bindings；旧 5 Overlay 编译未实例化；无旧 `WorldOverlay`）+ 1.19.2 缓存 + `1.21.1/reference-1.21.1` 降级副本 + 临时 state `/tmp/p14-par1192/state`（session `c4ca234e-b926-43cb-b4af-4a7eab72d900`）；**未设 `NOCTURNE_FRAMES`**。
- 手动 Singleplayer→Reference→Play Selected World→`Downgrading a world is not supported`→`I know what I'm doing!` 入世（`nameScale 100 fontHeight 9`）；request 关闭模块，`/effect clear @s`；在 `y=82` 铺石平台并 tp `(1.5,83,-1.5)` survival。

## 结果
- **HUD：PASS（ArrayList 未直接确认）** - `1192-hud.png`/`1192-hud-speed.png` 显示 Target（Player HP 20/20 ARM ...）、Keybinds 仅 `Menu RSHIFT`、Potions `No effects`→`Speed II`、Notifications（`Name Tags disabled` / `Name Tags enabled x2`）、Inventory 9×4 且实际堆叠数 `10/5/3`、Keystrokes；右上 ArrayList 被 1.19.2 教程 toast（Move with WASD）遮挡，未直接确认（未额外行走消除 toast）。
- **World：PASS** - `1192-esp-on.png` 鸡青色 `Entity` 名牌 + 1px 青色细框；`1192-esp-off.png` 框消失、名牌保留；`1192-names-world-off.png` 两者均消失。`/setblock 1 84 2 minecraft:diamond_ore` → `marks=1 (1,84,2=diamond)`，`1192-ore-on.png` 见 `Diamond Ore` 标签+橙框；stone→`marks=0`，`1192-ore-cleared.png` 清除；关闭 `world feature ore=false cleared`。雪球槽 4→`traj preview kind=SNOWBALL axis=z ticks=0 x=1.5000 y=84.2081 z=-0.0328`，`1192-traj-on.png` 有终点框；切槽 5→`cleared (no throwable held)`。
- **KillAura：PASS** - `1192-ka-log.txt`：首次目标为世界遗留鸡 `id=483 category=ANIMAL health=4.0`（动物目标开启）并击杀；随后 `target id=644 category=MONSTER health=18.0 distance=1.3725 candidates=1 esp=CIRCLE`、`attack id=644 before=18.0 after=18.0`、`damage 17.44835 -> 16.669151`；ack `active 90696255174457`；`1192-ka.png` 见粉色框；关闭 `state=disabled`、`1192-ka-disabled.png` 无框。
- **Scaffold：PASS** - `scaffoldDelay=1`、`scaffold=true` → `no_material`；给 stone 16 → `active`；首次受残留僵尸阻挡未放置，清僵尸后 `scaffold place x=1 y=82 z=1 slot=1 before=16 after=15 ok=true placed=1`，`/execute if block 1 82 1 minecraft:stone` 输出 `SCAFFOLD_STONE_OK`；关闭 `state=disabled`、按键 2 槽位恢复（`1192-scaffold-*.png`）。
- **Stealer：PASS** - `/item replace block 1 84 1 container.0 with minecraft:diamond_sword 1` 成功；右键→`menu open rows=3 title=Chest chestCount=1 invCount=0`、`chest slot=0 diamond_sword count=1`、`take slot=0 ... count=1 window=1`、`close reason=no_eligible chestCount=0 invCount=1`；关闭后 emerald 开箱未取（`1192-stealer-disabled.png` 箱内 emerald 保留、背包空）、无 take 日志。
- **InvManager：PASS** - 主背包 `[dirt10, diamond5, dirt10, stone3]` + 热键栏 `dirt×5`；按 E → `invCount=33`、`plan moves=3 clicks=7`、`move index=1..3`、`sorted`、`after slot=0 dirt×5 / slot=9 dirt×20 / slot=10 stone×3 / slot=11 diamond×5`（合并、热键栏不变，`1192-invmanager.png`）；ack `active 90883531027366`；关闭 `stop reason=disabled`、ack idle `90884575124265`（`1192-invmanager-disabled.png`）。

## 异常/帧
- 工作目录 `/tmp/tmp.3sBm3hvuAx` 无 `frames.jsonl`；日志 5882 行；无 `world tick unavailable`/`world render unavailable`/`product trajectory read failed`/产品异常栈（仅 1.19.2 资源缺失 warning 与降级 MapLike 非致命告警）。

## 未覆盖
- HUD ArrayList 直接可见确认（教程 toast 遮挡）；Scaffold 连续多块；Stealer ack active 瞬间未采样；KillAura 玩家/动物专项（仅顺带击杀鸡）；Stealer 大箱子/末影箱/创造背包；InvManager 创造背包/盔甲/药水；1.19.2 原生存档新建。

## 证据
`evidence/phase1-1192-parity-2026-12-27/`：`summary.md`、`1192-hud.png`、`1192-hud-speed.png`、`1192-names-off.png`、`1192-names-on.png`、`1192-esp-on.png`、`1192-esp-off.png`、`1192-names-world-off.png`、`1192-ore-on.png`、`1192-ore-cleared.png`、`1192-traj-on.png`、`1192-traj-cleared.png`、`1192-ka.png`、`1192-ka-disabled.png`、`1192-ka-log.txt`、`1192-scaffold-*.png`、`1192-scaffold-log.txt`、`1192-stealer-take.png`、`1192-stealer-disabled.png`、`1192-stealer-log.txt`、`1192-invmanager.png`、`1192-invmanager-disabled.png`、`1192-world-log.txt`、`1192-modules-log.txt`、`1192-launch.log`。
