# Fabric 1.18.1 迁移后真机冒烟(2026-12-29)

## 结论:PASS(核心)
- **构建**:`/tmp/nocturne-r4-all/fabric/1.18.1/probe.jar` → `/tmp/r4-1181/probe.jar`,**296286 B**,sha256 `177d63966fbc6d52955648a22a208d07ac7d707bcf8de09c5ef4ded9583874fa`(含 `fabric.mod.json`);独立 save(`reference-1.21.1` 副本)+ 临时 state;缓存 `1.18.1`(手动 Singleplayer→Reference→Load Anyway→I Know What I'm Doing!);无 FRAMES/FIXTURE;日志确认 `nocturneprobe` 加载。
- **HUD/NameTag** — `names=true`、`nameScale=100`、`worldEsp=true`、HUD 7 组件;`01-hud-nametag.png`:HUD/Player/Resistance/Inventory/Keystrokes 正常,Pig 单个青色 `Entity` 标签 + ESP 框(单标签,无旧双画)。注:仅验证 false→true 显示单标签,未再做 true→false 二次关闭截图;未测 150。
- **Stealer** — 普通箱 `(0,102,2)`:`menu open rows=3 title=Chest chestCount=2 invCount=0`→`take slot=0 diamond_sword window=1`、`take slot=1 apple window=1`→`close reason=no_eligible chestCount=0 invCount=2`;`02-stealer.png` 热键栏苹果+剑、HUD 图标更新;`stealer=false`。
- **InvManager** — `container.0 dirt5 / container.9..12` 布局;`invManagerDelay=50`、`invManager=true` 按 E:`plan moves=3 clicks=7 invCount=33`→`sorted`→`after slot=0 dirt5 / slot=9 dirt20 / slot=10 stone3 / slot=11 diamond5`;`03-invmanager.png` GUI 与 HUD `5 | 20 3 5`;关闭后 `stop reason=disabled`。
- **离世/重进** — ack `invManager 20 false | not-ready`;重进 `logged in ... at (0.5,101,0.5)`;ack `invManager 20 false | 19188732782618`;`04-rejoin.png` HUD `5 | 20 3 5`、标签/ESP 恢复,无 fault。
- **日志/异常/清理**:仅共享 `[Nocturne]` 单路径,无旧双路径;bad 0;`FATAL` 0、`world render unavailable` 0、无 `frames.jsonl`;`Exception` 6 为降级世界 `Unknown structure start`/`WorldGenSettings MapLike`/`Recoverable errors` 与离线资源告警,非产品异常。状态/launch 已保存;已停止游戏/隔离桌面,无残留;未提交。
- **未覆盖**:NameTag true→false 关闭截图、nameScale 150、中文、大箱/末影箱、GUI 焦点/legacy。
