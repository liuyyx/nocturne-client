# R2 最终修复回归 — Fabric 1.21.1（2026-12-27）

## 结论
- **Stealer apple（pendingDelta 分包 WAIT）：PASS** — `take slot=0 name=apple`、`close no_eligible`，HUD 出现 apple 槽位；无 confirm-mismatch/timeout/fault 日志。
- **InvManager：PASS** — `plan moves=3 clicks=7`、move/sorted/after、HUD `5 | 20 3 5`、关闭 disabled；无 confirm-mismatch 误报。
- **START settings.apply（可选）：PASS** — 进入世界前预置 `stealer=true`，入世同秒日志 `stealer enabled=true`，无额外请求后正常取物。
- 无 `frames.jsonl`、`FATAL` 0、无产品异常。

## 环境/命令
- 严格仅隔离桌面 `mcp-niri_cua_isolated`（先 stop 清理残留）；未提交 git；未改源码；无 GUI overlay。
- 当前最新构建缓存 jar：`~/.cache/nocturne-fabric-p00/1.21.1/probe.jar`，**256736 B**，2026-12-27 21:33，sha256 `b4e2a2a758f9148628f19b06706109439b553e3aba6abc34e60b9c448081e838`；`unzip -l` 含 `nocturne/InventoryRuntime.class`、`InventoryTickRunner.class`。
- 启动：`NOCTURNE_STATE=/tmp/r2-f2-1211/state TEST_SAVE=/tmp/r2-f2-1211/save PROBE_JAR=<cache>/probe.jar PROBE_QUICKPLAY=1 bash probe/fabric/run.sh <cache>/1.21.1`（`env -u WAYLAND_DISPLAY DISPLAY=:3 XAUTHORITY=...`）。
- 进世界前写入 `state/request`：`1 88888888-9999-aaaa-bbbb-cccccccccccc stealer 1 true`，再点 Continue 入世；场景 `/fill 5 100 -3 8 100 4 stone`、`/tp @s 6.5 101 -1.5 0 10`，箱子 `(6,102,0)`。

## 1. START apply + Stealer apple（PASS）
- 入世日志（21:35:27，与 `joined the game` 同秒，无进入后再发 stealer 请求）：`[Nocturne] stealer enabled=true`。
- `/setblock 6 102 0 minecraft:chest`、`/item replace block 6 102 0 container.0 with minecraft:apple 1`、`/clear @s`，右键开箱：
  - `stealer menu open rows=3 title=Chest chestCount=1 invCount=0`
  - `stealer chest slot=0 item=apple count=1`
  - `stealer take slot=0 item=apple name=apple count=1 window=1`
  - `stealer close reason=no_eligible chestCount=0 invCount=1`
- 截图 `01-stealer-before.png`（HUD inventory 空）→ `02-stealer-apple.png`（HUD inventory 1 个 apple 槽位、快捷栏 apple、箱空关闭、toast `Chest Stealer enabled`）。
- 日志无 confirm/mismatch/timeout/fault 产品行（仅 JSON 启动栈含 `glfwWaitEventsTimeout` 方法名）。

## 2. InvManager（PASS）
- `/clear @s`；`container.0 dirt 5`、`container.9 dirt 10`、`container.10 diamond 5`、`container.11 dirt 10`、`container.12 stone 3`；`invManagerDelay=50`、`invManager=true`；E 打开背包：
  - `invmanager menu open invCount=33`
  - `before slot=0 dirt:0 count=5 / slot=9 dirt:0 count=10 / slot=10 diamond:0 count=5 / slot=11 dirt:0 count=10 / slot=12 stone:0 count=3`
  - `plan moves=3 clicks=7 invCount=33`
  - `move index=1/3 clicks=2 slots=11,9`、`2/3 clicks=3 slots=12,10,12`、`3/3 clicks=2 slots=12,11`
  - `sorted moves=3 clicks=7 invCount=33`、`clean invCount=33`
  - `after slot=0 dirt:0 count=5`（热键栏不变）、`slot=9 dirt:0 count=20`、`slot=10 stone:0 count=3`、`slot=11 diamond:0 count=5`
- 截图 `03-inv-after.png`：背包排序 dirt20/stone3/diamond5、快捷栏 dirt5；HUD inventory `5 | 20 3 5`。
- 关闭：`invmanager stop reason=screen_closed moves=3`；`invManager=false` → `invmanager enabled=false`；无重复/跨窗写入、无 confirm-mismatch 误报。

## 状态/清理
- `request`/`ack`/`runtime`/`latency.jsonl`/`hello`/`launch.log` 已保存；写 runtime marker 后 ack `names 5 true` + `active`，runtime 同会话。
- `FATAL` 0、`world tick unavailable` 0、`world render unavailable` 0；Exception 18 为离线认证/publickeys 超时、缺失 assets、Narrator flite 既有启动告警。
- 游戏已关闭、隔离桌面已停止（`state: stopped`），无残留进程。

## 未覆盖
- 未测 nameScale/NameTags 与 Esc 离世重进（本轮范围仅物品栏回归；上一轮已覆盖）。
- 未做 A→B 双窗切换/手动改槽；未测人为触发 FAULT 的 UI 路径（仅确认无 confirm-mismatch/timeout 业务行）。

## 证据
`evidence/r2-inventory-final2-2026-12-27/1211/`：
`summary.md`、`launch.log`、`01-stealer-before.png`、`02-stealer-apple.png`、`03-inv-after.png`、`request`、`ack`、`runtime`、`latency.jsonl`、`hello`。
