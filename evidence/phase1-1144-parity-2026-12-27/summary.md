# Fabric 1.14.4 全部 6 个共享 Presenter parity（2026-12-27）

## 配置
- 当前 `1.14.4/probe.jar`（228302B，含 World/Hud/KillAura/Scaffold/Stealer/InvManager 6 套 Presenter+Bindings；旧 6 Overlay 编译未实例化；`HudMixin` 生效）+ 1.14.4 缓存（Java 8）+ `1.21.1/reference-1.21.1` 降级副本 + 临时 state `/tmp/p14-par1144/state`（session `a41adc18-e479-4fc5-947f-2cfdedd91b1a`）；**未设 `NOCTURNE_FRAMES`**。
- 手动 Singleplayer→Reference→Play Selected World→`Load Anyway`（x≈0.31,y≈0.60）入世（`(7.5,73.0,23.5)`，`nameScale 100 fontHeight 9`）；`/effect clear @s`；在 `y=82` 铺石平台并 tp `(1.5,83,-1.5)` survival。

## 结果
- **HUD：PASS（ArrayList 未直接确认）** - `1144-hud.png`/`1144-hud-speed.png` 显示 Target（Player HP 20/20 ARM ...）、Keybinds 仅 `Menu RSHIFT`、Potions `No effects`→`Speed II`、Notifications（`Name Tags disabled` / `Name Tags enabled x2`）、Inventory 9×4 且实际堆叠数 `10/5/3`、Keystrokes；右上 ArrayList 被 1.14.4 教程 toast（Move with w,a,s,d）遮挡，`1144-hud-array.png` 行走后 toast 仍在，未直接确认文字。
- **World：PASS** - `1144-esp-on.png` 鸡青色 `Entity` 名牌 + 1px 青色细框；`1144-esp-off.png` 框消失、名牌保留；`1144-names-world-off.png` 两者均消失。`/setblock 1 84 2 minecraft:diamond_ore` → `marks=1 (1,84,2=diamond)`，`1144-ore-on.png` 见 `Diamond Ore` 标签+橙框；改 stone 后二次 `worldOre=true` 记录 `marks=0`，`1144-ore-cleared.png` 无框/标签；关闭 `world feature ore=false cleared`。雪球槽 4→`traj preview kind=SNOWBALL axis=z ticks=0 x=1.5 y=84.2081 z=-0.0328`，`1144-traj-on.png` 有终点框；切槽 5→`cleared (no throwable held)`。
- **KillAura：PASS（attack 行未输出）** - `1144-ka-log.txt`：先击杀遗留鸡 `id=735 ANIMAL`（动物目标开启），随后 `target id=967 category=MONSTER health=19.0 distance=1.7 candidates=1 esp=CIRCLE`；`damage id=967 health=18.0 -> 17.0 -> ... -> 12.0`；1.14.4 `KillAuraBindings.attack` 不打印 `killaura attack` 行，伤害递减证实命中；ack `active 93400964583057`；`1144-ka.png` 见僵尸粉色框；关闭 `state=disabled`、`1144-ka-disabled.png` 无框。
- **Scaffold：PASS** - `scaffoldDelay=1`、`scaffold=true` → `no_material`；给 stone 16 → `active`、`scaffold place x=1 y=82 z=1 slot=0 before=16 after=15 ok=true placed=1`；`/execute if block 1 82 1 minecraft:stone` 输出 `SCAFFOLD_STONE_OK`；关闭 `state=disabled`、按键 2 槽位恢复（`1144-scaffold-*.png`）。
- **Stealer：PASS** - `/replaceitem block 1 84 1 container.0 minecraft:diamond_sword 1` 成功；右键→`menu open rows=3 title=Chest chestCount=1 invCount=0`、`chest slot=0 diamond_sword count=1`、`take slot=0 ... count=1 window=1`、`close reason=no_eligible chestCount=0 invCount=1`；关闭后 emerald 开箱未取（`1144-stealer-disabled.png` 箱内 emerald 保留、背包空）、无 take 日志。
- **InvManager：PASS** - 主背包 `[dirt10, diamond5, dirt10, stone3]` + 热键栏 `dirt×5`（`/replaceitem entity`）；按 E → `invCount=33`、`plan moves=3 clicks=7`、`move index=1..3`、`sorted`、`after slot=0 dirt×5 / slot=9 dirt×20 / slot=10 stone×3 / slot=11 diamond×5`（合并、热键栏不变，`1144-invmanager.png`）；ack `active 93558689036741`；关闭 `stop reason=disabled`、ack idle `93559876052783`（`1144-invmanager-disabled.png`）。

## 异常/帧
- 工作目录 `/tmp/tmp.XbdQeQtEyb` 无 `frames.jsonl`；日志 3303 行；无 `world tick unavailable`/`world render unavailable`/`product trajectory read failed`/产品异常栈/mixin 错误（仅离线认证/缺失声音与降级告警）。

## 未覆盖
- HUD ArrayList 直接可见确认（教程 toast 遮挡）；KillAura `attack` 回调日志（1.14.4 Bindings 未打印；damage 已证实命中）；Stealer ack active 瞬间；Scaffold 连续多块；KillAura 玩家/动物专项；Stealer 大箱子/末影箱/创造背包；InvManager 创造背包/盔甲/药水；1.14.4 原生存档新建。

## 证据
`evidence/phase1-1144-parity-2026-12-27/`：`summary.md`、`1144-hud*.png`、`1144-names-*.png`、`1144-esp-*.png`、`1144-ore-*.png`、`1144-traj-*.png`、`1144-ka.png`、`1144-ka-disabled.png`、`1144-ka-log.txt`、`1144-scaffold-*.png`、`1144-scaffold-log.txt`、`1144-stealer-take.png`、`1144-stealer-disabled.png`、`1144-stealer-log.txt`、`1144-invmanager*.png`、`1144-world-log.txt`、`1144-modules-log.txt`、`1144-launch.log`。
