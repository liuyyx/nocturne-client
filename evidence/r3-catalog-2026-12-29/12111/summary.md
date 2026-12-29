# ModuleCatalog 回归 - Fabric 1.21.11(2026-12-29)

## 结论:PASS(最小核心:NameTag/Stealer/重进)
- **构建**:`/tmp/nocturne-r3-catalog/probe-1.21.11.jar` → `/tmp/cat-12111/probe.jar`,**291739 B**,sha256 `2cfcaf9083f233c0a67d4b39121a7bd0c45db714954a007ea3e288e05eb2c1a7`(匹配 summary);独立 save(`reference-p00-20261219` 副本)/state;缓存 `~/.cache/nocturne-fabric-p00/1.21.11`、`PROBE_QUICKPLAY=1`;无 FRAMES/FIXTURE。1.21.11 Xwayland 下 `xdotool` 修饰符失效,聊天用 `xdotool type` + `wchord` 输入 `:`/`_`,目标用小写 `nocturnetest`(测试输入工具限制)。
- **进入世界**:Welcome→Continue 进入世界(初始 `0.5,4,0.5`),click 聚焦后 creative 建 y=100 平台(40 块),chest `(0,102,2)`,Pig `(-1.5,101,3.0)`,survival+resistance,`/time set day`;HUD 全开。
- **NameTag:PASS** — `names true`、`nameScale 16 150`、`names 17 false`、`names 18 true`、`nameScale 19 100`;`01-names-100.png` 单个 `Entity` 标签(未命名 Pig);`02-names-150.png` 标签放大;`03-names-off.png` 标签消失;恢复 100/true,无旧双画。
- **Stealer:PASS** — 普通箱 `diamond_sword`+`apple`:`menu open rows=3 title=Chest chestCount=2 invCount=0`→`chest slot=0 diamond_sword`/`slot=1 apple`→`take slot=0 diamond_sword window=1`、`take slot=1 apple window=1`→`close reason=no_eligible chestCount=0 invCount=2`;`04-stealer.png` 热键栏 apple+sword、HUD 两图标;ack idle;`stealer=false`。
- **离世/重进:PASS** — Save and Quit:ack `stealer 21 false | not-ready`;重进 `logged in ... at (0.5,101,0.5)`;日志仅 `killaura/scaffold world changed`,无旧 target/plan/stealer 残留;ack `stealer 21 false | 14483485052271`;`05-rejoin.png` HUD/标签恢复无异常。
- **日志/异常/清理**:仅共享 `[Nocturne]` 单路径,无旧 names/StealerOverlay/Hud 双路径;bad 0;`FATAL` 0、`world render unavailable` 0、无 `frames.jsonl`;`Exception` 28 为离线 auth/缺 assets objects/旧 reference Forge 属性解码等既有环境告警。状态/launch 已保存;已停止游戏/隔离桌面,无残留;未提交 git。
- **未覆盖**:本轮未测 InvManager/KillAura/Scaffold/GUI 焦点/大箱/末影箱。
