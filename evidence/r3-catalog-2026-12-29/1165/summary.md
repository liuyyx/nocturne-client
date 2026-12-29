# ModuleCatalog 回归 - Fabric 1.16.5(2026-12-29)

## 结论:PASS(HUD/NameTag/Stealer/InvManager/重进)
- **构建**:`/tmp/nocturne-r3-catalog/probe-1.16.5.jar` → `/tmp/cat-1165/probe.jar`,**288901 B**,sha256 `238a4467d5621ac54d34fe86d72606e83a1c8a8f66e2f91f5f04951de4300b83`(匹配 summary);独立 game(缓存 `mods/*.jar` + probe.jar,Java8 手动 `KnotClient` 1.16.5)、临时 state、存档副本(既有 1.16.5 Reference 平台/箱子);无 FRAMES/FIXTURE。缓存无 `fabric-api.jar`,沿用等价手动启动。
- **HUD/World/NameTag:PASS** — `names=true`、`nameScale=100`、`worldEsp=true`、HUD 全开;`01-hud-nametag.png`:HUD/Target/Inventory/Keystrokes/ArrayList 正常,世界多实体各显示青色 `Entity` 单标签与青色 ESP 标记(标签密集重叠来自多实体,非同一实体双画)。
- **Stealer:PASS** — 普通箱 `(-27,102,284)` 用 1.16.5 `/replaceitem block` 放 `diamond_sword`(slot0)+`apple`(slot1):`menu open rows=3 title=Chest chestCount=2 invCount=33`→`take slot=0 diamond_sword window=1`、`take slot=1 apple window=1`→`close reason=no_eligible chestCount=0 invCount=35`;`02-stealer.png` 热键栏 apple+sword、HUD 图标更新;`stealer=false`。
- **InvManager:PASS** — `/clear @s` 后 `hotbar.0 dirt5`、`inventory.0 dirt10`、`.1 diamond5`、`.2 dirt10`、`.3 stone3`;`invManagerDelay=50`、`invManager=true` 按 E:`plan moves=3 clicks=7 invCount=33`→`sorted moves=3 clicks=7`→`after slot=0 dirt5 / slot=9 dirt20 / slot=10 stone3 / slot=11 diamond5`;`03-invmanager.png` GUI 与 HUD `5 | 20 3 5`;关闭后 `stop reason=disabled`。
- **离世/重进:PASS** — Save and Quit:ack `invManager 22 false | not-ready`;重进 `logged in ... at (-26.86,101,282.15)`;日志仅 `killaura/scaffold world changed`,无旧 target/plan/stealer 残留;ack `invManager 22 false | 14037160617280`;`04-rejoin.png` HUD `5 | 20 3 5`、Name Tags/ESP 列表恢复。
- **日志/异常/清理**:仅共享 `[Nocturne]` 单路径,无旧双路径;bad 0;`FATAL` 0、`world render unavailable` 0、无 `frames.jsonl`;`Exception` 1 为 1.16.5 离线 Realms 告警(既有环境项)。`launch.log`/状态文件已保存;已停止游戏/隔离桌面,无残留;未提交 git。
- **未覆盖**:KillAura/Scaffold 本轮未单测(前轮已覆盖);未测大箱/末影箱/容量满/GUI 焦点/legacy。
