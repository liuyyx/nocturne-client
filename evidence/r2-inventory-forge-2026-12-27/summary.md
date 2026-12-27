# R2 共享物品栏运行时真机验证 — Forge 1.8.9（2026-12-27）

## 结论
- **A1 Stealer 产品流程：PASS**（apple）
- **A2 InvManager 产品流程：PASS**（plan moves=3 clicks=7，热键栏不变）
- **A3 窗口切换/手动变化：部分覆盖**（快速关闭未执行计划 + 禁用后无写入；A→B 双箱快速切换未构造）
- **A4 R1 NameTags 回归：PASS**（names 开关 / nameScale 50·100·150·200 / 300 拒绝 / 相机转向）

## 环境/命令
- 严格仅隔离桌面：`mcp-niri_cua_isolated launch` → `/tmp/niri-cua-ln7q1ag8`（DISPLAY=:3）；仅 `desk-input`/`xdotool`/`grim` 作用于隔离桌面；先 `desktop stop` 清理残留；未提交 git；未改源码。
- 临时 game `/tmp/r2-inv-forge/game`（复制 r1 Forge Reference 存档副本）；临时 state `/tmp/r2-inv-forge/state`；未设 `NOCTURNE_FRAMES`/`NOCTURNE_FIXTURE`。
- 启动：`NOCTURNE_STATE=/tmp/r2-inv-forge/state NOCTURNE_GAME_DIR=/tmp/r2-inv-forge/game NOCTURNE_SOFTWARE_GL=1 ./client.sh --overlay`（`forge-client.log`；`--product` 按当前源码构建 probe jar；`gui.log` 0 字节）。手动 Singleplayer → Reference → Play。
- 所有设置经 `state/request` 写入（`1 <session> <id> <rev> <val>`）；runtime 会话 `fa123be2-7739-e332-4d80-0c713fcee6c9`。

## A1 Stealer（PASS）
- 场景：玩家在 y=100 平台 `(-454.5,101,-1333.5)`，`/setblock -455 102 -1332 chest`、`/replaceitem block -455 102 -1332 slot.container.0 apple 1`、`/clear NocturneTest`、`/gamemode 0 NocturneTest`；`stealer=true`（ack `stealer 29 true`）。
- 打开箱子（右键，见说明）日志：
  - `stealer menu open rows=3 title=Chest key=container.chest chestCount=1 invCount=0`
  - `stealer chest slot=0 item=apple count=1`
  - `stealer take slot=0 item=apple count=1 window=1`
  - `stealer close reason=no_eligible chestCount=0 invCount=1`
- HUD inventory：`hud inventory occupied=0 total=0` → `occupied=1 total=1`；截图 `03-stealer-before.png`（空背包）→ `04-stealer-after.png`（HUD 显示 apple、快捷栏 apple、箱子为空且界面关闭）。
- ack/runtime：ack 第 2 行 `idle`、runtime 会话一致；无异常/FATAL。

## A2 InvManager（PASS）
- `/clear NocturneTest`；`/replaceitem entity NocturneTest slot.hotbar.0 dirt 5 0`、`slot.inventory.0 dirt 10 0`、`slot.inventory.1 diamond 5 0`、`slot.inventory.2 dirt 10 0`、`slot.inventory.3 stone 3 0`；`invManagerDelay=50`、`invManager=true`；按 E 打开生存背包。
- 日志：
  - `invmanager menu open invCount=33`
  - `before slot=0 dirt:0 count=5 / slot=9 dirt:0 count=10 / slot=10 diamond:0 count=5 / slot=11 dirt:0 count=10 / slot=12 stone:0 count=3`
  - `invmanager plan moves=3 clicks=7 invCount=33`
  - `move index=1/3 clicks=2 slots=11,9`、`move index=2/3 clicks=3 slots=12,10,12`、`move index=3/3 clicks=2 slots=12,11`
  - `invmanager sorted moves=3 clicks=7 invCount=33`、`invmanager clean invCount=33`
  - `after slot=0 dirt:0 count=5`（热键栏不变）、`slot=9 dirt:0 count=20`、`slot=10 stone:0 count=3`、`slot=11 diamond:0 count=5`
