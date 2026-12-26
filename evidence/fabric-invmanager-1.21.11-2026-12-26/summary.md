# Fabric 1.21.11 InvManager 真机验证（2026-12-26）

## 配置
- 新 `probe.jar` 12-26 17:40 构建（132067B，含 `InvManagerOverlay` 与共享 `nocturne.player.InvManager`）。
- 缓存 + reference 存档 + `PROBE_QUICKPLAY=1` + 临时 state `/tmp/p14-im12111/state`；写 `state/runtime` 为 request session UUID（`4c2952d2-7c6e-4f42-864b-de25bc63016b`），再写请求关闭 HUD/names/worldEsp/worldTraj/worldOre/killAura/scaffold/stealer，置 `invManagerDelay=50`、`invManager=true`；`ack` 第二行 `idle 49045283661493`。
- reference 存档为创造模式，按 E 打开 `CreativeInventoryScreen` 不被处理（仅生存 `InventoryScreen`）；执行 `/gamemode survival @s` 后按 E 正常打开生存背包。
- 物品：先执行 `/give @s minecraft:dirt 10`、`diamond 5`、`dirt 10`、`stone 3`，再用 `/item replace entity @s hotbar.0..3` 强制未合并布局 `[dirt10, diamond5, dirt10, stone3]`；第二轮用 `/item replace entity @s inventory.0..3` 放入主背包同布局。

## 结果（PASS）
- 第一轮（仅快捷栏物品）：`invmanager menu open invCount=28`、`before slot=0..3`、`invmanager clean invCount=28`、`after` 与 before 相同（模型保护热键栏 0..8，不整理）；关闭界面后 `invmanager stop reason=screen_closed moves=0`。
- 第二轮（热键栏 + 主背包各一份）：`menu open invCount=56`、before 列出 slot 0..3 与 9..12；日志：
  - `invmanager plan moves=3 clicks=7 invCount=56`
  - `invmanager move index=1/3 clicks=2 slots=11,9`
  - `invmanager move index=2/3 clicks=3 slots=12,10,12`
  - `invmanager move index=3/3 clicks=2 slots=12,11`
  - `invmanager sorted moves=3 clicks=7 invCount=56`
  - `invmanager clean invCount=56`
  - `after`: slot9 `minecraft.dirt:0 count=20`（两堆 10 合并）、slot10 `stone:0 count=3`、slot11 `diamond:0 count=5`；热键栏 slot0..3 保持原样。
- 截图 `01-inventory-sorted.webp` 显示主背包整理结果（dirt×20、stone×3、diamond×5）且热键栏受保护。
- `state/ack` 轮询记录 `idle → active`（`active 49152650424792`，`ack-tokens.txt`）。
- 关闭测试：背包打开时置 `invManager=false` → `invmanager enabled=false`、`invmanager stop reason=disabled`，无异常。
- FrameLog 12674 行正常；无崩溃/异常栈，仅离线缺失可选资源 `NoSuchFileException` 告警（18 行）。

## 未覆盖
- 创造模式背包界面（`CreativeInventoryScreen`）不处理（观察到的行为）；护甲/武器/食物/药水分类排序；同类别不同物品的排序细节；`invManagerDelay` 其他取值；界面打开期间拖拽/手动操作冲突。

## 证据
`evidence/fabric-invmanager-1.21.11-2026-12-26/`：`summary.md`、`01-inventory-sorted.webp`、`invmanager-log.txt`、`log-tail-disabled.txt`、`ack-tokens.txt`、`frames.jsonl`、`launch.log`。
