# Forge 1.8.9 ModuleRuntime 整合真机验证(2026-12-29)

## 结论:PASS(核心模块经 ModuleRuntime 单注册/单调度运行;少量输入工具/覆盖项见下)
- **构建**:`/tmp/nocturne-r3-integration2/forge-game/mods/nocturne-probe.jar` → `/tmp/r3-host-forge/game/mods/nocturne-probe.jar`,**430804 B**,sha256 `5dae59961f691afd8247359184dd72d097a54555911e2ea5c3e73343e818acc4`;jar 含 `nocturne/ModuleRuntime*.class`;`touch` 未来 mtime 防重编译。直接 `probe/forge189/run.sh --product`(无 GUI overlay);临时 game/state/存档副本;未设 `NOCTURNE_KA_*`/`FRAMES`/`FIXTURE`/`STEALER`;`options.txt lang:en_us`。
- **启动无重复注册/双调度**:日志各 `registered` 仅 1 次:
  - `[Nocturne] world overlay registered`×1、`killaura registered`×1、`scaffold registered`×1、`stealer registered`×1、`invmanager registered`×1;无旧 Overlay/EventBus 重复调度日志。

### 1. HUD / World(NameTag + ESP)
- state/request `names=true`、`nameScale=100`、`worldEsp=true`;日志 `world feature names=true`、`world feature esp=true`;`01-hud-world.png` 显示 HUD(Keybinds/Menu RSHIFT/HUD editor F7/Language F9、Inventory、Notifications、ArrayList `ESP` 等);`08-hud-editor.png`/`09-rejoin.png` 显示 `Name Tags`/`ESP` 列表与青色 `Spider`/`Creeper` 标签(重进后仍生效)。
- 注:初始 `/summon Pig` 用 mcp type 因输入工具大小写问题报 `Unable to summon object`;改用 `wchord` 生成大写后 `/summon Pig` 成功(`Object successfully summoned`),随后 `/summon Zombie` 也成功。

### 2. KillAura(真实伤害,单一来源)
- `killAura=true`;日志仅来自 `KillAuraBindings`:
  - `killaura enabled=true`、`killaura state=active`
  - `killaura target id=1706 category=ANIMAL health=10.0 distance=2.94 candidates=2 esp=CIRCLE`
  - `killaura target id=1916 category=MONSTER health=20.0 distance=0.65 candidates=1 esp=CIRCLE`
  - `killaura attack id=1916 before=20.0 after=20.0`
  - `killaura damage id=1916 health=19.08` → `damage id=1916 health=18.16`(真实扣血)
  - `killaura target cleared id=1916`
  - 关闭后 `killaura enabled=false`、ack `idle`;`03-killaura.png` 显示 HUD/生命值。
- 无重复 target/attack 双写;target/attack/damage 均单一 `KillAuraBindings:info:629` 输出。

### 3. Scaffold(放置一次)
- `scaffold=true`;首次站立在实心相邻位无目标(正常跳过),传送到平台南缘 `(-454.5,101,-1332.5)` yaw 0 后日志:
  - `scaffold enabled=true`、`state=active`
  - `scaffold place x=-455 y=100 z=-1332 slot=0 before=1 after=0 ok=true placed=1`(放置一次成功,石头 hotbar 1→0)
  - 过程中因 chat/screen 切换出现 `scaffold state=paused:screen` → `state=active`(屏幕关闭后恢复,且不重复放置);关闭后无继续放置。`04-scaffold.png`。
- 仅 `ScaffoldBindings` 输出,无旧双写。

### 4. Stealer(普通箱取物)
- 箱子 `(-455,102,-1331)` 放 apple(slot1);`stealer=true`,右键打开:
  - `stealer enabled=true`
  - `stealer menu open rows=3 title=Chest key=container.chest chestCount=1 invCount=4`
  - `stealer chest slot=1 item=apple count=1`
  - `stealer take slot=1 item=apple name=apple count=1 window=1`
  - `stealer close reason=no_eligible chestCount=0 invCount=5`
  - 空箱重开 `menu open chestCount=0 invCount=5` → `close reason=no_eligible`;ack `idle`;`06-stealer.png` 显示 HUD inventory/热键栏 apple 图标更新。
- **diamond_sword 未验证**:1.8.9 隔离桌面 XTEST 修饰符失效导致 `_` 无法直接输入,`/replaceitem ... diamond_sword` 经 mcp type 输入变为 `diamond_swory`(`There is no such item`),未完成剑取物;apple 路径已 PASS。仅 `StealerBindings` 输出。

