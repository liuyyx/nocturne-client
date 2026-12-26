# Fabric 1.20.6 共享 4 模块 Presenter parity（2026-12-27）

## 配置
- 当前 `1.20.6/probe.jar`（209910B，含 KillAura/Scaffold/Stealer/InvManager/World/Hud 的 Presenter+Bindings；旧 4 Overlay 仍编译未实例化；`WorldOverlay`/`HudOverlay` 不在 jar 中）+ 1.20.6 缓存（Java 21、assets 16）+ `reference-1.21.1` 降级副本 + `PROBE_QUICKPLAY=1` + 临时 state `/tmp/p14-mod1206/state`（session `757f8602-6813-4b20-86cc-ee3630f5eba4`）；**未设 `NOCTURNE_FRAMES`**；Welcome→Continue → 降级确认 `I know what I'm doing!` 入世后，在 `y=99` 铺石平台并 tp `(0.5,100,0.5)` survival、清空上方。

## 1. KillAura（PASS）
- 置 `killAuraEsp=true`、range 4、cps 12、三类目标、`killAura=true`；`/summon minecraft:zombie 0.5 100 2.5`。
- 日志：`killaura state=active`；`target id=373 category=MONSTER health=20.0 distance=1.699999988079071 candidates=1 esp=CIRCLE`；`attack id=373 before=20.0 after=20.0`；`damage id=373 health=19.06 → 18.688799`（另有既有实体 id=360/361 受击 3.0）；`target cleared id=373`；ack `active 86450940333829`。
- `1206-killaura-esp.png` 燃烧僵尸周围可见粉色 ESP 框（粉色像素竖边 x≈203/242）；`1206-killaura-zombie.png` 近战画面。
- `killAura=false` 后 `state=disabled`；`1206-killaura-disabled.png` 无僵尸/无粉框。

## 2. Scaffold（PASS）
- 置 `scaffoldDelay=1`、`scaffold=true`：无材料 `state=no_material`；给 stone 16 并清空目标 `(0,99,1)` 后 `state=active`，日志 `scaffold place x=0 y=99 z=1 slot=0 before=16 after=15 ok=true placed=1`，`/execute if block ~ ~-1 ~1 minecraft:stone run say placed_stone` 输出 `placed_stone`（`1206-scaffold-placed.png` 槽 0 石头×15）。
- 关闭→选空槽 2→启用→清空目标 → `scaffold place x=0 y=99 z=1 slot=0 before=15 after=14 ok=true placed=1`（`1206-scaffold-place2.png` 槽 0 石头×14）；`scaffold=false` 后 `state=disabled`，快捷栏恢复槽 2（`1206-scaffold-disabled.png`）。

## 3. Stealer（PASS）
- 置 `stealerEnderChest=false`、`stealer=true`；`/setblock 0 101 1 minecraft:chest` + `/item replace block 0 101 1 container.0 with minecraft:diamond_sword 1` 后右键开箱。
- 日志：`stealer menu open rows=3 title=Chest chestCount=1 invCount=14` → `chest slot=0 item=minecraft.diamond_sword count=1` → `take slot=0 item=minecraft.diamond_sword name=minecraft.diamond_sword count=1 window=1` → `close reason=no_eligible chestCount=0 invCount=15`；背包 14→15、界面自动关闭（`1206-stealer-menu.png`/`1206-stealer-closed.png`）。
- `stealer=false` 后 `stealer enabled=false`；禁用状态开 emerald 箱未取物（`1206-stealer-disabled.png` 显示 Chest 界面 emerald 仍在箱内、背包有钻石剑）。
- 备注：本次未单独落盘 Stealer ack 轮询序列（日志 take/close 与界面变化正常；1.21.1/1.21.2/26.3 已覆盖 `idle→active→idle`）。

## 4. InvManager（PASS，重测）
- 主 run 中因 Stealer 箱子界面未关闭导致命令未执行（测试输入问题）；另启 1.20.6（state `/tmp/p14-im1206b/state`，session `3f3e6a94-885d-432c-85a5-554c6be6cdb3`）重测。
- 置 `invManagerDelay=50`、`invManager=true`；`/gamemode survival @s`、`/clear @s`；`/item replace entity @s` 放热键栏 dirt×5、主背包 `[dirt10, diamond5, dirt10, stone3]`；按 E 打开背包。
- 日志：`invmanager menu open invCount=33`；`plan moves=3 clicks=7 invCount=33`；`move index=1/3 clicks=2 slots=11,9`、`2/3 clicks=3 slots=12,10,12`、`3/3 clicks=2 slots=12,11`；`sorted moves=3 clicks=7 invCount=33`；`clean invCount=33`；`after` slot0 dirt×5（热键栏不变）、slot9 dirt×20、slot10 stone×3、slot11 diamond×5。
- ack 轮询 `idle → active`；`1206-invmanager.png` 显示整理结果；`invManager=false` 后 `enabled=false`、`stop reason=disabled`，`1206-invmanager-disabled.png` 界面保持打开内容不变。

## 汇总
- 无 `frames.jsonl`（重测工作目录 `/tmp/tmp.XYFPhgrkAr` 确认无；主 run 亦未设 NOCTURNE_FRAMES）；重测日志 403 行；无 `world tick unavailable`/`world render unavailable`/`product trajectory read failed`/产品异常栈。

## 未覆盖
- KillAura 玩家/动物目标、`killAuraEsp=false`、遮挡目标、CPS 精确值；Scaffold 随机延迟/四象限/耗尽材料/黑名单/失焦；Stealer 末影箱/大箱子/Kind.OTHER/背包满/连续多取、1.20.6 Stealer ack 单独落盘；InvManager 创造背包/分类排序/其他 delay/`screen_closed`；1.20.6 原生新建世界。

## 证据
`evidence/phase1-1206-modules-parity-2026-12-27/`：`summary.md`、`1206-killaura-esp.png`、`1206-killaura-zombie.png`、`1206-killaura-disabled.png`、`1206-scaffold-placed.png`、`1206-scaffold-place2.png`、`1206-scaffold-disabled.png`、`1206-stealer-menu.png`、`1206-stealer-closed.png`、`1206-stealer-disabled.png`、`1206-invmanager.png`、`1206-invmanager-disabled.png`、`1206-launch.log`、`1206-state-info.txt`、`1206-invmanager-launch.log`、`1206-invmanager-state.txt`。
