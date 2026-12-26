# Fabric 1.18.1 全部 6 个共享 Presenter parity（2026-12-27）

## 配置
- 当前 `1.18.1/probe.jar`（230541B，含 World/Hud/KillAura/Scaffold/Stealer/InvManager 6 套 Presenter+Bindings；旧 6 Overlay 编译未实例化）+ 1.18.1 缓存 + `1.21.1/reference-1.21.1` 降级副本 + 临时 state `/tmp/p14-par1181/state`（session `e733b1f3-3202-4caf-8eca-3fdecd5e1080`）；**未设 `NOCTURNE_FRAMES`**。
- 手动 Singleplayer→Reference→Play→旧版本警告 `I know what I'm doing!`→Experimental Settings `I know what I'm doing!` 双确认入世（`nameScale 100 fontHeight 9`）；`/effect clear @s`；在 `y=82` 铺石平台并 tp `(1.5,83,-1.5)` survival。

## 结果
- **HUD：PASS** - `1181-hud.png`/`1181-hud-speed.png` 显示 Target（Player HP 20/20 ARM ...）、Keybinds 仅 `Menu RSHIFT`、Potions `No effects`→`Speed II`、Notifications（`Name Tags disabled` / `Name Tags enabled x2`）、Inventory 9×4 且实际堆叠数 `10/5/3`、Keystrokes；`1181-hud-array.png` 行走后可见右上 ArrayList（`Name Tags`）。
- **World：PASS** - `1181-esp-on.png` 鸡青色 `Entity` 名牌 + 1px 青色细框；`1181-esp-off.png` 框消失、名牌保留；`1181-names-world-off.png` 两者均消失。`/setblock 1 84 2 minecraft:diamond_ore` → `marks=1 (1,84,2=diamond)`，`1181-ore-on.png` 见 `Diamond Ore` 标签+橙框；stone→`marks=0`，`1181-ore-cleared.png` 清除；关闭 `world feature ore=false cleared`。雪球槽 4→`traj preview kind=SNOWBALL axis=z ticks=0 ...`，`1181-traj-on.png` 有终点框；切槽 5→`cleared (no throwable held)`。
- **KillAura：PASS（attack 日志未输出）** - `1181-ka-log.txt`：`state=active`、`target id=853 category=MONSTER health=19.0 distance=1.7 candidates=1 esp=CIRCLE`；`damage id=853 health=18.0 -> 17.0 -> ... -> 11.0`；1.18.1 `KillAuraBindings.attack` 不打印 `killaura attack` 行（旧 Overlay 才打印），伤害递减证实命中；ack `active 91571328673775`；`1181-ka.png` 见僵尸粉色框；关闭 `state=disabled`、`1181-ka-disabled.png` 无框。
- **Scaffold：PASS** - `scaffoldDelay=1`、`scaffold=true` → `no_material`；给 stone 16 → `active`、`scaffold place x=1 y=82 z=1 slot=0 before=16 after=15 ok=true placed=1`；`/execute if block 1 82 1 minecraft:stone` 输出 `SCAFFOLD_STONE_OK`；关闭 `state=disabled`、按键 2 槽位恢复（`1181-scaffold-*.png`）。
- **Stealer：PASS** - `/item replace block 1 84 1 container.0 with minecraft:diamond_sword 1` 成功；右键→`menu open rows=3 title=Chest chestCount=1 invCount=0`、`chest slot=0 diamond_sword count=1`、`take slot=0 ... count=1 window=1`、`close reason=no_eligible chestCount=0 invCount=1`；关闭后 emerald 开箱未取（`1181-stealer-disabled.png` 箱内 emerald 保留、背包空）、无 take 日志。
- **InvManager：PASS** - 主背包 `[dirt10, diamond5, dirt10, stone3]` + 热键栏 `dirt×5`；按 E → `invCount=33`、`plan moves=3 clicks=7`、`move index=1..3`、`sorted`、`after slot=0 dirt×5 / slot=9 dirt×20 / slot=10 stone×3 / slot=11 diamond×5`（合并、热键栏不变，`1181-invmanager.png`）；ack `active 91720600272767`；关闭 `stop reason=disabled`、ack idle `91721640097520`（`1181-invmanager-disabled.png`）。

## 异常/帧
- 工作目录 `/tmp/tmp.gFaCQAyaLK` 无 `frames.jsonl`；日志 5845 行；无 `world tick unavailable`/`world render unavailable`/`product trajectory read failed`/产品异常栈（仅缺失声音与降级 MapLike 非致命告警）。

## 未覆盖
- KillAura `attack` 回调日志（1.18.1 Bindings 未打印；damage 已证实命中）；Stealer ack active 瞬间；Scaffold 连续多块；KillAura 玩家/动物目标；Stealer 大箱子/末影箱/创造背包；InvManager 创造背包/盔甲/药水；1.18.1 原生存档新建。

## 证据
`evidence/phase1-1181-parity-2026-12-27/`：`summary.md`、`1181-hud*.png`、`1181-names-*.png`、`1181-esp-*.png`、`1181-ore-*.png`、`1181-traj-*.png`、`1181-ka.png`、`1181-ka-disabled.png`、`1181-ka-log.txt`、`1181-scaffold-*.png`、`1181-scaffold-log.txt`、`1181-stealer-take.png`、`1181-stealer-disabled.png`、`1181-stealer-log.txt`、`1181-invmanager*.png`、`1181-world-log.txt`、`1181-modules-log.txt`、`1181-launch.log`。
