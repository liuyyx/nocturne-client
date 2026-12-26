# Fabric 26.4 全部 6 个共享 Presenter parity（2026-12-27）

## 配置
- 当前 `26.4/probe.jar`（190049B，含 26.3 来源的 World/Hud/KillAura/Scaffold/Stealer/InvManager 6 套 Presenter+Bindings；旧 5 Overlay 已删除；含 `FrameLog`/F8 gate）+ 26.4 缓存（Java 25）+ `/tmp/p14-263/save` 升级副本（`TEST_SAVE`/`PROBE_QUICKPLAY=1`）+ 临时 state `/tmp/p14-par264/state`（session `8db572f7-3a4a-41c7-9e92-501699f180b9`）；**未设 `NOCTURNE_FRAMES`/`NOCTURNE_FIXTURE`**；`env -u WAYLAND_DISPLAY`。
- 启动：Welcome→Continue→升级确认 `I Know What I'm Doing!`→`Upgrading World Completed` Yes→入世 `(0.5,4.0,0.5)`（确认按钮最终用 xdotool 逻辑坐标点击；niri 视图坐标因窗口缩略尺寸未命中，属测试输入问题）。26.4 聊天不发送 BackSpace，全部命令成功。

## 结果
- **HUD：PASS** - `264-hud-array.png`：Target（`NocturneTest`、`HP 20/20 ARM ...`）、Keybinds 仅 `Menu RSHIFT`、Potions `Speed II 0:37`、Notifications `Name Tags`、Inventory 9×4 且实际堆叠数 `10/5/3`、Keystrokes（W/A/S/D/LMB/RMB/Shift/SPC）、右上 ArrayList（`Name Tags`）；`264-names-off.png`/`264-names-on.png` 通知 `Name Tags disabled`/`Name Tags enabled x2`。
- **World：PASS** - `264-esp-on.png` 鸡青色 `Chicken` 名牌 + 1px 青色细框；`264-esp-off.png` 框消失、名牌保留；`264-names-world-off.png` 两者均消失。`/setblock 0 101 3 minecraft:diamond_ore` → `marks=1 (0,101,3=diamond)`，`264-ore-on.png` 见 `Diamond Ore` 标签+橙框；stone→`marks=0`、`264-ore-cleared.png` 清除；关闭 `world feature ore=false cleared`。雪球槽 4→`traj preview kind=SNOWBALL axis=z ticks=0 ...`，`264-traj-on.png` 有终点框；切槽 5→`cleared (no throwable held)`。
- **KillAura：PASS** - `264-ka-log.txt`：`state=active`、`target id=1066 category=MONSTER health=20.0 distance=1.7 candidates=1 esp=CIRCLE`、`attack id=1066 before=20.0 after=20.0`、`damage 19.06 -> 18.688799 -> 18.317598 -> 17.946398 -> 17.575197`；ack `active 95822193811444`；`264-ka.png` 见僵尸粉色框；关闭 `state=disabled`、`264-ka-disabled.png` 无框。
- **Scaffold：PASS（重点复测通过）** - 平台 `y=99`、玩家 `(0.5,100,0.5)` yaw0、清空 `(0,99,1)`、给 stone 16 选槽 1：`no_material`→给石→`active`、`scaffold place x=0 y=99 z=1 slot=0 before=16 after=15 ok=true placed=1`；`/execute if block 0 99 1 minecraft:stone` 输出 `SCAFFOLD_STONE_OK`；关闭 `state=disabled`，按键 2 槽位恢复（`264-scaffold-*.png`、`264-scaffold-log.txt`）。
- **Stealer：PASS** - `/item replace block 0 101 1 container.0 with minecraft:diamond_sword 1` 成功；右键→`menu open rows=3 title=Chest chestCount=1 invCount=0`、`chest slot=0 diamond_sword count=1`、`take slot=0 ... count=1 window=1`、`close reason=no_eligible chestCount=0 invCount=1`（`264-stealer-take.png` 界面关闭、剑入背包）；关闭后 emerald 开箱未取（`264-stealer-disabled.png` 箱内 emerald 保留、背包空）、无 take 日志。
- **InvManager：PASS** - 主背包 `[dirt10, diamond5, dirt10, stone3]` + 热键栏 `dirt×5`（`/item replace entity`）；按 E → `invCount=33`、`plan moves=3 clicks=7`、`move index=1..3`、`sorted moves=3 clicks=7`、`after slot=0 dirt×5 / slot=9 dirt×20 / slot=10 stone×3 / slot=11 diamond×5`（合并、热键栏不变，`264-invmanager.png`）；ack `active 95919194238962`；关闭 `stop reason=disabled`、ack idle `95920297225085`（`264-invmanager-disabled.png`）。

## 异常/帧
- 工作目录 `/tmp/tmp.DEAaAcWZTi` 无 `frames.jsonl`；日志 678 行；无 `world tick unavailable`/`world render unavailable`/`product trajectory read failed`/产品异常栈/mixin 错误（仅既有离线 401、缺失图标/翻译/flite 等非产品告警）。

## 未覆盖
- 多步飞行轨迹（ticks=0）；矿石遮挡/隐藏；自然实体路径；ESP 遮挡模式；Stealer 大箱子/末影箱/创造背包；InvManager 创造背包/盔甲/药水；26.4 原生新建世界；硬件 GL（本次软件 GL）。

## 证据
`evidence/phase1-264-parity-2026-12-27/`：`summary.md`、`264-hud*.png`、`264-names-*.png`、`264-esp-*.png`、`264-ore-*.png`、`264-traj-*.png`、`264-ka*.png`、`264-ka-log.txt`、`264-scaffold-*.png`、`264-scaffold-log.txt`、`264-stealer-*.png`、`264-stealer-log.txt`、`264-invmanager*.png`、`264-invmanager-log.txt`、`264-world-log.txt`、`264-modules-log.txt`、`264-launch.log`。
