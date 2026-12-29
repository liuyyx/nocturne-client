# ModuleCatalog 回归 - Fabric 26.3(2026-12-29)

## 结论:PASS(核心全项)
- **构建**:`/tmp/nocturne-r3-catalog/probe-26.3.jar` → `/tmp/cat-263/probe.jar`,**290903 B**,sha256 `2d9323a31285cdf0d0ab717a5127ef74e4f840ed466665ad97fa74a3ff1ee6c0`(匹配 summary);独立 save(`reference-1.21.1` 副本升级)/state;缓存 `~/.cache/nocturne-fabric-p00/26.3`、`PROBE_QUICKPLAY=1`;无 FRAMES/FIXTURE。
- **进入世界**:Welcome→Continue、升级确认→I Know What I'm Doing→Join Yes;初始 `-0.5,85,-8.5`;creative 建 y=100 平台(49 块),chest `(0,102,2)`,Pig `(-1.5,101,3.0)`,survival+resistance,`/time set day`。
- **HUD/World/NameTag:PASS** — `names=true`、`nameScale=100`、`worldEsp=true`;`01-hud-nametag.png`:右侧 Pig 青色 `Pig` 单标签(无旧双画)+ ESP 框,HUD 面板/ArrayList(Name Tags/ESP)正常。
- **KillAura:PASS** — `02-killaura.png`;`killaura target id=431 category=ANIMAL health=10.0`→`damage id=431 health=9.0`→`target cleared id=431`;`damage id=53 health=8.0`→`6.0`(真实伤害,单路径);关闭后无继续攻击。
- **Stealer:PASS** — 普通箱 `diamond_sword`+`apple`:`menu open rows=3 title=Chest chestCount=2 invCount=0`→`take slot=0 diamond_sword window=1`、`take slot=1 apple window=1`→`close reason=no_eligible chestCount=0 invCount=2`;`03-stealer.png` 热键栏 apple+sword、HUD 两图标;ack idle;`stealer=false`。
- **InvManager:PASS** — `plan moves=3 clicks=7 invCount=33`→`sorted moves=3 clicks=7`→`after slot=0 dirt5 / slot=9 dirt20 / slot=10 stone3 / slot=11 diamond5`;`04-invmanager.png` GUI 与 HUD `5 | 20 3 5`;禁用后 `stop reason=disabled`。
- **离世/重进:PASS** — Save and Quit:ack `invManager 22 false | not-ready`;重进 `logged in ... at (0.5,101,0.5)`;日志仅 `killaura/scaffold world changed`,无旧 target/plan/stealer 残留;ack `invManager 22 false | 14201945397311`;`05-rejoin.png` HUD `5 | 20 3 5`、Pig 标签恢复。
- **日志/异常/清理**:仅共享 `[Nocturne]` 单路径,无旧双路径/重复注册;bad 0;`FATAL` 0、`world render unavailable` 0、无 `frames.jsonl`;`Exception` 36 为离线 auth/缺 assets 等既有环境告警。状态/launch 已保存;已停止游戏/隔离桌面,无残留;未提交 git。
- **未覆盖**:大箱/末影箱/容量满/自定义命名实体/GUI 焦点/legacy。
