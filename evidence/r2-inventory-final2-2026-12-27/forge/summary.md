# R2 最终修复回归 — Forge 1.8.9（2026-12-27）

## 结论
- **InvManager：PASS** — `plan moves=3 clicks=7`、move/sorted/after、HUD `5 | 20 3 5`、关闭 disabled；无 confirm-mismatch/异常。
- **Stealer apple：PASS** — `take slot=0 item=apple window=1`、`close no_eligible chestCount=0`，HUD `occupied 4→5 total 33→34`（取物前 InvManager 物品仍在背包，非空包场景）。
- 无 `frames.jsonl`、`FATAL` 0、`Exception` 0、无 confirm-mismatch/fault。

## 环境/命令
- 严格仅隔离桌面 `mcp-niri_cua_isolated`（先 stop 清理残留）；未提交 git；未改源码。
- 临时 game `/tmp/r2-f2-forge/game`（Reference 副本）；临时 state `/tmp/r2-f2-forge/state`；未设 `NOCTURNE_FRAMES`/`NOCTURNE_FIXTURE`。
- 启动：`NOCTURNE_STATE=/tmp/r2-f2-forge/state NOCTURNE_GAME_DIR=/tmp/r2-f2-forge/game NOCTURNE_SOFTWARE_GL=1 ./client.sh --overlay`（当前源码按需构建 probe jar；`gui.log` 0 字节）；Singleplayer→Reference→Play。
- 会话 `2909fd22-5c0e-5de6-319d-0f6330032c22`。

## 1. Stealer apple（PASS）
- `/gamemode 0 NocturneTest`、`/clear NocturneTest`、`/setblock -455 102 -1332 chest`、`/replaceitem block -455 102 -1332 slot.container.0 apple 1`；`stealer=true`（ack `stealer 29 true`）。
- 说明：首次开箱尝试因隔离桌面指针/暂停菜单状态未触发右键（非产品问题；`Escape` 误开暂停后已关闭恢复）；重新 `/tp NocturneTest -454.5 101 -1333.5 0 20` 后右键开箱成功：
  - `stealer menu open rows=3 title=Chest key=container.chest chestCount=1 invCount=33`
  - `stealer chest slot=0 item=apple count=1`
  - `stealer take slot=0 item=apple count=1 window=1`
  - `hud inventory occupied=4 total=33` → `occupied=5 total=34`
  - `stealer close reason=no_eligible chestCount=0 invCount=34`
- 截图 `01-stealer-apple.png`：HUD inventory 增加 apple 槽位（此时背包仍有 InvManager 整理的 dirt20/stone3/diamond5 + 热键栏 dirt5），箱子空、界面关闭。

## 2. InvManager（PASS）
- `/clear NocturneTest`；`slot.hotbar.0 dirt 5 0`、`slot.inventory.0 dirt 10 0`、`slot.inventory.1 diamond 5 0`、`slot.inventory.2 dirt 10 0`、`slot.inventory.3 stone 3 0`；`invManagerDelay=50`、`invManager=true`；E 打开生存背包：
  - `invmanager menu open invCount=33`
  - `before slot=0 dirt:0 count=5 / slot=9 dirt:0 count=10 / slot=10 diamond:0 count=5 / slot=11 dirt:0 count=10 / slot=12 stone:0 count=3`
  - `plan moves=3 clicks=7 invCount=33`
  - `move index=1/3 clicks=2 slots=11,9`、`2/3 clicks=3 slots=12,10,12`、`3/3 clicks=2 slots=12,11`
  - `sorted moves=3 clicks=7 invCount=33`、`clean invCount=33`
  - `after slot=0 dirt:0 count=5`（热键栏不变）、`slot=9 dirt:0 count=20`、`slot=10 stone:0 count=3`、`slot=11 diamond:0 count=5`
- 截图 `02-inv-after.png`：背包排序 dirt20/stone3/diamond5、快捷栏 dirt5；HUD inventory 显示 `5 | 20 3 5`（关闭背包后暂停画面同样显示该快照，无回退）。
- 关闭：`invmanager stop reason=screen_closed moves=3`；`invManager=false` → `invmanager enabled=false`。
- 日志无 confirm/mismatch/timeout/fault 业务行（仅 ResourceManager/HUD 默认布局等正常日志含相关子串）。

## 状态/清理
- `request`/`ack`/`runtime`/`latency.jsonl`/`gui.log`/`overlay-key`/`forge-client.log`/`game.log` 已保存；最终 ack `invManager 32 false`，runtime 同会话。
- 无 `frames.jsonl`；`FATAL` 0、`Exception` 0、`world tick unavailable` 0、`world render unavailable` 0。
- 游戏/GUI 已关闭、隔离桌面已停止（`state: stopped`），无残留进程。

## 未覆盖
- 未做快速关闭中止 `screen_closed moves=0`（可选；上一轮已覆盖）。
- Stealer 取物时背包非空（InvManager 物品保留，HUD 4→5 / 33→34），未重复空包 0→1 场景（上一轮已覆盖）。
- 未测 NameTags/离世重进（本轮范围外）。

## 证据
`evidence/r2-inventory-final2-2026-12-27/forge/`：
`summary.md`、`forge-client.log`、`game.log`、`gui.log`、`01-stealer-apple.png`、`02-inv-after.png`、`request`、`ack`、`runtime`、`latency.jsonl`、`overlay-key`。
