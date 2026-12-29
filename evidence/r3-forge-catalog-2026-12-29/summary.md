# Forge 1.8.9 ModuleCatalog 接入真机验证(2026-12-29)

## 结论:PASS(核心模块均通过;Scaffold 连续放置 2 次,非单次)
- **构建**:`/tmp/nocturne-r3-forge-catalog/game/mods/nocturne-probe.jar` → `/tmp/r3-forge-cat/game/mods/nocturne-probe.jar`,**442416 B**,sha256 `9b3faf87b8b7df4cccf279abcd8cc5608e18bec6d684ad48c48e6e82c8db922f`(匹配);独立 game/state/存档副本;无 GUI overlay;未设 `NOCTURNE_KA_*`/FRAMES/FIXTURE/STEALER。
- **启动/单一注册**:日志 `world overlay registered`/`killaura registered`/`scaffold registered`/`stealer registered`/`invmanager registered` 各 **1 次**;无重复调度;无旧 EventBus/Overlay 产品双路径日志。
- **HUD/World/NameTag:PASS** — `names=true`、`nameScale=100`、`worldEsp=true`、HUD 全开;`01-hud-nametag.png`:HUD(Menu/RSHIFT、HUD editor F7、Language F9、Inventory、ArrayList `Name Tags`/`ESP`、Keystrokes)正常;世界实体(存档内多实体)各显示单个青色名称标签(`Pig`/`Rabbit` 等),未见同一实体双画;无旧双路径。
- **KillAura:PASS(真实伤害,单一来源)** — 召唤 Pig/Zombie 后 `killAura=true`:
  - `killaura damage id=902 health=8.5`(Pig)
  - `killaura target id=983 category=MONSTER health=19.0 distance=2.59 candidates=1 esp=CIRCLE`
  - `killaura damage id=983 health=17.62` → `16.62` → `15.620001`(Zombie 真实扣血)
  - 日志仅 `KillAuraBindings`/`[Nocturne] killaura` 单路径;关闭后无继续攻击。
- **Scaffold:PASS(放置成功;实际连续 2 次)** — 站边缘 yaw90 且处于 active:
  - `scaffold enabled=true`、`state=active`
  - `scaffold place x=-456 y=100 z=-1334 slot=0 before=5 after=4 ok=true placed=1`
  - `scaffold place x=-457 y=100 z=-1334 slot=0 before=4 after=3 ok=true placed=2`
  - **两次为不同坐标的连续正常放置**,因玩家保持边缘/active 未及时关闭;非重复调度/双写。禁用后无后续放置,仅 `ScaffoldBindings` 输出。
- **Stealer:PASS** — `/setblock -455 102 -1331 chest` + 1.8.9 `/replaceitem block ... slot.container.0/1` 放 diamond_sword/apple;`stealer=true` 右键:
  - `menu open rows=3 title=Chest key=container.chest chestCount=2 invCount=31`
  - `chest slot=0 item=sworddiamond count=1`(legacy rawName 归一化为 sworddiamond,实际为 Diamond Sword)/`slot=1 item=apple count=1`
  - `take slot=0 item=sworddiamond window=1`
  - `take slot=1 item=apple window=1`
  - `close reason=no_eligible chestCount=0 invCount=33`
  - `04-stealer.png`:热键栏 apple+sword、HUD inventory 两件新图标;`stealer=false`。
- **InvManager:PASS** — `/clear` 后测试脚本首次误用 1.16+ 槽名 `hotbar.0/inventory.0` 被拒(已修正为 1.8.9 `slot.hotbar.0`/`slot.inventory.0..3`);正确设置 `slot0 dirt5、slot9 dirt10、slot10 diamond5、slot11 dirt10、slot12 stone3` 后 `invManagerDelay=50`、`invManager=true`,按 E:
  - `invmanager plan moves=3 clicks=7 invCount=33`
  - `invmanager sorted moves=3 clicks=7 invCount=33`
  - `after slot=0 dirt5 / slot=9 dirt20 / slot=10 stone3 / slot=11 diamond5`(热键栏不变)
  - `05-invmanager.png`:GUI 显示 dirt20/stone3/diamond5、热键栏 dirt5;HUD inventory `5 | 20 3 5`(确认快照更新)。
  - `invManager=false` → `stop reason=disabled`;无后续写入。
- **F7 编辑器:GUI overlay 未测** — 按 F7 后仅见正常 HUD 与 `Inventory Manager disabled` toast(`06-f7.png`),未见 HUD editor 界面(本轮未启动 GUI overlay 进程);记为未覆盖。
- **离世/重进:PASS(无残留)** — Esc→Save and Quit:ack `invManager 28 false | not-ready`;重进 `logged in ... at (-454.5,101,-1333.5)`;日志仅 `killaura/scaffold world changed`,无旧 target/plan/stealer 残留;`07-rejoin.png`:HUD/Name Tags/ESP 列表恢复,无异常。注:该截图时背包为空(因重进前首次 InvManager 槽名失败清空了物品),重进后修正 InvManager 的 `05-invmanager.png` 已验证 HUD `5 | 20 3 5`;未再二次重进。
- **日志/异常/清理**:仅共享 `[Nocturne]`/`Bindings` 单路径,无旧双路径、无 `confirm-mismatch`/`write_rejected`/`fault`;`FATAL` 0、`Exception` 0、`world render unavailable` 0、无 `frames.jsonl`。`forge-client.log`/`game.log`/`request`/`ack`/`runtime`/`latency.jsonl`/`launch.json` 已保存;已停止游戏/隔离桌面(`state=stopped`),无 launchwrapper 残留;本轮提交纳入仓库。

## 未覆盖/说明
- Scaffold 因保持 active 连续放置 2 个不同坐标方块;未精确构造“仅单次放置后立即禁用”。
- F7/F8 编辑器与 RSHIFT GUI 焦点未验证(无 GUI overlay 进程);未测 legacy `settings==null`。
- 离世重进截图时背包为空(测试节奏问题),未在修正 InvManager 后再次重进;无旧 plan/target 残留已由日志确认。
- 未测大箱/末影箱/容量满/自定义命名实体;1.8.9 rawName `sworddiamond` 为日志归一化表现。

## 证据
`evidence/r3-forge-catalog-2026-12-29/`:
`summary.md`、`forge-client.log`、`game.log`、`request`、`ack`、`runtime`、`latency.jsonl`、`launch.json`、`01-hud-nametag.png`、`02-killaura.png`、`03-scaffold.png`、`04-stealer.png`、`05-invmanager.png`、`06-f7.png`、`07-rejoin.png`。
