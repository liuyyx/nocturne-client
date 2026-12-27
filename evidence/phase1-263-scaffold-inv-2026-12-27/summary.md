# P12.3 Scaffold / InvManager 子场景补充（Fabric 26.3，2026-12-27）

## 结论
- **Scaffold 四象限/槽位：部分 PASS（3/4 精确坐标 + 方向逻辑正确）** — yaw90/180/270 精确落在 `(-1,99,0)`、`(0,99,-1)`、`(1,99,0)`；yaw0 方向为 +z 但落点为 `(-1,99,1)`（见偏差）。槽位自动选石料 slot=0，关闭后恢复原选中槽 2。
- **Scaffold 延迟：PASS（仅日志秒级记录）** — `scaffoldDelay=6`，两次 place 日志 `14:04:59` / `14:05:01`（间隔约 2s，受聊天清目标耗时影响；仅能确认不早于 6 tick=300ms 下限，无法精确测 ms）。
- **Scaffold 黑名单：PASS（跳过黑名单槽）** — 默认黑名单含 `glass_pane`/`diamond_ore`/`chest` 等（固定于 `Scaffold.Config`，无产品设置入口；obsidian/bedrock 不在默认黑名单）；hotbar slot0=glass_pane、slot1=stone 时日志 `place ... slot=1`，跳过 slot0。
- **InvManager 创造模式：PASS（按预期不处理）** — creative 打开背包无 `invmanager menu open`/plan/move 日志，无异常。
- **InvManager 盔甲/药水/热键栏：PASS** — 热键栏 dirt×5 保持不变；主背包盔甲/药水按类别排序（chestplate, helmet, potion, splash_potion），plan moves=4/clicks=8 一次完成并 clean，无死循环/崩溃；未自动穿甲（盔甲栏仍空，符合 P11.5 仅整理主背包规格）。
- **状态/日志/清理：PASS**。

## 环境
- 严格仅隔离桌面 `mcp-niri_cua_isolated`；先停止残留桌面/进程；不提交 git。
- 26.3 `probe.jar`（198553B，sha256 `2d807e30ceb4dea9…`）；缓存 + `/tmp/phase1-263-trajfix/save`（1.21.11 reference 副本）复制到 `/tmp/phase1-263-scaffold-inv/save`，26.3 升级加载；临时 state `/tmp/phase1-263-scaffold-inv/state`；未设 `NOCTURNE_FRAMES`。
- 本次 GUI `--overlay` 启动 MCP 子进程退出 143 未起（无 GUI 进程），改用游戏 + state/request 直写验证（runtime 会话 `11111111-2222-3333-4444-555555555555`）；`ack`/`runtime` 正常。

## 1. Scaffold
### 四象限与槽位
- 平台：`/setblock 0 99 0 minecraft:stone`；`/tp @s 0.5 100 0.5 <yaw> 0`；`/item replace entity @s hotbar.0 minecraft:stone 64`、hotbar.2=stick；初始选中 slot 2。
- 日志（scaffoldDelay=1，scaffold=true）：
  - yaw 0：`place x=-1 y=99 z=1 slot=0 before=64 after=64 ok=true placed=1`（**偏差**：期望 x=0；玩家 `/tp` 后 `/data get entity @s Pos` 读回 `[-0.4144, 100.0, 0.0800]`，floor(px)=-1；方向仍为 +z；另因站立位置/加载瞬间曾出现一次 `standing on air - force-sending blocks below`）。
  - yaw 90：`place x=-1 y=99 z=0 ... placed=1`（另同秒出现 `x=-2 y=99 z=0` 偏移重复）。
  - yaw 180：`place x=0 y=99 z=-1 ... placed=3`（另 `x=-1 y=99 z=-1` 偏移重复）。
  - yaw 270：`place x=1 y=99 z=0 ... placed=5`（精确）。
  - 关闭：`scaffold enabled=false`、`state=disabled`；`/data get entity @s SelectedItemSlot` -> `2`，快捷栏高亮恢复 slot 2；截图 `01-scaffold-yaw0.png`–`05-scaffold-disabled-slot-restored.png`。
- 首轮曾因聊天命令丢失未放入石料，出现 `state=no_material`，补发后正常；无异常栈。

### 延迟
- `scaffoldDelay=6`；清空 `(-1,99,1)` 后日志 `place x=-1 y=99 z=1 slot=1 ... placed=1`（14:04:59），再次清空后 `place ... placed=2`（14:05:01）。日志时间仅秒级且清目标靠聊天命令，间隔 2s 仅说明满足 >=300ms 限制，无法精确验证 6 tick；截图 `07-scaffold-delay6-a.png` / `-b.png`。

