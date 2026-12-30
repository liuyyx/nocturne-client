# Fabric 1.14.4 迁移后真机冒烟(2026-12-29)

## 结论:PASS(核心)
- **构建**:`/tmp/nocturne-r4-all/fabric/1.14.4/probe.jar` → `/tmp/r4-1144/probe.jar`,**293843 B**,sha256 `313baf17b94fadc7d9ab1a1f0a073b389569c3c1a024332341e7eab2878e68a1`(核实含 `fabric.mod.json`);独立 save(`reference-1.21.1` 副本)+ 临时 state;缓存 `~/.cache/nocturne-fabric-p00/1.14.4`(无 quickplay,手动 Singleplayer→Reference→Load Anyway);无 FRAMES/FIXTURE。启动日志确认 `nocturneprobe` 加载与 `[Nocturne]` 日志。
- **HUD/NameTag** — `names=true`(初始 false)、`nameScale=100`、`worldEsp=true`、HUD 7 组件;`01-hud-nametag.png`:HUD/Target/Inventory/Keystrokes/ArrayList 正常,Pig 单个青色 `Entity` 标签 + 青色 ESP 框(单标签,无旧双画)。注:本轮只验证 false→true 显示单标签,未再做 true→false 二次关闭截图;未测 100→150。
- **Stealer** — 普通箱 `(0,102,2)`:`menu open rows=3 title=Chest chestCount=2 invCount=0`→`take slot=0 diamond_sword window=1`、`take slot=1 apple window=1`→`close reason=no_eligible chestCount=0 invCount=2`;`02-stealer.png` 热键栏苹果+剑、HUD 图标更新;`stealer=false`。
- **InvManager** — `/clear` 后 `hotbar.0 dirt5 / inventory.0..3` 布局;`invManagerDelay=50`、`invManager=true` 按 E:`plan moves=3 clicks=7 invCount=33`→`sorted`→`after slot=0 dirt5 / slot=9 dirt20 / slot=10 stone3 / slot=11 diamond5`;`03-invmanager.png` GUI 与 HUD `5 | 20 3 5`;关闭后 `stop reason=disabled`。
- **离世/重进** — Save and Quit:ack `invManager 20 false | not-ready`;重进 `logged in ... at (0.5,101,0.5)`;ack `invManager 20 false | 18884151054281`;`04-rejoin.png` HUD `5 | 20 3 5`、Name Tags/ESP 恢复,无 fault/旧写日志。
- **日志/异常/清理**:仅共享 `[Nocturne]`/单路径,无旧双路径;bad 0;`FATAL` 0、`world render unavailable` 0、无 `frames.jsonl`;`Exception` 739 主要为 1.14.4 降级 1.21.1 存档的 chunk 解码 `Couldn't load chunk`/`Failed to save chunk`(ArrayIndexOutOfBounds)与离线/资源告警,属降级世界环境问题,非 Nocturne 产品异常。状态/launch 已保存;已停止游戏/隔离桌面,无残留;未提交。
- **未覆盖**:NameTag true→false 关闭截图、nameScale 150、中文、大箱/末影箱、GUI 焦点、legacy。
