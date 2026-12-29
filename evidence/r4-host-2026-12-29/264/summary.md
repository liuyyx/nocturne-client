# Fabric 26.4 ModuleRuntime 整合冒烟(2026-12-29)

## 结论:PASS
- **构建**:`/tmp/nocturne-r4-host-263/26.4-probe.jar` → `/tmp/r4-host-264/probe.jar`,**281841 B**,sha256 `b223e9b9fdebf51b3165547a0e79b5cd0805f1380304e3979d8f4106471eb333`(匹配);独立 `/tmp/r4-host-264/save`(reference-1.21.1 副本升级 26.4)+ 临时 state;缓存 `~/.cache/nocturne-fabric-p00/26.4`、`PROBE_QUICKPLAY=1`;未设 FRAMES/FIXTURE。Welcome→Continue、升级确认→I Know What I'm Doing、Join Yes 进入世界(初始 `-0.5,77,3.5`)。
- **场景**:creative 建 y=100 石平台(49 块),chest `(0,102,2)`,Pig `(-1.5,101,3.0)`,survival + resistance,`/time set day`;HUD 全开。

### 1. 启动/NameTag(100→150/off):PASS
- ack:`names true`、`nameScale 16 150`、`names 17 false`、`names 18 true`、`nameScale 19 100`。
- `01-names-100.png`:右侧 Pig 青色 `Pig` 单标签(无旧双画),HUD 正常。
- `02-names-150.png`:`nameScale=150` 后 `Pig` 标签明显放大(同时可见另一实体 `Bee` 单标签;各自单个标签)。
- `03-names-off.png`:`Name Tags disabled`,标签消失;恢复 `names=true,nameScale=100`。
- 无旧 names/WorldPresenter 双路径日志。

### 2. Stealer:PASS(普通箱 diamond_sword + apple)
- 箱子 `container.0=diamond_sword`、`container.1=apple`;`stealer=true` 右键:
  - `stealer enabled=true`
  - `menu open rows=3 title=Chest chestCount=2 invCount=0`
  - `chest slot=0 item=diamond_sword count=1` / `slot=1 item=apple count=1`
  - `take slot=0 item=diamond_sword name=diamond_sword count=1 window=1`
  - `take slot=1 item=apple name=apple count=1 window=1`
  - `close reason=no_eligible chestCount=0 invCount=2`
  - ack `stealer 20 true | idle`;`04-stealer.png`:界面自动关闭,hotbar apple+sword、HUD inventory 两图标(快照更新);`stealer=false`(rev 21)。仅共享单路径,无 fault/confirm-mismatch/write_rejected。

### 3. InvManager:PASS
- `/clear @s` 后 `container.0 dirt5 / .9 dirt10 / .10 diamond5 / .11 dirt10 / .12 stone3`;`invManagerDelay=50`、`invManager=true` 按 E:
  - `invmanager plan moves=3 clicks=7 invCount=33`
  - `move index=1/3 clicks=2 slots=11,9`;`2/3 clicks=3 slots=12,10,12`;`3/3 clicks=2 slots=12,11`
  - `sorted moves=3 clicks=7 invCount=33`;`after slot=0 dirt5 / slot=9 dirt20 / slot=10 stone3 / slot=11 diamond5`(热键栏不变)
  - `05-invmanager.png`:背包 GUI dirt20/stone3/diamond5、热键栏 dirt5;HUD inventory `5 | 20 3 5`。
  - 开界面时 `invManager=false` → `enabled=false`、`stop reason=disabled`(ack `invManager 24 false`);关闭背包,无继续写入。

### 4. 离世/重进与快照同步:PASS
- Esc→Save and Quit:日志 `left the game`、`Stopping server`;ack `invManager 24 false | not-ready`;重进同存档 `logged in ... at (0.5,101,0.5)`;日志仅 `killaura world changed`、`scaffold world changed`;无旧 target/plan/stealer 残留;ack `invManager 24 false | 12861363782150`。
- `06-rejoin.png`:HUD inventory `5 | 20 3 5`、Pig 单个 `Pig` 标签、Name Tags 面板恢复,无清空/失效/双画;日志无 `invalidateAll`/同帧快照清空异常、无 fault/confirm-mismatch/write_rejected。

## 日志/异常/清理
- 日志仅共享 `[Nocturne]` 单路径;无旧 StealerOverlay/NameTags/Hud 双路径;`confirm-mismatch`/`write_rejected`/`fault`/`invalidateAll` 0。
- `FATAL` 0、`world render unavailable` 0、无 `frames.jsonl`;`Exception` 40 为离线 auth/缓存缺 assets objects(`NoSuchFileException /assets/objects/...`)、narrator flite 等既有环境告警,非产品异常。
- `request`/`ack`/`runtime`/`latency.jsonl`/`launch.json` 已保存;已停止游戏/隔离桌面(`state=stopped`),无 KnotClient 残留;未提交 git。

## 未覆盖/说明
- NameTag 使用未命名 Pig(显示 `Pig` 由 NameTagPresenter 自定义),未用自定义命名实体;未逐像素比较 100/150 大小。
- Stealer 仅普通箱双物品单次;未测大箱/末影箱/容量满/其他食物。
- 未启动 GUI/RSHIFT 焦点;未测 legacy `settings==null`;未测 KillAura(26.3 已覆盖并 PASS)。

## 证据
`evidence/r4-host-2026-12-29/264/`:
`summary.md`、`launch.log`、`launch.json`、`request`、`ack`、`runtime`、`latency.jsonl`、`01-names-100.png`、`02-names-150.png`、`03-names-off.png`、`04-stealer.png`、`05-invmanager.png`、`06-rejoin.png`。