- HUD inventory：`occupied=5 total=33` → `occupied=4 total=33`；截图 `06-inv-before.png` → `07-inv-after.png`（HUD 槽位合并为 dirt20/stone3/diamond5，快捷栏 dirt5 不变；背包界面排序一致）。
- 关闭：`stop reason=screen_closed moves=3`；`invManager=false` → `enabled=false`；再次打开背包（`08-inv-disabled-open.png`）无新 plan/move/sorted 日志。

## A3 窗口切换/手动变化（部分）
- `invManagerDelay=300` 开启后打开背包并立即关闭（Esc/关闭），日志 `menu open` → `before` → `stop reason=screen_closed moves=0`，未执行任何 move（旧计划未写入）；随后 `enabled=false`，无后续写入。
- 未构造 A→B 双箱快速切换或计划执行中手动拖拽槽位（时间盒/场景限制）；该路径由 fake-host 单元测试 `InventoryRuntimeTest` 覆盖（本轮未重跑，见 `/tmp/nocturne-r2-inventory/InventoryRuntimeTest.log`）。
- 说明：首次 NameTags 测试误传送到平台外导致死亡/重生，该阶段截图已作废删除；重生后重新完成全部 NameTags 用例。

## A4 R1 NameTags 回归（PASS）
- 重生后 `/difficulty 0`、移除箱子、`/tp NocturneTest -454.5 101 -1333.5 0 0`（Pig 在前方）；`names=true`。
- `nameScale=150`（`09-names-150.png`）、`100`（`11-names-100.png`）、`200`（`12-names-200.png` 明显放大）、`50`（`13-names-50.png` 明显缩小）；`nameScale=300` 被拒（日志 `IllegalArgumentException: nameScale out of range`），保持前一有效值；恢复 `100` 成功。
- 相机转向 `/tp ... 25 0` 标签跟随（`14-names-camera-turn.png`）；`names=false` 日志 `world feature names=false`、标签消失（`15-names-off.png`）；`names=true` 恢复（`16-names-on.png`）。
- 最终 `ack`：`1 fa123be2-... names 59 true` + `active`；`runtime` 同会话；`request`/`ack`/`runtime`/`latency.jsonl`/`gui.log`/`overlay-key`/`forge-client.log`/`game.log` 已保存。
- 无 `frames.jsonl`；`FATAL` 0、`world tick unavailable` 0、`world render unavailable` 0；Exception 3 均为预期设置拒绝日志（2× `nameScale out of range` + 1× 首次 raw 请求格式测试 `Unsupported version or invalid setting`）；无其他产品异常。

## 未覆盖/偏差
- 未测 A→B 双箱快速切换与计划执行中手动改槽/关闭；仅验证快速关闭中止计划（moves=0）。
- 右键开箱需使用隔离桌面 `desk-input` 在当前指针处发送按钮事件（避免移动指针导致游戏视角旋转）；属测试工具限制。
- NameTags 仅 Pig 单个未命名实体样本；未测其他实体/命名实体/多实体。
- Forge `nameScale` 缩放只在截图目视确认；`nameScale=300` 拒绝仅日志确认，未逐项核对 ack 值。
- 未验证 InvManager 运行中 ack `active`/`idle` 逐项值（仅日志/sorted/HUD/ack false）。

## 证据
`evidence/r2-inventory-forge-2026-12-27/`：
`summary.md`、`forge-client.log`、`game.log`、`gui.log`、`03-stealer-before.png`、`04-stealer-after.png`、`06-inv-before.png`、`07-inv-after.png`、`08-inv-disabled-open.png`、`09-names-150.png`、`11-names-100.png`、`12-names-200.png`、`13-names-50.png`、`14-names-camera-turn.png`、`15-names-off.png`、`16-names-on.png`、`request`、`ack`、`runtime`、`latency.jsonl`、`overlay-key`。
