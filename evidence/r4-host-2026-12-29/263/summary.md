# Fabric 26.3 ModuleRuntime 整合冒烟(2026-12-29)

## 结论:PASS
- **构建**:`/tmp/nocturne-r4-host-263/26.3-probe.jar` → `/tmp/r4-host-263/probe.jar`,**281815 B**,sha256 `f0700714e36ab5431de5017ab334f1e2953ba6ccde51eaef0be9988151f85335`(匹配);独立 `/tmp/r4-host-263/save`(reference-1.21.1 副本升级 26.3)+ 临时 state;缓存 `~/.cache/nocturne-fabric-p00/26.3`、`PROBE_QUICKPLAY=1`;未设 FRAMES/FIXTURE。Welcome→Continue、升级确认→I Know What I'm Doing、Join Yes 进入世界(初始 `8.5,76,0.5`)。
- **场景**:creative 建 y=100 石平台(49 块),chest `(0,102,2)`,Pig `(2.5,101,3.0)` 后移至 `(-1.5,101,3.0)`,survival + resistance,`/time set day`;HUD 全开。
- **HUD/World/NameTag:PASS** — ack `names true`、`nameScale 100`、`worldEsp true`;`01-hud-world.png` 显示 HUD/Target/Inventory/Keystrokes/ArrayList;`04-nametag.png`:右侧 Pig 青色 `Pig` 单标签 + 青色 ESP 框;无旧双画;日志 `world feature names=true`/`esp=true`（ArrayList Name Tags/ESP）。
- **KillAura:PASS** — `02-killaura.png`;日志仅 `KillAuraBindings`/ `[Nocturne] killaura` 单路径:
  - `killaura enabled=true`、`state=active`
  - `target id=334 category=ANIMAL health=10.0 distance=2.67 candidates=1 esp=CIRCLE`
  - `attack id=334 before=10.0 after=10.0`;`damage id=334 health=9.0` → `8.0` → `7.6`(真实伤害)
  - `target cleared id=334`(两次);关闭后无继续攻击。
- **Stealer:PASS** — 普通箱 `(0,102,2)` 放 `diamond_sword`(slot0)+`apple`(slot1);`stealer=true` 右键:
  - `menu open rows=3 title=Chest chestCount=2 invCount=0`
  - `chest slot=0 item=diamond_sword count=1` / `slot=1 item=apple count=1`
  - `take slot=0 item=diamond_sword name=diamond_sword count=1 window=1`
  - `take slot=1 item=apple name=apple count=1 window=1`
  - `close reason=no_eligible chestCount=0 invCount=2`
  - `03-stealer.png`:界面自动关闭,hotbar apple+sword、HUD inventory 两图标;ack `stealer 18 true | idle`;`stealer=false`。仅共享单路径,无 fault。
- **InvManager:PASS** — `/clear @s` 后 `container.0 dirt5 / .9 dirt10 / .10 diamond5 / .11 dirt10 / .12 stone3`;`invManagerDelay=50`、`invManager=true` 按 E:
  - `plan moves=3 clicks=7 invCount=33`
  - `move index=1/3 clicks=2 slots=11,9`;`2/3 clicks=3 slots=12,10,12`;`3/3 clicks=2 slots=12,11`
  - `sorted moves=3 clicks=7`;`after slot=0 dirt5 / slot=9 dirt20 / slot=10 stone3 / slot=11 diamond5`(热键栏不变)
  - `05-invmanager.png`:背包 GUI dirt20/stone3/diamond5,HUD inventory `5 | 20 3 5`。
  - 开界面时 `invManager=false` → `enabled=false`、`stop reason=disabled`;关闭背包,无继续写入。
- **离世/重进:PASS** — Esc→Save and Quit:日志 `left the game`、`Stopping server`;ack `invManager 22 false | not-ready`;重进同存档 `logged in ... at (0.5,101,0.5)`;日志仅 `killaura world changed`/`scaffold world changed`;无旧 target/plan/stealer 残留;ack `invManager 22 false | 12613753797881`;`06-rejoin.png`:HUD inventory `5 | 20 3 5`、NameTags/ESP/实体标签恢复,无异常/双画。
- **日志/异常/清理**:仅共享 `[Nocturne]`/`Bindings` 单路径,无旧 names/StealerOverlay/Hud 双路径/重复注册;`confirm-mismatch`/`write_rejected`/`fault` 0;`FATAL` 0、`world render unavailable` 0、无 `frames.jsonl`;`Exception` 36 为离线 auth/缓存缺 assets objects(`/assets/objects/...`)等既有环境告警,非产品异常。`request`/`ack`/`runtime`/`latency.jsonl`/`launch.json` 已保存;已停止游戏/隔离桌面(`state=stopped`),无 KnotClient 残留;未提交 git。

## 未覆盖/说明
- 首次 KillAura/Stealer 截图 `01`/`03` 中 Pig 位于左侧被 HUD inventory 面板遮挡,随后传送至右侧补拍 `04-nametag.png` 确认单标签可见。
- 未测大箱/末影箱/容量满/自定义命名实体/多实体遮挡;未启动 GUI/RSHIFT 焦点;未测 legacy `settings==null`。

## 证据
`evidence/r4-host-2026-12-29/263/`:
`summary.md`、`launch.log`、`launch.json`、`request`、`ack`、`runtime`、`latency.jsonl`、`01-hud-world.png`、`02-killaura.png`、`03-stealer.png`、`04-nametag.png`、`05-invmanager.png`、`06-rejoin.png`。
