# Fabric 1.21.1 Host 修复回归(2026-12-30)

## 结论:PASS(核心)
- **构建**:`/tmp/nocturne-r4-fix/fabric/1.21.1/probe.jar` → `/tmp/r4-fix-1211/probe.jar`,**296250 B**,sha256 `c7f236d5a9499b151000fd3e65283f8d89313fa8857f26d97b39ffecd0635eb9`(核实匹配,含 `fabric.mod.json`);独立 save(`reference-1.21.1` 副本)+ 临时 state;`probe/fabric/run.sh ~/.cache/nocturne-fabric-p00/1.21.1`、`PROBE_QUICKPLAY=1`;无 FRAMES/FIXTURE;启动日志确认 `nocturneprobe` 加载与 `[Nocturne]` 输出。
- **场景**:Welcome→Continue 进入世界(初始 `0.5,86,-6.5`);creative 建 y=100 平台,chest `(0,102,2)`,Pig `(-1.5,101,3.0)`,survival+resistance,`/time set day`;HUD 全开。
- **NameTag/ESP:PASS** — `names=true`、`nameScale=100`、`worldEsp=true`;`01-hud-nametag.png`:Pig 单个青色 `Entity` 标签 + 青色 ESP 框(单标签,无旧双画),HUD/Player/Resistance/Inventory/Keystrokes 正常。未做 true→false 二次关闭截图/150。
- **Stealer:PASS** — 普通箱 `diamond_sword`+`apple`:`menu open rows=3 title=Chest chestCount=2 invCount=0`→`take slot=0 diamond_sword window=1`、`take slot=1 apple window=1`→`close reason=no_eligible chestCount=0 invCount=2`;`02-stealer.png` 热键栏/背包新增两件,HUD 更新;`stealer=false`。
- **InvManager:PASS** — `container.0 dirt5 / container.9 dirt10 / .10 diamond5 / .11 dirt10 / .12 stone3`;`invManagerDelay=50`、`invManager=true` 按 E:`plan moves=3 clicks=7 invCount=33`→`sorted`→`after slot=0 dirt5 / slot=9 dirt20 / slot=10 stone3 / slot=11 diamond5`;`03-invmanager.png` 保存;关闭后 `stop reason=disabled`(rev 20)。
- **离世/重进(触发 world-changed)** — Save and Quit:ack `invManager 20 false | not-ready`;重进 `logged in ... at (0.37,101,0.31)`;ack `invManager 20 false | 1357311737627`;日志离世/重进各触发 `[Nocturne] killaura world changed`、`[Nocturne] scaffold world changed`;未见 `inventoryObservedWorld` 独立日志行,world-changed invalidation 由离世/重进路径触发,重进后 HUD/标签恢复无异常;`04-rejoin.png` 保存。
- **日志/异常/清理**:仅共享 `[Nocturne]` 单路径,无旧双路径;bad 0;`FATAL` 0、`world render unavailable` 0、无 `frames.jsonl`;`Exception` 18 为离线 auth/缓存缺 assets objects 等既有环境告警,非产品异常。状态/launch 已保存;已停止游戏/隔离桌面,无残留;未提交。
- **未覆盖**:NameTag true→false 关闭截图、nameScale 150、中文、大箱/末影箱、GUI 焦点;未切另一存档验证 world-changed(仅离世/重进触发)。

## 证据
`evidence/r4-fix-2026-12-30/1211/`: `summary.md`、`launch.log`、`launch.json`、`request`、`ack`、`runtime`、`latency.jsonl`、`01-hud-nametag.png`、`02-stealer.png`、`03-invmanager.png`、`04-rejoin.png`。
