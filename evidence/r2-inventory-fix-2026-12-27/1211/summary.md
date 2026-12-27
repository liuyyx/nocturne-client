# R2 审查修复复测 — Fabric 1.21.1（2026-12-27）

## 结论
- **Stealer apple：PASS（修复生效）** — 单箱 apple 成功 take，箱子空、背包+HUD 更新。
- **Stealer diamond_sword：PASS** — 原有非食物取物未破坏。
- **InvManager：PASS** — `plan moves=3 clicks=7`、sorted/after、HUD 快照 `[5 | 20 3 5]`、关闭 disabled。
- **NameTags：PASS** — `names` 开关、`nameScale=200` 放大、`names=false` 标签消失/恢复。
- **未覆盖**：Esc 离世→重进同存档（时间盒跳过）。

## 环境/命令
- 严格仅隔离桌面 `mcp-niri_cua_isolated`（先 `desktop stop` 清理残留）；未提交 git；未改源码；无 GUI overlay（游戏内 HUD）。
- 当前重建缓存 jar：`~/.cache/nocturne-fabric-p00/1.21.1/probe.jar`，**249802 B**，2026-12-27 19:55，sha256 `22c93ee9ca0a44dd26dea07ba0adeb96d4375184312d731c1059d2ffda44b12f`；`unzip -l` 含 `nocturne/InventoryRuntime.class`、`InventoryBindings.class`。
- 启动：`NOCTURNE_STATE=/tmp/r2-fix-1211/state TEST_SAVE=/tmp/r2-fix-1211/save PROBE_JAR=<cache>/probe.jar PROBE_QUICKPLAY=1 bash probe/fabric/run.sh <cache>/1.21.1`（`env -u WAYLAND_DISPLAY DISPLAY=:3 XAUTHORITY=...`）；Welcome→Continue 后入世。
- 场景：`/fill 5 100 -3 8 100 4 stone`、`/tp @s 6.5 101 -1.5 0 10`，箱子 `(6,102,0)`；state 会话 `88888888-9999-aaaa-bbbb-cccccccccccc`（无 GUI 手工写 `state/runtime` marker 采样 ack `active`）。

## 1. Stealer apple（PASS）
- `/setblock 6 102 0 minecraft:chest`、`/item replace block 6 102 0 container.0 with minecraft:apple 1`、`/clear @s`、`stealer=true`（ack `stealer 2 true`）；右键开箱日志：
  - `stealer menu open rows=3 title=Chest chestCount=1 invCount=0`
  - `stealer chest slot=0 item=apple count=1`
  - `stealer take slot=0 item=apple name=apple count=1 window=1`
  - `stealer close reason=no_eligible chestCount=0 invCount=1`
- 截图 `01-stealer-before.png`（HUD inventory 空）→ `02-stealer-apple.png`（HUD inventory 出现 apple 槽位、快捷栏 apple、箱子空、界面关闭、toast `Chest Stealer enabled`）。

## 2. Stealer diamond_sword（PASS）
- `/item replace block 6 102 0 container.0 with minecraft:diamond_sword 1`、`/clear @s` 重开箱：
  - `stealer menu open rows=3 title=Chest chestCount=1 invCount=0`
  - `stealer chest slot=0 item=diamond_sword count=1`
  - `stealer take slot=0 item=diamond_sword name=diamond_sword count=1 window=2`
  - `stealer close reason=no_eligible chestCount=0 invCount=1`
  - 截图 `03-stealer-sword.png`。

## 3. InvManager（PASS）
- `/clear @s` + `container.0 dirt 5`、`container.9 dirt 10`、`container.10 diamond 5`、`container.11 dirt 10`、`container.12 stone 3`；`invManagerDelay=50`、`invManager=true`；E 打开背包：
  - `invmanager menu open invCount=33`
  - `before slot=0 dirt:0 count=5 / slot=9 dirt:0 count=10 / slot=10 diamond:0 count=5 / slot=11 dirt:0 count=10 / slot=12 stone:0 count=3`
  - `plan moves=3 clicks=7 invCount=33`
  - `move index=1/3 clicks=2 slots=11,9`、`2/3 clicks=3 slots=12,10,12`、`3/3 clicks=2 slots=12,11`
  - `sorted moves=3 clicks=7 invCount=33`、`clean invCount=33`
  - `after slot=0 dirt:0 count=5`（热键栏不变）、`slot=9 dirt:0 count=20`、`slot=10 stone:0 count=3`、`slot=11 diamond:0 count=5`
- 截图 `04-inv-after.png` + `05-names-200.png` 左下 HUD inventory 显示 `5 | 20 3 5`（确认快照）。
- 关闭：`invmanager stop reason=screen_closed moves=3`；`invManager=false` → `invmanager enabled=false`；无后续写入。

## 4. NameTags（PASS）
- `/setblock 6 102 0 air`、`/summon minecraft:pig 6.5 101 2.5`、`/tp @s 6.5 101 -1.5 0 0`；
- `names=true`、`nameScale=200`：日志 `nameScale 200 fontHeight 18`，`05-names-200.png` 显示放大青色 `Entity` 标签（Pig 未命名）；
- `names=false`：`06-names-off.png` toast `Name Tags disabled`、标签消失；
- `names=true`：`07-names-on.png` 标签恢复；写 runtime marker 后 ack `names 10 true` + `active`。

## 状态/日志/清理
- `request`/`ack`/`runtime`/`latency.jsonl`/`hello`/`launch.log` 已保存到证据目录；无 `frames.jsonl`。
- `FATAL` 0、`world tick unavailable` 0、`world render unavailable` 0；Exception 18 为离线认证 `publickeys` 超时、缺失 assets、Narrator flite 等既有启动告警，无产品功能异常。
- 游戏已关闭、隔离桌面已停止（`state: stopped`），无残留进程。

## 未覆盖
- Esc 离世→Save and Quit→重进同存档的 NameTags/HUD/旧计划残留验证未执行（时间盒）。
- 未测 `nameScale` 其他取值/非法值（本轮仅 200 与 names 开关）；单 Pig 样本。
- Stealer `active` token 未单独采样（仅日志与最终 names `active`；InvManager 关闭日志/ack false 确认）。

## 证据
`evidence/r2-inventory-fix-2026-12-27/1211/`：
`summary.md`、`launch.log`、`01-stealer-before.png`、`02-stealer-apple.png`、`03-stealer-sword.png`、`04-inv-after.png`、`05-names-200.png`、`06-names-off.png`、`07-names-on.png`、`request`、`ack`、`runtime`、`latency.jsonl`、`hello`。
