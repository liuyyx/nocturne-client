# Fabric 1.15.2 迁移后真机冒烟(2026-12-29)

## 结论:PASS(核心)
- **构建**:`/tmp/nocturne-r4-all/fabric/1.15.2/probe.jar` → `/tmp/r4-1152/probe.jar`,**292805 B**,sha256 `e92bb4f8e57b9c0e6fb8cf84937e69b41b2ec49813c80b136029313296159a92`(含 `fabric.mod.json`);独立 save(`reference-1.21.1` 副本)+ 临时 state;缓存 `1.15.2`(手动 Singleplayer→Reference→Load Anyway);无 FRAMES/FIXTURE;日志确认 `nocturneprobe` 加载。
- **HUD/NameTag** — `names=true`、`nameScale=100`、`worldEsp=true`、HUD 7 组件;`01-hud-nametag.png`:HUD/Player/Resistance/Inventory/Keystrokes 正常,Pig 单个青色 `Entity` 标签 + ESP 框(无旧双画)。注:仅验证 false→true 显示单标签,未做 true→false 二次关闭截图;未测 150。
- **Stealer** — 普通箱 `(0,102,2)`:`menu open rows=3 title=Chest chestCount=2 invCount=0`→`take slot=0 diamond_sword window=1`、`take slot=1 apple window=1`→`close reason=no_eligible chestCount=0 invCount=2`;`02-stealer.png` 热键栏苹果+剑、HUD 图标更新;`stealer=false`。
- **InvManager** — `hotbar.0 dirt5 / inventory.0..3` 布局;`invManagerDelay=50`、`invManager=true` 按 E:`plan moves=3 clicks=7 invCount=33`→`sorted`→`after slot=0 dirt5 / slot=9 dirt20 / slot=10 stone3 / slot=11 diamond5`;`03-invmanager.png` GUI 与 HUD `5 | 20 3 5`;关闭后 `stop reason=disabled`。
- **离世/重进** — ack `invManager 20 false | not-ready`;重进 `logged in ... at (0.5,101,0.5)`;ack `invManager 20 false | 19023214894311`;`04-rejoin.png` HUD `5 | 20 3 5`、Name Tags/ESP 恢复,无 fault。
- **日志/异常/清理**:单路径共享 `[Nocturne]`,无旧双路径;bad 0;`FATAL` 0、`world render unavailable` 0、无 `frames.jsonl`;`Exception` 1 为离线 Realms 告警(另有降级世界 chunk 缺失 ERROR,非产品异常)。状态/launch 已保存;已停止游戏/隔离桌面,无残留;未提交。
- **未覆盖**:NameTag true→false 关闭截图、nameScale 150、中文、大箱/末影箱、GUI 焦点/legacy。
