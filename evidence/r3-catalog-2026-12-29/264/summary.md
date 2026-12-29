# ModuleCatalog 回归 - Fabric 26.4(2026-12-29)

## 结论:PASS(最小核心:NameTag/Stealer/重进)
- **构建**:`/tmp/nocturne-r3-catalog/probe-26.4.jar` → `/tmp/cat-264/probe.jar`,**290933 B**,sha256 `5169683bef7994959221bf7e16a9f6b17ca00a8f9e5b4f2917473889f7d48937`(匹配 summary);独立 save(`reference-1.21.1` 副本升级)/state;缓存 `~/.cache/nocturne-fabric-p00/26.4`、`PROBE_QUICKPLAY=1`;无 FRAMES/FIXTURE。
- **进入世界**:Welcome→Continue、升级确认→I Know What I'm Doing→Join Yes;初始 `-3.5,83,-2.5`;creative 建 y=100 平台,chest `(0,102,2)`,Pig `(-1.5,101,3.0)`,survival+resistance,`/time set day`;HUD 全开。
- **NameTag:PASS** — `names true`、`nameScale 16 150`、`names 17 false`、`names 18 true`、`nameScale 19 100`;`01-names-100.png` 单个 `Pig` 标签;`02-names-150.png` 标签放大;`03-names-off.png` toast `Name Tags disabled` 后标签消失;恢复 100/true,无旧双画。
- **Stealer:PASS** — 普通箱 `diamond_sword`(slot0)+`apple`(slot1):`menu open rows=3 title=Chest chestCount=2 invCount=0`→`chest slot=0 diamond_sword`/`slot=1 apple`→`take slot=0 diamond_sword window=1`、`take slot=1 apple window=1`→`close reason=no_eligible chestCount=0 invCount=2`;`04-stealer.png` 热键栏 apple+sword、HUD 两图标;ack idle;`stealer=false`。
- **离世/重进:PASS** — Save and Quit:ack `stealer 21 false | not-ready`;重进 `logged in ... at (0.5,101,0.5)`;日志仅 `killaura/scaffold world changed`,无旧 target/plan/stealer 残留;ack `stealer 21 false | 14350897971411`;`05-rejoin.png` HUD/标签恢复,无同帧快照清空/失效异常。
- **日志/异常/清理**:仅共享 `[Nocturne]` 单路径,无旧 names/StealerOverlay/Hud 双路径;bad(confirm-mismatch/write_rejected/fault) 0;`FATAL` 0、`world render unavailable` 0、无 `frames.jsonl`;`Exception` 40 为离线 auth/缺 assets objects 等既有环境告警。状态/launch 已保存;已停止游戏/隔离桌面,无残留;未提交 git。
- **未覆盖**:本轮未测 InvManager/KillAura/Scaffold/GUI 焦点/大箱/末影箱;NameTag 使用未命名 Pig。