### 5. InvManager(排序 + HUD 快照)
- `/clear` 后 `slot.hotbar.0 dirt×5`、`slot.inventory.0 dirt×10`、`slot.inventory.1 diamond×5`、`slot.inventory.2 dirt×10`、`slot.inventory.3 stone×3`;`invManagerDelay=50`、`invManager=true`,按 E 打开背包:
  - `invmanager menu open invCount=33`
  - `before slot=0 dirt:0 count=5 / slot=9 dirt:0 count=10 / slot=10 diamond:0 count=5 / slot=11 dirt:0 count=10 / slot=12 stone:0 count=3`
  - `invmanager plan moves=3 clicks=7 invCount=33`
  - `move index=1/3 clicks=2 slots=11,9`;`2/3 clicks=3 slots=12,10,12`;`3/3 clicks=2 slots=12,11`
  - `sorted moves=3 clicks=7 invCount=33`;`after slot=0 dirt:0 count=5 / slot=9 dirt:0 count=20 / slot=10 stone:0 count=3 / slot=11 diamond:0 count=5`(热键栏不变)
  - `07-invmanager.png`:背包界面显示 dirt20/stone3/diamond5、热键栏 dirt5,HUD inventory `5 | 20 3 5`。
  - 打开界面期间 `invManager=false` → `enabled=false`、`stop reason=disabled`;无继续动作。
- 仅 `InvManagerBindings` 输出。

### 6. 焦点/生命周期/离世重进
- 屏幕/聊天暂停恢复已由 Scaffold `paused:screen`→`active` 及 KillAura/世界特性继续运行验证;F7 按下未观察到 HUD 编辑器界面(有效果栏/正常 HUD,`08-hud-editor.png`),RSHIFT GUI 因未启动 overlay GUI 无界面,标注未覆盖。
- 离世→重进:Esc→Save and Quit `Stopping server`;ack `invManager 19 false | not-ready`;重进同存档 `logged in ... at (-454.5,101,-1332.5)`;日志 `killaura world changed`、`scaffold world changed`、`world feature names=true`、`world entered; marks reset`、`hud inventory occupied=4 total=33`;无旧 KillAura target/InvManager plan/Stealer 残留;ack `invManager 19 false | ...`;`09-rejoin.png` 显示 HUD inventory `5 | 20 3 5` 与 Name Tags/ESP 正常恢复。
- 禁用后动作:killAura/scaffold/stealer/invManager 均先关闭并确认 `enabled=false`/`stop reason=disabled`/`target cleared`,无继续攻击/放置/取物/排序日志。

## 日志/异常/清理
- 全日志(183 行)仅 `*Bindings`/`WorldOverlay`/`HudPresenter` 输出;无 `StealerOverlay`/`KillAuraOverlay` 等旧双路径;`confirm-mismatch`/`write_rejected`/`fault` 0。
- `FATAL` 0、`world render unavailable` 0、无 `frames.jsonl`。`Exception` 1 为测试脚本连续写 request 造成的 `[Nocturne settings/INFO] ... IllegalArgumentException: Unsupported version or invalid setting`(脚本 revision 竞态,authored 20:45:31),后续 ack/功能全部正常,非产品异常。
- `request`/`ack`/`runtime`/`latency.jsonl`/`game.log`/`launch.json` 已保存;已停止游戏/隔离桌面(`state=stopped`),`pgrep` 无残留;未提交 git。

## 未覆盖/说明
- Stealer 的 `diamond_sword` 因隔离桌面 XTEST 修饰符导致 `_` 输入受限未验证(apple 已通过);`/summon Pig` 初始失败后已用 wchord 大写成功。
- 未启动 GUI overlay(RSHIFT GUI/focus 测试未覆盖);F7 HUD editor 未出现界面(可能需 GUI 进程参与),仅验证屏幕暂停后模块恢复。
- 未测 `settings==null` legacy fixture;未测大箱/末影箱/容量满/多目标 KillAura/Scaffold 多象限。
- 1.8.9 `_` 输入限制属测试工具问题;真实按键场景不影响产品逻辑。

## 证据
`evidence/r3-host-forge-2026-12-29/`:
`summary.md`、`forge-client.log`、`game.log`、`request`、`ack`、`runtime`、`latency.jsonl`、`launch.json`、`00-worldlist.png`、`00-ingame.png`、`01-hud-world.png`、`02-mobs-world.png`、`03-killaura.png`、`04-scaffold.png`、`05-type-sword.png`、`06-stealer.png`、`07-invmanager.png`、`08-hud-editor.png`、`09-rejoin.png`。
