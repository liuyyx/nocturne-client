# R2 审查修复复测 — Forge 1.8.9（2026-12-27）

## 结论
- **Stealer apple：PASS** — take/close 正常，HUD inventory 0→1，ack idle。
- **InvManager：PASS** — `plan moves=3 clicks=7`、sorted/after、HUD 快照、关闭 disabled。
- **快速关闭中止 plan：PASS** — `stop reason=screen_closed moves=0`，无计划写入。
- **NameTags 开关：PASS** — `names=false/true` 与 `nameScale=150` 正常。
- 无 `frames.jsonl`、`FATAL` 0、无产品异常。

## 环境/命令
- 严格仅隔离桌面 `mcp-niri_cua_isolated`（先 stop 清理残留）；未提交 git；未改源码。
- 临时 game `/tmp/r2-fix-forge/game`（r1 Forge Reference 存档副本）；临时 state `/tmp/r2-fix-forge/state`；未设 `NOCTURNE_FRAMES`/`NOCTURNE_FIXTURE`。
- 启动：`NOCTURNE_STATE=/tmp/r2-fix-forge/state NOCTURNE_GAME_DIR=/tmp/r2-fix-forge/game NOCTURNE_SOFTWARE_GL=1 ./client.sh --overlay`（当前源码按需构建 probe jar；`gui.log` 0 字节）；Singleplayer→Reference→Play。
- state 会话 `54e315e9-5592-ff30-04aa-589619b4a2a1`（GUI bridge 已生成 ack/runtime）。

## 1. Stealer apple（PASS）
- `/gamemode 0 NocturneTest`、`/clear NocturneTest`、`/setblock -455 102 -1332 chest`、`/replaceitem block -455 102 -1332 slot.container.0 apple 1`、`/tp NocturneTest -454.5 101 -1333.5 0 20`；`stealer=true`（ack `stealer 29 true`）；右键开箱：
  - `stealer menu open rows=3 title=Chest key=container.chest chestCount=1 invCount=0`
  - `stealer chest slot=0 item=apple count=1`
  - `stealer take slot=0 item=apple count=1 window=1`
  - `hud inventory occupied=0 total=0` → `occupied=1 total=1`
  - `stealer close reason=no_eligible chestCount=0 invCount=1`
- 截图 `01-stealer-before.png` → `02-stealer-apple.png`（HUD inventory 出现 apple 槽位、快捷栏 apple、箱子空、界面关闭）；ack 第 2 行 `idle`、runtime 会话一致。

## 2. InvManager（PASS）
- `/clear NocturneTest`；`slot.hotbar.0 dirt 5 0`、`slot.inventory.0 dirt 10 0`、`slot.inventory.1 diamond 5 0`、`slot.inventory.2 dirt 10 0`、`slot.inventory.3 stone 3 0`；`invManagerDelay=50`、`invManager=true`；E 打开生存背包：
  - `invmanager menu open invCount=33`
  - `before slot=0 dirt:0 count=5 / slot=9 dirt:0 count=10 / slot=10 diamond:0 count=5 / slot=11 dirt:0 count=10 / slot=12 stone:0 count=3`
  - `plan moves=3 clicks=7 invCount=33`
  - `move index=1/3 clicks=2 slots=11,9`、`2/3 clicks=3 slots=12,10,12`、`3/3 clicks=2 slots=12,11`
  - `sorted moves=3 clicks=7 invCount=33`、`clean invCount=33`
  - `after slot=0 dirt:0 count=5`（热键栏不变）、`slot=9 dirt:0 count=20`、`slot=10 stone:0 count=3`、`slot=11 diamond:0 count=5`
- 截图 `03-inv-after.png`：背包排序 dirt20/stone3/diamond5、快捷栏 dirt5；HUD inventory 显示 `5 | 20 3 5`；日志 HUD 最终 `occupied=4 total=33`。
- 关闭：`invmanager stop reason=screen_closed moves=3`；`invManager=false` → `enabled=false`。

## 3. 快速关闭中止 plan（PASS）
- `invManagerDelay=300`、`invManager=true`，打开背包后立即关闭：日志 `menu open` → `before` → `invmanager stop reason=screen_closed moves=0`，无 move/sorted 写入；随后 `invManager=false` → `enabled=false`，无后续写入。

## 4. NameTags（PASS）
- `/setblock -455 102 -1332 air`、`/tp NocturneTest -454.5 101 -1333.5 0 0`；
- `names=false` → 日志 `world feature names=false`，截图 `04-names-off.png` 无标签；
- `names=true`、`nameScale=150` → 日志 `world feature names=true`，截图 `05-names-150.png` Pig 标签显示（放大）；恢复 `nameScale=100`；最终 ack `nameScale 39 100`。

## 状态/日志/清理
- `request`/`ack`/`runtime`/`latency.jsonl`/`gui.log`/`overlay-key`/`forge-client.log`/`game.log` 已保存；无 `frames.jsonl`。
- `FATAL` 0、`world tick unavailable` 0、`world render unavailable` 0；Exception 1 为测试脚本连发 `request` 时 revision 竞争导致的 `Unsupported version or invalid setting`（测试工具竞态，非产品模块异常；后续所有 req 均被正常 ack）。
- 游戏/GUI 已关闭、隔离桌面已停止（`state: stopped`），无残留进程。

## 未覆盖
- 未做 A→B 双箱快速切换（仅验证快速关闭中止 plan 无写入）。
- NameTags 仅 `names` 开关与 `nameScale=150/100`，未重复覆盖 50/200/300 拒绝（上轮已覆盖）。
- InvManager 运行中 ack `active` token 未单独采样（由日志/HUD/ack false 确认）。

## 证据
`evidence/r2-inventory-fix-2026-12-27/forge/`：
`summary.md`、`forge-client.log`、`game.log`、`gui.log`、`01-stealer-before.png`、`02-stealer-apple.png`、`03-inv-after.png`、`04-names-off.png`、`05-names-150.png`、`request`、`ack`、`runtime`、`latency.jsonl`、`overlay-key`。
