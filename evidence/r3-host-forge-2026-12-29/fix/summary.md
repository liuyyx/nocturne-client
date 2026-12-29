# Forge 1.8.9 ModuleRuntime 修复后冒烟(2026-12-29)

## 结论:PASS
- **构建**:`/tmp/nocturne-r3-host-forge2/nocturne-probe-forge.jar` → `/tmp/r3-host-forge-fix/game/mods/nocturne-probe.jar`,**431720 B**,sha256 `7297af85824cc438b5452d001d033a32fba12ab9bcbd3ee4c4d4cc79b90b2ec5`(匹配);独立 game/state/存档副本(沿用既有 y=100 平台/箱子存档);`NOCTURNE_SOFTWARE_GL=1`;未设 FRAMES/FIXTURE/STEALER/NOCTURNE_KA_*/NOCTURNE_STEALER;无 GUI overlay。
- **启动/单一注册**:`world overlay registered`/`killaura registered`/`scaffold registered`/`stealer registered`/`invmanager registered` 各 **1 次**,无重复调度/旧双路径日志。

### 1. HUD / World(NameTag + ESP):PASS
- `names=true`、`nameScale=100`、`worldEsp=true`;`01-hud-nametag.png`/`03-stealer.png`/`05-rejoin.png`:HUD(Keybinds Menu RSHIFT/HUD editor F7/Language F9、Inventory、ArrayList `Name Tags`/`ESP`、Keystrokes)正常;世界可见多个实体的青色名称标签(`Rabbit`/`Spider`/`Creeper` 等)与青色 ESP 标记,无旧双画/双写;重进后 `world feature names=true` 仍生效。

### 2. KillAura:PASS(单 Pig 真实伤害)
- 用 wchord 输入大写召唤 `/summon Pig`(日志 `Object successfully summoned`),`killAura=true`:
  - `killaura enabled=true`、`state=active`
  - `killaura target id=722 category=ANIMAL health=10.0 distance=1.076 candidates=1 esp=CIRCLE`
  - `killaura attack id=722 before=10.0 after=10.0`
  - `killaura damage id=722 health=9.0` → `damage id=722 health=8.0`
  - `killaura attack id=722 before=9.0 after=9.0` ×5、`before=8.0 after=8.0`
  - `killaura target cleared id=722`
  - 关闭后无继续目标/攻击。仅 `KillAuraBindings` 单路径输出。

### 3. Stealer:PASS(apple 一次取走)
- 普通箱 `(-455,102,-1331)` 放 apple(`slot.container.0`);首次右键因 KillAura 攻击后玩家视角被转向未命中(测试操作),重置朝向 `yaw0 pitch0` 后:
  - `stealer enabled=true`
  - `stealer menu open rows=3 title=Chest key=container.chest chestCount=1 invCount=33`
  - `stealer chest slot=0 item=apple count=1`
  - `stealer take slot=0 item=apple name=apple count=1 window=1`
  - `stealer close reason=no_eligible chestCount=0 invCount=34`
  - `03-stealer.png`:界面自动关闭,hotbar 出现 apple,HUD inventory 更新;`stealer=false`。仅 `StealerBindings` 输出。

### 4. InvManager:PASS
- `/clear nocturnetest` 后 `slot.hotbar.0 dirt5`、`slot.inventory.0 dirt10`、`.1 diamond5`、`.2 dirt10`、`.3 stone3`;`invManagerDelay=50`、`invManager=true` 按 E:
  - `invmanager menu open invCount=33`
  - `invmanager plan moves=3 clicks=7 invCount=33`
  - `move index=1/3 clicks=2 slots=11,9`;`2/3 clicks=3 slots=12,10,12`;`3/3 clicks=2 slots=12,11`
  - `sorted moves=3 clicks=7 invCount=33`;`after slot=0 dirt5 / slot=9 dirt20 / slot=10 stone3 / slot=11 diamond5`;热键栏不变
  - `04-invmanager.png`:背包 dirt20/stone3/diamond5、热键栏 dirt5。
  - 开界面时 `invManager=false` → `enabled=false`、`stop reason=disabled`;关闭背包。

### 5. 离世/重进:PASS
- Esc→Save and Quit:日志 `Stopping server`,ack `invManager 17 false | not-ready`;重进同存档:21:16:57 `logged in ... at (-454.5,101,-1333.5)`;日志 `killaura world changed`、`scaffold world changed`、`world feature names=true`、`world entered; marks reset`、`hud inventory occupied=4 total=33`;无旧 target/plan/stealer 残留;ack `invManager 17 false | 10315840584919`。
- `05-rejoin.png`:HUD inventory `5 | 20 3 5`(apple/dirt 等)、Name Tags/ESP 列表恢复,无残留/异常。

## 日志/异常/清理
- 日志仅共享 `[Nocturne]`/`Bindings`/`WorldOverlay`/`Hud` 单路径;无旧 `StealerOverlay`/`KillAuraOverlay` 双写;`confirm-mismatch`/`write_rejected`/`fault` 0。
- `FATAL` 0、`Exception` 0、`world render unavailable` 0、无 `frames.jsonl`(本轮无脚本 revision 竞态)。
- `request`/`ack`/`runtime`/`latency.jsonl`/`game.log`/`launch.json` 已保存;已停止游戏/隔离桌面(`state=stopped`),无 launchwrapper 残留;未提交 git。

## 未覆盖/说明
- 仅单 Pig 样本 KillAura;未测 Zombie/多目标。
- Stealer 仅 apple;未测 diamond_sword(1.8.9 `_` 输入受限)/末影箱/大箱/容量满。
- RSHIFT GUI overlay 未启动 GUI 进程,未测真实 GUI 焦点;未测 legacy `settings==null` fixture。
- 首次 Stealer 右键因 KillAura 留下的视角偏移未命中,重置 `/tp ... 0 0` 后成功;非产品问题。

## 证据
`evidence/r3-host-forge-2026-12-29/fix/`:
`summary.md`、`forge-client.log`、`game.log`、`request`、`ack`、`runtime`、`latency.jsonl`、`launch.json`、`00-ingame.png`、`01-hud-nametag.png`、`02-killaura.png`、`03-stealer.png`、`04-invmanager.png`、`05-rejoin.png`。
