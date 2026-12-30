# Fabric 1.16.5 Host 修复回归(2026-12-30)

## 结论:PASS(核心)
- **构建**:`/tmp/nocturne-r4-fix/fabric/1.16.5/probe.jar` → `/tmp/r4-fix-1165/probe.jar`,**293030 B**,sha256 `81971ae3568d31b442a6f01f1070c4e91212e898c85e084053dba595432fa97c`(核实匹配,含 `fabric.mod.json`);独立 game(缓存 `mods/*.jar` + probe.jar,Java8 手动 `KnotClient` 1.16.5)、临时 state、存档副本(`新的世界` 升级);无 FRAMES/FIXTURE;启动日志确认 `nocturneprobe` 加载与 `[Nocturne]` 输出。
- **场景**:升级存档进入世界,creative 在 `y=100` 建造 6×9 石平台,chest `(-27,102,284)`,Pig `(-25.5,101,282.5)`,survival+resistance,`/time set day`;HUD 全开。
- **NameTag/ESP** — `names=true`、`nameScale=100`、`worldEsp=true`;`01-hud-nametag.png`:HUD/Player/Resistance/Inventory/Keystrokes/ArrayList(`Name Tags`/`ESP`)正常;该降级旧世界含大量实体,右侧出现密集 `Entity` 名称标签簇(**来自多实体而非同一实体双画**,无旧 WorldPresenter 双路径日志),青色 ESP 框可见;未做 true→false 二次关闭截图。
- **Stealer:PASS** — 普通箱 `diamond_sword`+`apple`:`menu open rows=3 title=Chest chestCount=2 invCount=2`→`take slot=0 diamond_sword window=1`、`take slot=1 apple window=1`→`close reason=no_eligible chestCount=0 invCount=4`;`02-stealer.png` 热键栏/背包新增两件,HUD 更新;`stealer=false`。
- **InvManager:PASS** — `hotbar.0 dirt5 / inventory.0 dirt10 / .1 diamond5 / .2 dirt10 / .3 stone3`;`invManagerDelay=50`、`invManager=true` 按 E:`plan moves=3 clicks=7 invCount=33`→`sorted`→`after slot=0 dirt5 / slot=9 dirt20 / slot=10 stone3 / slot=11 diamond5`;`03-invmanager.png` 保存;禁用后 `stop reason=disabled`(rev 20)。
- **离世/重进(触发 world-changed)** — Save and Quit:ack `invManager 20 false | not-ready`;重进 `logged in ... at (-26.5,101,282.5)`;ack `invManager 20 false | 1556286210373`;日志两次触发 `[Nocturne] killaura world changed`、`[Nocturne] scaffold world changed`(离世与重进各一次);未见 `inventoryObservedWorld` 独立日志行,world-changed invalidation 由离世/重进路径触发且无异常;`04-rejoin.png` 保存。
- **日志/异常/清理**:仅共享 `[Nocturne]` 单路径,无旧双路径;bad(confirm-mismatch/write_rejected/fault) 0;`FATAL` 0、`world render unavailable` 0、无 `frames.jsonl`;`Exception` 1 为离线 Realms 环境告警(另有降级旧世界 chunk 缺失/存档告警 ERROR,非产品异常)。状态/launch 已保存;已停止游戏/隔离桌面,无残留;未提交。
- **未覆盖**:NameTag true→false 关闭截图、nameScale 150、中文、大箱/末影箱、GUI 焦点;未单独切另一存档验证 world-changed(仅离世/重进触发)。

## 证据
`evidence/r4-fix-2026-12-30/1165/`: `summary.md`、`launch.log`、`launch.json`、`request`、`ack`、`runtime`、`latency.jsonl`、`01-hud-nametag.png`、`02-stealer.png`、`03-invmanager.png`、`04-rejoin.png`。