### 黑名单
- `Scaffold.Config.blacklist` 固定包含 `glass_pane`、`diamond_ore`、`chest`、`scaffolding` 等；无产品设置 ID 可配置；obsidian/bedrock 未列入默认黑名单。
- hotbar slot0=glass_pane、slot1=stone、slot2=stick，启用后日志 `place x=-1 y=99 z=1 slot=1 before=64 after=64 ok=true placed=1`，证明跳过 slot0 黑名单方块并选 slot1 石料；截图 `06-scaffold-blacklist-skip.png`。

## 2. InvManager
### 创造模式
- `/gamemode creative @s` 后按 E 打开创造背包；期间无 `invmanager menu open`/`plan`/`move` 日志（`InvManagerBindings.inventoryScreen()` 仅识别 `InventoryScreen`，不处理 `CreativeModeInventoryScreen`）；无异常；截图 `08-inv-creative.png`。随后 `/gamemode survival @s`。

### 盔甲/药水/热键栏
- 清背包后设置 hotbar.0=dirt×5；`inventory.9..12` 放入 potion、diamond_helmet、splash_potion、diamond_chestplate（实际菜单槽 18..21）；打开生存背包（invManagerDelay=50、invManager=true）：
  - `invmanager menu open invCount=9`
  - `before`: slot0 dirt:0 count=5；slot18 potion、slot19 diamond_helmet、slot20 splash_potion、slot21 diamond_chestplate
  - `plan moves=4 clicks=8 invCount=9`
  - moves: `slots=21,9`、`19,10`、`18,11`、`20,12`（均为主背包 9..21，无 0..8 热键栏）
  - `sorted moves=4 clicks=8`、`clean invCount=9`
  - `after`: slot0 dirt:0 count=5（不变）；slot9 diamond_chestplate、slot10 diamond_helmet、slot11 potion、slot12 splash_potion
  - 仅一次 plan/sorted/clean，无重复移动/死循环/崩溃；截图 `09-inv-armor-potion.png` 显示热键栏 dirt×5 保持、主背包按类排序、盔甲栏仍空（未自动穿甲）。
- 关闭 `invManager=false` -> `invmanager enabled=false`、`stop reason=disabled`。

## 状态/日志/清理
- 最终 `ack`：`1 11111111-2222-3333-4444-555555555555 invManager 17 false`；`runtime` 同会话；`request`/`ack`/`runtime`/`latency.jsonl` 已保存。
- 未设 `NOCTURNE_FRAMES`，无 `frames.jsonl`。
- 无 `world tick unavailable`/`world render unavailable`/`product trajectory read failed`/FATAL；Exception 33/ERROR 9 为旧 reference 存档升级序列化、离线资源/OpenAL 等既有告警；无产品功能异常。
- 游戏已关闭、隔离桌面已停止；无 GUI 进程残留。

## 未覆盖/偏差
- Scaffold yaw0 精确落点 `(0,99,1)` 未达（玩家 Pos 偏移导致 `(-1,99,1)`，并出现偏移重复落点 `(-2,99,0)`、`(-1,99,-1)`）；未定位 Pos 偏移根因。
- `scaffoldDelay` 无法精确到 ms（日志秒级 + 聊天清目标耗时）；未测随机延迟 `placeDelayRandom`。
- 黑名单仅验证 glass_pane 槽跳过；未验证仅黑名单槽时 no_material；无产品配置入口构造黑名单；obsidian/bedrock 不在默认黑名单。
- InvManager 创造模式仅验证不处理；未测 creative 物品栏排序（预期不处理）；自动穿甲未移植（未处理）；未测其他延迟/手动拖拽冲突。

## 证据
`evidence/phase1-263-scaffold-inv-2026-12-27/`：
`summary.md`、`launch.log`、`01-scaffold-yaw0.png`、`02-scaffold-yaw90.png`、`03-scaffold-yaw180.png`、`04-scaffold-yaw270.png`、`05-scaffold-disabled-slot-restored.png`、`06-scaffold-blacklist-skip.png`、`07-scaffold-delay6-a.png`、`07-scaffold-delay6-b.png`、`08-inv-creative.png`、`09-inv-armor-potion.png`、`request`、`ack`、`runtime`、`latency.jsonl`。
