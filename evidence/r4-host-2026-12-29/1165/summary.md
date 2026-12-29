# Fabric 1.16.5 ModuleRuntime 整合冒烟(2026-12-29)

## 结论:PASS
- **构建**:`/tmp/nocturne-r4-host-1165/probe-1.16.5.jar` → `/tmp/r4-host-1165/probe.jar`,**280005 B**,sha256 `e9fe99c18aea25932c253bdd3d64416ed9428ea1bbe8b46da32b3b66e9011de8`(匹配);独立 game(`/tmp/r4-host-1165/work`:缓存 `mods/*.jar` + probe.jar,Java8 手动 `KnotClient` 1.16.5)、临时 state、存档副本(沿用 1.16.5 Reference 平台/箱子);未设 FRAMES/FIXTURE。1.16.5 缓存无 `fabric-api.jar`,沿用等价手动启动(未改 run.sh)。
- **HUD/World/NameTag:PASS** — `names=true`、`nameScale=100`、`worldEsp=true`、HUD 全开;`01-hud-world.png`:HUD/Target/Inventory/Keystrokes/ArrayList 正常,世界实体显示青色 `Entity` 单标签与青色 ESP 标记(多实体聚集导致标签视觉重叠,非同一实体双画);日志 `nameScale 100 fontHeight 9`、`world feature names=true`/`esp=true`;无旧双路径。
- **KillAura:PASS** — survival + resistance 中召唤 Pig;`02-killaura.png`:
  - `killaura enabled=true`、`state=active`
  - `target id=26 category=ANIMAL health=10.0 distance=1.68 ...`;`attack id=26 before=10.0 after=10.0`;`damage id=26 health=9.0`→`8.6`
  - `target id=707 category=ANIMAL health=10.0 distance=0.81 ...`;`damage id=707 health=9.0`→`8.6`→`8.408`(真实伤害)
  - 关闭后无继续攻击;仅单一来源 `[Nocturne] killaura ...` 输出。
- **Stealer:PASS** — 普通箱 `(-27,102,284)` 用 1.16.5 `/replaceitem block ... container.0 diamond_sword 1`、`container.1 apple 1`;`stealer=true` 右键:
  - `menu open rows=3 title=Chest chestCount=2 invCount=33`
  - `chest slot=0 item=diamond_sword count=1` / `slot=1 item=apple count=1`
  - `take slot=0 item=diamond_sword name=diamond_sword count=1 window=2`
  - `take slot=1 item=apple name=apple count=1 window=2`
  - `close reason=no_eligible chestCount=0 invCount=35`
  - `03-stealer.png`:界面自动关闭,hotbar 出现 apple 与 diamond_sword;HUD inventory 面板新增两件图标(确认快照更新);`stealer=false`。仅 `StealerBindings`/共享单路径输出。
- **InvManager:PASS** — `/clear @s` 后 `hotbar.0 dirt5`、`inventory.0 dirt10`、`inventory.1 diamond5`、`inventory.2 dirt10`、`inventory.3 stone3`;`invManagerDelay=50`、`invManager=true` 按 E:
  - `invmanager menu open invCount=33`;`plan moves=3 clicks=7`
  - `move index=1/3 clicks=2 slots=11,9`;`2/3 clicks=3 slots=12,10,12`;`3/3 clicks=2 slots=12,11`
  - `sorted moves=3 clicks=7`;`after slot=0 dirt5 / slot=9 dirt20 / slot=10 stone3 / slot=11 diamond5`;热键栏不变
  - `04-invmanager.png`:GUI 显示 dirt20/stone3/diamond5;HUD inventory `5 | 20 3 5`。
  - 开界面时 `invManager=false` → `enabled=false`、`stop reason=disabled`;关闭背包,无后续写入。仅 `InvManagerBindings`/共享单路径输出。
- **离世/重进:PASS** — Esc→Save and Quit:日志 `left the game`、`Stopping server`;ack `invManager 26 false | not-ready`;重进同存档:21:48:08 `logged in ... at (-26.67,101,282.31)`;日志仅 `killaura world changed`/`scaffold world changed`;无旧 target/plan/stealer 残留;ack `invManager 26 false | 12185041057032`;`05-rejoin.png`:HUD inventory `5 | 20 3 5`、Name Tags/ESP 列表与实体标签恢复,无异常。
- **日志/异常/清理**:日志仅共享 `[Nocturne]`/`Bindings` 单路径,无旧 names/StealerOverlay/Hud 双路径;`confirm-mismatch`/`write_rejected`/`fault` 0;`FATAL` 0、`world render unavailable` 0、无 `frames.jsonl`;`Exception` 1 为 1.16.5 离线 Realms 授权告警(既有环境项,非产品异常)。`request`/`ack`/`runtime`/`latency.jsonl`/`launch.json` 已保存;已停止游戏/隔离桌面(`state=stopped`),无 KnotClient 残留;未提交 git。

## 未覆盖/说明
- 首次 Stealer 用现代 `/item replace` 命令在 1.16.5 报错导致空箱;改用 1.16.5 `/replaceitem block` 后成功(武器/苹果双取),早期空箱日志保留在 `03-stealer.png` 前的 `launch.log` 中。
- 1.16.5 触发器触发两处 Pigs(id26/id707)说明周围另有野生生物;KillAura 真实伤害覆盖两者,未逐一统计所有实体。
- 未测大箱/末影箱/容量满/自定义名箱;未启动 GUI overlay;未测 RSHIFT 焦点与 legacy `settings==null`。

## 证据
`evidence/r4-host-2026-12-29/1165/`:
`summary.md`、`launch.log`、`launch.json`、`request`、`ack`、`runtime`、`latency.jsonl`、`00-ingame.png`、`01-hud-world.png`、`02-killaura.png`、`03-stealer.png`、`04-invmanager.png`、`05-rejoin.png`。
