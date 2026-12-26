# Fabric 1.21.6 全部 6 个共享 Presenter parity（2026-12-27）

## 配置
- 当前 `1.21.6/probe.jar`（219218B，含 KillAura/Scaffold/Stealer/InvManager/World/Hud 的 Presenter+Bindings；旧 5 Overlay 仍编译未实例化；无 `HudOverlay`）+ 1.21.6 缓存 + `reference-1.21.1` 降级副本 + `PROBE_QUICKPLAY=1` + 临时 state `/tmp/p14-par1216/state`（session `4442b8f7-c1b1-4294-b311-9b024a2ee1bd`）；**未设 `NOCTURNE_FRAMES`**；Welcome→Continue 入世 `(-2.5,81,8.5)`。

## HUD（PASS）
- `1216-hud.png`：Target（`Player`、`HP 20/20 ARM ...`，FOOD 窄面板截断同旧基线）、Keybinds 仅 `Menu RSHIFT`（无 F7/F9）、Potions `No effects`、Notifications `Name Tags enabled`、Inventory 9×4 网格、Keystrokes（WASD/LMB/RMB/Shift/SPC）、右上 ArrayList 面板（被教学 toast 遮挡）。
- Inventory 实际数量：给 dirt 10 / diamond 5 / stone 3 后网格显示 `10`/`5`/`3`（非最大堆叠 64）。
- `/effect give @s minecraft:speed 60 1` 后 `1216-hud-speed.png` 显示 `Speed II`；`1216-names-off.png` 通知 `Name Tags disabled`；`1216-names-on.png` 通知 `Name Tags enabled x2`。

## World（PASS）
- 关闭 HUD、置 `names/worldEsp=true`；清空并 `/summon minecraft:chicken ~ ~1 ~2 {NoAI:1b}`：`1216-esp-on.png` 鸡显示青色 `Entity` 名牌+青色细框；`1216-esp-off.png`（worldEsp=false+names=false）框/标签消失；`1216-names-restored.png` 标签重现、框不出现。
- **worldOre**：`/setblock ~ ~1 ~4 minecraft:diamond_ore`（-3,82,12）→ `ores filter=all marks=1 [-3,82,12=diamond]`，`1216-ore-on.png` 显示 `Diamond Ore` 标签与橙/青框；stone → `marks=0`（`1216-ore-cleared.png`）；关闭 → `world feature ore=false cleared`。
- **worldTraj**：雪球位于槽 4，选槽 4 → `traj preview kind=SNOWBALL axis=z ticks=0 x=-2.5000 y=82.2595 z=9.9772`，`1216-traj-on.png` 有青色终点框；切槽 5 → `traj preview cleared (no throwable held)`（`1216-traj-cleared.png` 无框）。

## 四模块（在 y=99 平台，PASS）
- **KillAura**：`state=active`；`target id=647 category=MONSTER health=20.0 distance=1.699999988079071 candidates=1 esp=CIRCLE`；`attack before=20.0 after=20.0`；`damage 19.06 → 18.50835`；`target cleared`；ack `active 87067028578857`；`1216-killaura-esp.png` 燃烧僵尸周围粉色 ESP 框；`killAura=false` 后 `state=disabled`、`1216-killaura-disabled.png` 无粉框。
- **Scaffold**：`scaffoldDelay=1`、`scaffold=true`；无材料 `state=no_material`；给 stone 并清空 `(0,99,1)` 后 `state=active`，日志 `scaffold place x=0 y=99 z=1 slot=0 before=10 after=9 ok=true placed=1`（槽 0 已有 dirt×10 被优先选用，故计数 10→9；目标方块已放置），二次 `before=9 after=8 ok=true placed=1`；关闭后 `state=disabled`、快捷栏恢复槽 2（`1216-scaffold.png`、`1216-scaffold-disabled.png`）。注：本次未单独执行 `execute if block` 校验方块类型。
- **Stealer**：`stealer=true`；箱子放 diamond_sword 1 后右键：`menu open rows=3 title=Chest` → `take slot=0 item=minecraft.diamond_sword count=1 window=1` → `close reason=no_eligible chestCount=0 invCount=49`（背包含既有物品）；界面自动关闭（`1216-stealer-menu.png`/`1216-stealer-closed.png`）；禁用后 `enabled=false`，emerald 开箱未取（`1216-stealer-disabled.png`）。
- **InvManager**：`invManagerDelay=50`、`invManager=true`；生存背包 `[dirt10, diamond5, dirt10, stone3]` + 热键栏 dirt×5；按 E：`menu open invCount=33`、`plan moves=3 clicks=7`、`move 1/3 slots=11,9`、`2/3 slots=12,10,12`、`3/3 slots=12,11`、`sorted moves=3 clicks=7`、`after` slot0 dirt×5（热键栏不变）、slot9 dirt×20、slot10 stone×3、slot11 diamond×5；关闭后 `enabled=false`、`stop reason=disabled`（`1216-invmanager.png`、`1216-invmanager-disabled.png`）。

## 汇总/未覆盖
- 工作目录 `/tmp/tmp.QPUfcQ9GBl` 无 `frames.jsonl`；日志 552 行；无 `world tick unavailable`/`world render unavailable`/`product trajectory read failed`/产品异常栈。
- 未覆盖：多步轨迹/矿石遮挡/自然实体/ESP 遮挡；KillAura 玩家/动物/ESP 关闭/CPS 精确值；Scaffold 随机延迟/四象限/黑名单/方块类型校验；Stealer 末影箱/大箱子/背包满/连续多取；InvManager 创造背包/分类排序；各模块独立 ack 轮询未逐项落盘（KillAura ack active、InvManager stop reason=disabled 已记录）；1.21.6 原生新建世界。

## 证据
`evidence/phase1-1216-parity-2026-12-27/`：`summary.md`、`1216-hud.png`、`1216-hud-speed.png`、`1216-names-off.png`、`1216-names-on.png`、`1216-esp-on.png`、`1216-esp-off.png`、`1216-names-restored.png`、`1216-ore-on.png`、`1216-ore-cleared.png`、`1216-traj-on.png`、`1216-traj-cleared.png`、`1216-killaura-esp.png`、`1216-killaura-zombie.png`、`1216-killaura-disabled.png`、`1216-scaffold.png`、`1216-scaffold-disabled.png`、`1216-stealer-menu.png`、`1216-stealer-closed.png`、`1216-stealer-disabled.png`、`1216-invmanager.png`、`1216-invmanager-disabled.png`、`1216-world-log.txt`、`1216-modules-log.txt`、`1216-launch.log`。
