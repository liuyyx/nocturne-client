# ModuleCatalog 回归 - Fabric 1.21.1(2026-12-29)

## 结论:PASS(核心全项)
- **构建**:`/tmp/nocturne-r3-catalog/probe-1.21.1.jar` → `/tmp/cat-1211/probe.jar`,**292074 B**,sha256 `4028aa1fe5e8f8e0ad09fa96ecf74b3103556e3cdf89c17287fb44a790fcff31`(与 `fabric-build-summary.txt` 匹配);独立 save(`reference-1.21.1` 副本)/state;`probe/fabric/run.sh ~/.cache/nocturne-fabric-p00/1.21.1`、`PROBE_QUICKPLAY=1`;无 FRAMES/FIXTURE。
- **场景**:Welcome→Continue 进入世界;creative 建 y=100 石平台(49 块),chest `(0,102,2)`,Pig `(-1.5,101,3.0)`,survival+resistance,`/time set day`;HUD 全开。
- **HUD/World/NameTag:PASS** — `names=true`、`nameScale=100`、`worldEsp=true`;`01-hud-nametag.png`:右侧 Pig 单个青色 `Entity` 标签(未命名显示 Entity,非双画)+ ESP 框,HUD 完整。
- **KillAura:PASS** — `02-killaura.png`;`killaura target id=345 category=ANIMAL health=10.0`;`damage id=345 health=9.0`;`target cleared id=345`;另 `damage id=288 health=6.0`→`4.0`→`2.0`(真实伤害,单路径 `[Nocturne] killaura`)。关闭后无继续攻击。
- **Stealer:PASS** — 普通箱 `diamond_sword`(slot0)+`apple`(slot1):`menu open rows=3 title=Chest chestCount=2 invCount=0`→`chest slot=0 diamond_sword`/`slot=1 apple`→`take slot=0 diamond_sword window=1`、`take slot=1 apple window=1`→`close reason=no_eligible chestCount=0 invCount=2`;`03-stealer.png` 热键栏 apple+sword、HUD 两图标;ack idle;`stealer=false`。
- **InvManager:PASS** — `plan moves=3 clicks=7 invCount=33`→`move index=1..3`→`sorted moves=3 clicks=7`→`after slot=0 dirt5 / slot=9 dirt20 / slot=10 stone3 / slot=11 diamond5`;`04-invmanager.png` GUI 与 HUD `5 | 20 3 5`;关闭后 `stop reason=disabled`。
- **离世/重进:PASS** — Save and Quit:ack `invManager 22 false | not-ready`;重进 `logged in ... at (0.5,101,0.5)`;日志仅 `killaura/scaffold world changed`,无旧 target/plan/stealer 残留;ack `invManager 22 false | 13915233659929`;`05-rejoin.png` HUD `5 | 20 3 5`、标签/ESP 恢复。
- **日志/异常/清理**:仅共享 `[Nocturne]` 单路径,无旧 names/StealerOverlay/Hud 双路径;bad(confirm-mismatch/write_rejected/fault) 0;`FATAL` 0、`world render unavailable` 0、无 `frames.jsonl`;`Exception` 18 为离线 auth/缺 assets objects 等既有环境告警。`launch.log`/`request`/`ack`/`runtime`/`latency.jsonl` 已保存;已停止游戏/隔离桌面,无 KnotClient 残留;未提交 git。
- **未覆盖**:RSHIFT/GUI 焦点未测(仅打开/关闭背包 E 后模块继续);大箱/末影箱/容量满/legacy 未测。
