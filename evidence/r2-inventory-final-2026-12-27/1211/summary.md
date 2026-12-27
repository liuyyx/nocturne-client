# R2 最终真机复测 — Fabric 1.21.1（2026-12-27）

## 结论
- **Stealer apple：PASS**；**diamond_sword：PASS**
- **InvManager：PASS**（`plan moves=3 clicks=7`、sorted/after、HUD `5 | 20 3 5`、关闭 disabled，无重复/跨窗写入）
- **R1 NameTags 边缘：PASS**（names/nameScale=100 标签可见；300 拒绝；Esc→Save and Quit→重进同存档标签恢复且无残留/双画）
- 无 `frames.jsonl`、`FATAL` 0、无产品异常。

## 环境/命令
- 严格仅隔离桌面 `mcp-niri_cua_isolated`（先 stop 清理残留）；未提交 git；未改源码；无 GUI overlay。
- 当前重建缓存 jar：`~/.cache/nocturne-fabric-p00/1.21.1/probe.jar`，**256274 B**，2026-12-27 20:36，sha256 `d375f5318960849b5f53b072b16871e957ffa66002df9aa0f4e4cfa9153d162d`；`unzip -l` 含 `nocturne/InventoryRuntime.class`、`nocturne/InventoryTickRunner.class`、`nocturne/InventoryBindings.class`。
- 启动：`NOCTURNE_STATE=/tmp/r2-final-1211/state TEST_SAVE=/tmp/r2-final-1211/save PROBE_JAR=<cache>/probe.jar PROBE_QUICKPLAY=1 bash probe/fabric/run.sh <cache>/1.21.1`（`env -u WAYLAND_DISPLAY DISPLAY=:3 XAUTHORITY=...`）；Welcome→Continue 入世，再经 Esc 离世/重进。
- 场景：`/fill 5 100 -3 8 100 4 stone`、玩家 `(6.5,101,-1.5)`、箱子 `(6,102,0)`；state 会话 `88888888-9999-aaaa-bbbb-cccccccccccc`。

## 1. Stealer（PASS）
- **apple**：`/setblock 6 102 0 minecraft:chest`、`/item replace block 6 102 0 container.0 with minecraft:apple 1`、`/clear @s`、`stealer=true`，右键开箱：
  - `stealer menu open rows=3 title=Chest chestCount=1 invCount=0`
  - `stealer chest slot=0 item=apple count=1`
  - `stealer take slot=0 item=apple name=apple count=1 window=1`
  - `stealer close reason=no_eligible chestCount=0 invCount=1`
  - 截图 `01-stealer-before.png`（HUD 空）→ `02-stealer-apple.png`（HUD 出现 apple 槽位、快捷栏 apple、箱空关闭）。
- **diamond_sword**：`/item replace block 6 102 0 container.0 with minecraft:diamond_sword 1`、`/clear @s` 重开：
  - `stealer menu open rows=3 title=Chest chestCount=1 invCount=0`
  - `stealer chest slot=0 item=diamond_sword count=1`
  - `stealer take slot=0 item=diamond_sword name=diamond_sword count=1 window=2`
  - `stealer close reason=no_eligible chestCount=0 invCount=1`；截图 `03-stealer-sword.png`。

## 2. InvManager（PASS）
- `/clear @s`；`container.0 dirt 5`、`container.9 dirt 10`、`container.10 diamond 5`、`container.11 dirt 10`、`container.12 stone 3`；`invManagerDelay=50`、`invManager=true`；E 打开背包：
  - `invmanager menu open invCount=33`
  - `before slot=0 dirt:0 count=5 / slot=9 dirt:0 count=10 / slot=10 diamond:0 count=5 / slot=11 dirt:0 count=10 / slot=12 stone:0 count=3`
  - `plan moves=3 clicks=7 invCount=33`
  - `move index=1/3 clicks=2 slots=11,9`、`2/3 clicks=3 slots=12,10,12`、`3/3 clicks=2 slots=12,11`
  - `sorted moves=3 clicks=7 invCount=33`、`clean invCount=33`
  - `after slot=0 dirt:0 count=5`（热键栏不变）、`slot=9 dirt:0 count=20`、`slot=10 stone:0 count=3`、`slot=11 diamond:0 count=5`
  - 仅一次 plan/sorted/clean，无重复 move/跨窗写入。
- 截图 `04-inv-after.png`：背包界面排序 dirt20/stone3/diamond5、快捷栏 dirt5；HUD inventory 显示 `5 | 20 3 5`（精确期望最终状态确认）。
- 关闭：`invmanager stop reason=screen_closed moves=3`；`invManager=false` → `invmanager enabled=false`，无后续写入。

## 3. R1 NameTags 边缘（PASS）
- `/setblock 6 102 0 air`、`/summon minecraft:pig 6.5 101 2.5`、`/tp @s 6.5 101 -1.5 0 0`；`names=true`、`nameScale=100`：`05-names-100.png` 可见单个青色 `Entity` 标签。
- `nameScale=300`：日志 `[Nocturne settings/STDERR] IllegalArgumentException: nameScale out of range`，保持 100。
- Esc 暂停（`06-pause.png`）→ 点击 `Save and Quit to Title`（日志 `NocturneTest left the game` / `Stopping singleplayer server`）→ Singleplayer→Reference→Play Selected World → 入世日志 `logged in ... (6.5, 101.0, -1.5)`、`joined the game`。
- `09-reenter-names.png`：重进后 Pig 仅显示单个青色 `Entity` 标签（无旧标签残留/双画）；HUD inventory 仍为 `5 | 20 3 5`，快捷栏 dirt5；无旧物品/旧计划残留。

## 状态/清理
- `request`/`ack`/`runtime`/`latency.jsonl`/`hello`/`launch.log` 已保存；ack `names 8 true` + `active`，runtime 会话一致。
- `FATAL` 0、`world tick unavailable` 0、`world render unavailable` 0；Exception 19 为离线认证/publickeys 超时、缺失 assets、Narrator flite 与 1 次预期 `nameScale out of range`，无产品功能异常。
- 游戏已关闭、隔离桌面已停止（`state: stopped`），无残留进程。

## 未覆盖
- `nameScale` 其他缩放值（本轮仅 100 与 300 拒绝）；单 Pig 样本。
- 未在重进后再次测试 InvManager/Stealer（设置保留、无新窗口/无触箱，未观察到残留写入/旧计划；HUD 无旧物品残留）。

## 证据
`evidence/r2-inventory-final-2026-12-27/1211/`：
`summary.md`、`launch.log`、`01-stealer-before.png`、`02-stealer-apple.png`、`03-stealer-sword.png`、`04-inv-after.png`、`05-names-100.png`、`06-pause.png`、`09-reenter-names.png`、`request`、`ack`、`runtime`、`latency.jsonl`、`hello`。
