# Fabric 1.19.4 迁移后真机冒烟(2026-12-30)

## 结论:PASS(核心)
- **构建**:`/tmp/nocturne-r4-all2/fabric/1.19.4/probe.jar` → `/tmp/r4-1194/probe.jar`,**296905 B**,sha256 `791ad64bba156974ac7b037e025aa3f70eaf521af616c6fbde246f7e1e922a93`(含 `fabric.mod.json`);独立 save(`reference-1.21.1` 副本)/临时 state;`probe/fabric/run.sh ~/.cache/nocturne-fabric-p00/1.19.4`;无 FRAMES/FIXTURE;启动日志确认 `nocturneprobe` 加载与 `[Nocturne]` 输出。
- **进入世界**:Welcome→主菜单→Singleplayer→Reference→Play→`I know what I'm doing!`(降级确认);玩家 `(-7.5,74,7.5)` 进入。creative 建 y=100 平台,chest `(0,102,2)`,Pig `(-1.5,101,3.0)`,survival+resistance,`/time set day`;HUD 7 组件开启。
- **HUD/NameTag:PASS** — `names=true`(初始 false)、`nameScale=100`、`worldEsp=true`;`01-hud-nametag.png`:HUD/Player/Resistance/Inventory/Keystrokes 正常,Pig 单个青色 `Entity` 标签 + 青色 ESP 框(单标签,无旧双画)。未做 true→false 二次关闭截图/150 缩放。
- **Stealer:PASS** — 普通箱 `diamond_sword`+`apple`:`menu open rows=3 title=Chest chestCount=2 invCount=0`→`take slot=0 diamond_sword window=1`、`take slot=1 apple window=1`→`close reason=no_eligible chestCount=0 invCount=2`;`02-stealer.png` 热键栏苹果+剑、HUD 同步;`stealer=false`。
- **InvManager:PASS** — `container.0 dirt5 / container.9..12` 布局;`invManagerDelay=50`、`invManager=true` 按 E:`plan moves=3 clicks=7 invCount=33`→`sorted`→`after slot=0 dirt5 / slot=9 dirt20 / slot=10 stone3 / slot=11 diamond5`;`03-invmanager.png` 保存;关闭后 `stop reason=disabled`(ack rev 20)。
- **离世/重进** — ack `invManager 20 false | not-ready`;重进 `logged in ... at (0.5,101,0.5)`;ack `invManager 20 false | 734089028852`;`04-rejoin.png` 已保存;无 fault/旧双路径。
- **日志/异常/清理**:仅共享 `[Nocturne]` 单路径;bad 0;`FATAL` 0、`world render unavailable` 0、无 `frames.jsonl`;`Exception` 10 为降级世界 `No key range in MapLike`、离线认证/Realms 等既有环境告警,非产品异常。状态/launch 已保存;已停止游戏/隔离桌面,无残留;未提交。
- **未覆盖**:NameTag true→false 关闭截图、nameScale 150、中文、大箱/末影箱、GUI 焦点/legacy。
