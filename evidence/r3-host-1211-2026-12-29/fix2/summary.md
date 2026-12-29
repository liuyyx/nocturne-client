# Fabric 1.21.1 Stealer 修复2复测(2026-12-29)

## 结论:PASS(Stealer 双物品 + InvManager 无回归)
- **构建**:`/tmp/nocturne-r3-1211-fix2/fabric/1.21.1-probe.jar` → `/tmp/r3-host-1211-fix2/probe.jar`,**282988 B**,sha256 `0448855877a621ccd9fc149961d5a732f4cffb91de2d963164770f3a47face02`(匹配);独立 `/tmp/r3-host-1211-fix2/save`(reference-1.21.1 副本)+ 临时 state;`probe/fabric/run.sh ~/.cache/nocturne-fabric-p00/1.21.1`、`PROBE_QUICKPLAY=1`;未设 FRAMES/FIXTURE。
- **场景**:Welcome→Continue;creative 建 y=100 石平台(49 块),chest `(0,102,3)`;玩家 `(0.5,101,0.5)` yaw0 pitch0;survival + resistance;HUD 面板开启。
- **Stealer(普通箱 diamond_sword + apple):PASS**
  - `stealer enabled=true`
  - `stealer menu open rows=3 title=Chest chestCount=2 invCount=0`(仅 **1 次**,重复 menu open 消失)
  - `stealer chest slot=0 item=diamond_sword count=1` / `slot=1 item=apple count=1`
  - `stealer take slot=0 item=diamond_sword name=diamond_sword count=1 window=1`
  - `stealer take slot=1 item=apple name=apple count=1 window=1`
  - `stealer close reason=no_eligible chestCount=0 invCount=2`(**apple 不再残留,纸箱 chestCount=0**)
  - ack `stealer 15 true | idle`;`01-stealer.png`:界面自动关闭,hotbar 同时出现 apple 与 diamond_sword;HUD inventory 面板显示两件物品(确认快照更新)。
  - `stealer=false`(rev 16);无 fault/confirm-mismatch/write_rejected。
- **InvManager(无回归):PASS**
  - `/clear @s` 后 `container.0 dirt5 / .9 dirt10 / .10 diamond5 / .11 dirt10 / .12 stone3`;`invManagerDelay=50`、`invManager=true`,按 E:
    - `invmanager plan moves=3 clicks=7 invCount=33`
    - `move index=1/3 clicks=2 slots=11,9`;`2/3 clicks=3 slots=12,10,12`;`3/3 clicks=2 slots=12,11`
    - `sorted moves=3 clicks=7 invCount=33`;`after slot=0 dirt5 / slot=9 dirt20 / slot=10 stone3 / slot=11 diamond5`(热键栏不变)
    - `02-invmanager.png`:背包排序结果正确、HUD inventory `5 | 20 3 5`。
  - 开界面时 `invManager=false` → `enabled=false`、`stop reason=disabled`(rev 19);无后续写入。
- **日志/异常**:仅共享 `[Nocturne]`/`Bindings` 单路径,无旧 names/StealerOverlay/Hud 双路径;`confirm-mismatch`/`write_rejected`/`fault` 0;`FATAL` 0、`world render unavailable` 0、无 `frames.jsonl`;`Exception` 18 为离线 auth/缓存缺 assets objects(`NoSuchFileException /assets/objects/...`)等既有环境告警,非产品异常。
- **清理**:`request`/`ack`/`runtime`/`latency.jsonl`/`launch.json` 已保存;已停止游戏/隔离桌面(`state=stopped`),无 KnotClient 残留;未提交 git。

## 未覆盖/说明
- 本轮仅复测 Stealer 双物品与 InvManager 排序;未重复测试 NameTag/RSHIFT/离世重进(前轮同结构已 PASS 且本次无相关改动)。
- 未测大箱/末影箱/容量满/其他食物;未改源码。

## 证据
`evidence/r3-host-1211-2026-12-29/fix2/`:
`summary.md`、`launch.log`、`launch.json`、`request`、`ack`、`runtime`、`latency.jsonl`、`01-stealer.png`、`02-invmanager.png`。
