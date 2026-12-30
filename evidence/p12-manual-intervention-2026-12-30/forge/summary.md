# P12.3 InvManager 手动介入竞态 - Forge 1.8.9(2026-12-30)

## 结论:PASS(手动介入触发旧计划失效并从新快照重排;手动布局不保留为启用模块预期)
- **构建**:`/tmp/nocturne-r4-fix/forge189-probe.jar` → `/tmp/p12-manual-forge/game/mods/nocturne-probe.jar`,**442660 B**,sha256 `41d4a5de02b98fa13252b3f926c4772f88103f9f94b76dacb49cf34fa7b51ae1`(核实匹配);独立 game/state/存档副本(`新的世界` 升级);`NOCTURNE_SOFTWARE_GL=1`;无 GUI overlay;未设 FRAMES/FIXTURE/STEALER/`NOCTURNE_KA_*`。
- **场景/初始布局**:creative 铺设 y=100 石平台后/survival+resistance;slot0 dirt×5、slot9 dirt×10、slot10 diamond×5、slot11 dirt×10、slot12 stone×3(`00-layout.png`/`04-layout2.png`);`invManagerDelay=500`、`invManager=true`,按 E 打开背包;约 **508ms** 后出现 `invmanager plan moves=3 clicks=7 invCount=33`。
- **手动操作(坐标/时刻)**:
  - plan 日志出现后 **48.4ms** 发送 desk-input:move/click `(604,443)`(**slot9**,拾起 dirt10×10),约 85ms 后 move/click `(859,443)`(**slot13 空槽**,放下);
  - `05-after-manual2.png`:row1 变为 `[空, diamond5, dirt10, stone3, dirt10]`(**slot9 空、slot13 有 dirt10×10**),布局 `04-layout2.png`→`05-after-manual2.png` 确认手动移动发生在 plan 第一 move 之前。
- **执行日志**:
  - `invmanager menu open invCount=33`;`before slot=0 dirt5 / slot=9 dirt10 / slot=10 diamond5 / slot=11 dirt10 / slot=12 stone3`;`plan moves=3 clicks=7 invCount=33`
  - 拾起瞬间:`menu open invCount=23`;`before slot=0 dirt5 / slot=10 diamond5 / slot=11 dirt10 / slot=12 stone3`;`plan moves=3 clicks=7 invCount=23`;`move index=1/3 clicks=2 slots=11,9`
  - 放下后:`menu open invCount=33`;`before slot=0 dirt5 / slot=10 diamond5 / slot=11 dirt20 / slot=12 stone3`;`plan moves=3 clicks=7 invCount=33`;`move index=1/3 slots=11,9`;`move index=2/3 slots=12,10,12`
  - 期间出现 **`[Nocturne] inventory write confirm-mismatch`**(1 次),旧计划被拒/新快照重建;无 `write_rejected`/fault。
- **最终槽位(`07-after-plan2.png`)**:row1 `[dirt20, stone3, diamond5, 空, 空]`;slot13 的 dirt10 被新计划合并回 slot9,**手动改动未保留(被新计划重排覆盖)**;无死循环/后续写入。
- **日志/异常/清理**:仅共享 `[nocturne.*Bindings]` 单路径,无旧双路径;`FATAL` 0、`Exception` 0、`world render unavailable` 0、无 `frames.jsonl`;bad 仅预期 `inventory write confirm-mismatch`;无 fault/write_rejected。状态/forge-client.log/launch 已保存;已停止游戏/隔离桌面,无 launchwrapper 残留;未提交。
- **说明**:首次尝试 desk-input 坐标误用(416,430)未命中槽位、布局未变(计划正常完成);按 `00-layout.png` 实际窗口坐标修正为 (604,443)/(859,443) 后有效重试。

## 判定细化
- 手动介入检测/旧计划失效:**PASS**(`inventory write confirm-mismatch` 取消旧计划,未出现旧计划残留写入/死循环/异常)。
- 新快照重排:**PASS**(随后基于当前快照重新规划并按启用中的 InvManager 排序;slot13 dirt10 被合并回 slot9 dirt20 属启用模块的正常重排,不是旧计划残留)。
- 无死循环/异常/FATAL/frames/旧双路径:**PASS**。
- **未覆盖**:未测试“手动介入后立即关闭/禁用 InvManager”场景(验证旧计划是否在禁用瞬间完全无后续写入)。

## 证据
`evidence/p12-manual-intervention-2026-12-30/forge/`:
`summary.md`、`forge-client.log`、`launch.json`、`request`、`ack`、`runtime`、`latency.jsonl`、`00-layout.png`、`04-layout2.png`、`05-after-manual2.png`、`06-mid2.png`、`07-after-plan2.png`。
