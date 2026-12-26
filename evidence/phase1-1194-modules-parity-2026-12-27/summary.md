# Fabric 1.19.4 共享 KillAura/Scaffold/Stealer/InvManager Presenter parity（2026-12-27）

## 配置
- 当前 `1.19.4/probe.jar`（207831B，含 6 个共享 Presenter/Bindings；旧 4 Overlay 未实例化）+ 1.19.4 缓存 + `1.21.1/reference-1.21.1` 降级副本 + 临时 state `/tmp/p14-mod1194/state`（session `afdce3a1-91ef-4b87-809a-4d4f6b69977d`）；**未设 `NOCTURNE_FRAMES`**。
- 手动 Singleplayer→Reference→Play Selected World→`Downgrading a world is not supported`→`I know what I'm doing!` 入世（`nameScale 100 fontHeight 9`）；request 关闭 HUD/World 与全部模块，`/effect clear @s`；在 `y=74` 铺石平台并 tp `(-3.5,75,0.5)` survival。

## 结果
- **KillAura：PASS** - `1194-ka-log.txt`：`killaura enabled=true`/`state=active`；`target id=309 category=MONSTER health=20.0 distance=1.8076 candidates=1 esp=CIRCLE`；`attack id=309 before=20.0 after=20.0`；`damage ... 19.06 -> 18.50835`，`target cleared`；ack `active 89951531313777`；`1194-ka.png` 见僵尸周围粉色框；关闭 `state=disabled`，`1194-ka-disabled.png` 无框。
- **Scaffold：PASS** - 关闭 KillAura；`scaffoldDelay=1`、`scaffold=true` → `state=no_material`；给 stone 16 → `state=active`、`scaffold place x=-4 y=74 z=1 slot=1 before=16 after=15 ok=true placed=1`；`/execute if block -4 74 1 minecraft:stone` 输出 `SCAFFOLD_STONE_OK`；关闭 `state=disabled`，按键 2 后槽位恢复（`1194-scaffold-no-material.png`/`1194-scaffold-on.png`/`1194-scaffold-disabled.png`）。
- **Stealer：PASS** - `stealerEnderChest=false`、`stealer=true`；箱子 `(-4,76,1)` 用 `/item replace block -4 76 1 container.0 with minecraft:diamond_sword 1` 成功；右键 → `menu open rows=3 title=Chest chestCount=1 invCount=0`、`chest slot=0 item=minecraft.diamond_sword count=1`、`take slot=0 ... count=1 window=1`、`close reason=no_eligible chestCount=0 invCount=1`（`1194-stealer-take.png` 界面关闭、剑入背包）；ack `idle 90029722393720`；关闭后放 emerald 右键，`1194-stealer-disabled.png` 箱子打开且 emerald 未取、无 take 日志。
- **InvManager：PASS** - `invManagerDelay=50`、`invManager=true`；主背包 `[dirt10, diamond5, dirt10, stone3]` + 热键栏 `dirt×5`（`/item replace entity`）；按 E → `menu open invCount=33`、`plan moves=3 clicks=7`、`move index=1..3`、`sorted moves=3 clicks=7`、`after slot=0 dirt×5 / slot=9 dirt×20 / slot=10 stone×3 / slot=11 diamond×5`（合并、热键栏不变，`1194-invmanager.png`）；ack `active 90085446464835`；关闭 `stop reason=disabled`、ack `idle 90096946416367`（`1194-invmanager-disabled.png`）。

## 异常/帧
- 工作目录 `/tmp/tmp.aabPOaBIDy` 无 `frames.jsonl`；日志 588 行；无 `world tick unavailable`/`world render unavailable`/`product trajectory read failed`/产品异常栈（仅降级 MapLike 非致命告警）。

## 未覆盖
- Stealer ack `active` 窗口仅 1 tick，未单独采样（仅 idle 与 menu/take/close 日志）；Scaffold 连续多块/无材料二次切换；KillAura 玩家/动物目标与随机 CPS；Stealer 大箱子/末影箱/创造背包；InvManager 创造背包/盔甲/药水；1.19.4 原生存档新建。

## 证据
`evidence/phase1-1194-modules-parity-2026-12-27/`：`summary.md`、`1194-ka.png`、`1194-ka-disabled.png`、`1194-ka-log.txt`、`1194-scaffold-no-material.png`、`1194-scaffold-on.png`、`1194-scaffold-disabled.png`、`1194-scaffold-log.txt`、`1194-stealer-take.png`、`1194-stealer-disabled.png`、`1194-stealer-log.txt`、`1194-invmanager.png`、`1194-invmanager-disabled.png`、`1194-modules-log.txt`、`1194-launch.log`。
