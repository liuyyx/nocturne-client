# P12.3 InvManager 手动介入竞态 - Fabric 1.21.1(2026-12-30)

## 结论:PASS(手动介入触发旧计划失效并从新快照重排;手动布局不保留为启用模块预期)
- **构建**:`/tmp/nocturne-r4-fix/fabric/1.21.1/probe.jar` → `/tmp/p12-manual-1211/probe.jar`,**296250 B**,sha256 `c7f236d5a9499b151000fd3e65283f8d89313fa8857f26d97b39ffecd0635eb9`(匹配);独立 save(`reference-1.21.1` 副本)/临时 state;`probe/fabric/run.sh ~/.cache/nocturne-fabric-p00/1.21.1`、`PROBE_QUICKPLAY=1`;无 FRAMES/FIXTURE/GUI overlay。
- **初始布局**:slot0 dirt×5;slot9 dirt×10;slot10 diamond×5;slot11 dirt×10;slot12 stone×3(`03-layout2.png`/`00-layout.png`);`invManagerDelay=500`、`invManager=true`、按 E 打开背包;程序轮询日志,约 **563.7ms** 后出现 `invmanager plan moves=3 clicks=7 invCount=33`(此前 500ms 延迟期间已进入 plan 确认窗口)。
- **手动操作(坐标/时刻)**:
  - plan 日志出现后 **45.3ms** 发送 desk-input:先 move/click `(416,440)`(**slot9**,拾起 dirt10×10),约 85ms 后 move/click `(672,440)`(**slot13 空槽**,放下该组);
  - `04-after-manual2.png`:row1 变为 `[空, diamond5, dirt10, stone3, dirt10]`(**slot9 空、slot13 有 dirt10×10**),确认手动移动成功发生在 plan 第一 move 之前;布局证据 `03-layout2.png`→`04-after-manual2.png`。
- **执行日志(完整片段)**:
  - `[20:16:39] invmanager menu open invCount=33`;`before slot=0/9/10/11/12 ...`;`plan moves=3 clicks=7 invCount=33`
  - 手动拾起/移动瞬间:`[20:16:39] invmanager menu open invCount=23`(光标持有 dirt10);`before slot=0 item=dirt5 / slot=10 diamond5 / slot=11 dirt10 / slot=12 stone3`;`plan moves=3 clicks=7 invCount=23`;`move index=1/3 clicks=2 slots=11,9`
  - 手动放下后:`[20:16:40] invmanager menu open invCount=33`;`before slot=0 dirt5 / slot=10 diamond5 / slot=11 dirt20 / slot=12 stone3`;`plan moves=3 clicks=7 invCount=33`;`move index=1/3 slots=11,9`;`move index=2/3 slots=12,10,12`
  - 期间出现 **`[Nocturne] inventory write confirm-mismatch`**(1 次) → 检测到手动状态与旧计划期望不一致,旧 plan 被拒/重建;无 `write_rejected`/fault。
- **最终槽位(`06-after-plan2.png`)**:row1 `[dirt20, stone3, diamond5, 空, 空]`;slot13 的 dirt10 被新 plan 合并回 slot9,**手动改动未保留(被新 plan 重排覆盖)**;InvManager 已自动关闭/禁用,无死循环、无后续写入日志。
- **日志/异常/清理**:仅共享 `[Nocturne]`/单路径,无旧双路径;`FATAL` 0、`Exception` 18(离线 auth/缺 assets 环境告警)、`world render unavailable` 0、无 `frames.jsonl`;bad 命中 1 次为预期 `inventory write confirm-mismatch`;无 fault/write_rejected。状态/launch 已保存;已停止游戏/隔离桌面,无残留;未提交。
- **说明**:首次尝试 desk-input `move` 缺少视口参数导致点击未移动(布局不变、无 invalidation),已修正为 `move x y 1280 800` 并重试成功;本结论基于第二次有效竞态。

## 判定细化
- 手动介入检测/旧计划失效:**PASS**(`inventory write confirm-mismatch` 取消旧计划,未出现旧计划残留写入/死循环/异常)。
- 新快照重排:**PASS**(随后基于当前快照重新规划并按启用中的 InvManager 排序;slot13 dirt10 被合并回 slot9 dirt20 属启用模块的正常重排,不是旧计划残留)。
- 无死循环/异常/FATAL/frames/旧双路径:**PASS**。
- **未覆盖**:未测试“手动介入后立即关闭/禁用 InvManager”场景(验证旧计划是否在禁用瞬间完全无后续写入)。

## 证据
`evidence/p12-manual-intervention-2026-12-30/1211/`:
`summary.md`、`launch.log`、`launch.json`、`request`、`ack`、`runtime`、`latency.jsonl`、`00-layout.png`、`03-layout2.png`、`04-after-manual2.png`、`05-mid2.png`、`06-after-plan2.png`(以及首轮无效点击的 `01/02`)。
