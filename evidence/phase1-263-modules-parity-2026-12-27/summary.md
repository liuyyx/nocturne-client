# Fabric 26.3 共享模块 Presenter parity（KillAura/Scaffold/Stealer/InvManager，2026-12-27）

## 配置
- 当前 `26.3/probe.jar`（211523B，含 4 个 Presenter/Bindings；旧 4 Overlay 仍编译未实例化；World/Hud 已共享）+ 26.3 缓存（Java 25、assets 34）+ `/tmp/p14-263/save`（P00 世界）+ `PROBE_QUICKPLAY=1` + 临时 state `/tmp/p14-mod263/state`（session `7e517357-2d41-4036-b2a9-2f704e436abf`）；**未设 `NOCTURNE_FRAMES`**；Welcome→Continue→升级确认 `I Know What I'm Doing!` 入世后，在 `y=99` 铺石平台并 tp `(0.5,100,0.5)` survival、清空上方。
- 注：26.3 聊天粘贴无尾换行，命令不加 BackSpace；`/setblock ~ ~-1 ~1 air` 使用相对坐标避免负坐标误差。

## 1. KillAura（PASS）
- 置 `killAuraEsp=true`、range 4、cps 12、三类目标、`killAura=true`；`/summon minecraft:zombie 0.5 100 2.5`。
- 日志：`killaura state=active`；`target id=683 category=MONSTER health=20.0 distance=2.2072250734522956 candidates=1 esp=CIRCLE`；`attack id=683 before=20.0 after=20.0`；`damage id=683 health=19.06 → 18.50835 → 17.50835 → 16.50835 → 15.50835 → 15.137151 → 14.959773 → 13.959773 → 13.588573`；`target cleared id=683`（重选后继续）；ack `active 85094091941308`。
- `263-killaura-esp.png` 燃烧僵尸周围可见粉色 ESP 框（粉色像素竖边 x≈212/254）；`263-killaura-zombie.png` 近战画面。
- `killAura=false` 后 `enabled=false`、`state=disabled`；`263-killaura-disabled.png` 无粉框（仅死亡粒子/成就）。

## 2. Scaffold（PASS）
- 置 `scaffoldDelay=1`、`scaffold=true`：无材料 `state=no_material`；给 stone 16 并清空目标 `(0,99,1)` 后 `state=active`，日志 `scaffold place x=0 y=99 z=1 slot=0 before=16 after=15 ok=true placed=1`，`/execute if block ~ ~-1 ~1 minecraft:stone run say placed_stone` 输出 `placed_stone`（`263-scaffold-placed.png` 槽 0 石头×15）。
- 关闭→选空槽 2→启用→清空目标 → `scaffold place x=0 y=99 z=1 slot=0 before=15 after=14 ok=true placed=1`（`263-scaffold-place2.png` 槽 0 石头×14）；`scaffold=false` 后 `state=disabled`，快捷栏恢复槽 2（`263-scaffold-disabled.png`）。

## 3. Stealer（PASS）
- 置 `stealerEnderChest=false`、`stealer=true`；`/setblock 0 101 1 minecraft:chest` + `/item replace block 0 101 1 container.0 with minecraft:diamond_sword 1` 后右键开箱。
- 日志：`stealer menu open rows=3 title=Chest chestCount=1 invCount=14` → `chest slot=0 item=minecraft.diamond_sword count=1` → `take slot=0 item=minecraft.diamond_sword name=minecraft.diamond_sword count=1 window=1` → `close reason=no_eligible chestCount=0 invCount=15`；背包 14→15、界面自动关闭（`263-stealer-menu.png`/`263-stealer-closed.png`）。
- ack 轮询 `idle → active → idle`；再次放 iron_pickaxe 开箱 `take slot=0 iron_pickaxe window=4`、`close reason=no_eligible invCount=16`；放 iron_sword 时 `close reason=no_eligible chestCount=1` 未取（评分/过滤）。
- `stealer=false` 后 `stealer enabled=false`；禁用状态开 emerald 箱未取物（`263-stealer-disabled.png` 显示 emerald 仍在箱内）。

## 4. InvManager（PASS）
- 置 `invManagerDelay=50`、`invManager=true`；`/gamemode survival @s`、`/clear @s`；`/item replace entity @s` 放热键栏 dirt×5、主背包 `[dirt10, diamond5, dirt10, stone3]`；按 E 打开背包。
- 日志：`invmanager menu open invCount=33`；`plan moves=3 clicks=7 invCount=33`；`move index=1/3 clicks=2 slots=11,9`、`2/3 clicks=3 slots=12,10,12`、`3/3 clicks=2 slots=12,11`；`sorted moves=3 clicks=7 invCount=33`；`clean invCount=33`；`after` slot0 dirt×5（热键栏不变）、slot9 dirt×20、slot10 stone×3、slot11 diamond×5。
- ack 轮询 `idle → active`；`263-invmanager.png` 显示整理结果；`invManager=false` 后 `enabled=false`、`stop reason=disabled`，`263-invmanager-disabled.png` 界面保持打开内容不变。

## 汇总
- 工作目录 `/tmp/tmp.1ZcGTdWMiM` 无 `frames.jsonl`；日志 681 行；无 `world tick unavailable`/`world render unavailable`/`product trajectory read failed`/产品异常栈。

## 未覆盖
- KillAura 玩家/动物目标、`killAuraEsp=false`、遮挡目标、CPS 精确值；Scaffold 随机延迟/四象限/耗尽材料/黑名单/失焦；Stealer 末影箱/大箱子/Kind.OTHER/背包满/连续多取；InvManager 创造背包/分类排序/其他 delay/`screen_closed`；26.3 原生新建世界。

## 证据
`evidence/phase1-263-modules-parity-2026-12-27/`：`summary.md`、`263-killaura-esp.png`、`263-killaura-zombie.png`、`263-killaura-disabled.png`、`263-scaffold-placed.png`、`263-scaffold-place2.png`、`263-scaffold-disabled.png`、`263-stealer-menu.png`、`263-stealer-closed.png`、`263-stealer-take2.png`、`263-stealer-disabled.png`、`263-invmanager.png`、`263-invmanager-disabled.png`、`263-launch.log`、`263-state-info.txt`。
