# Fabric 1.21.1 InvManager 真机验证（2026-12-26）

## 配置
- 新 `probe.jar` 12-26 18:54 构建（132797B，含 1.21.1 `InvManagerOverlay` 与共享 `nocturne.player.InvManager`）。
- 缓存 + `reference-1.21.1`（`allowCommands=1`）+ `PROBE_QUICKPLAY=1` + 临时 state `/tmp/p14-im1211/state`；写 `state/runtime` 为 request session UUID（`5645a01b-3e0b-4599-b3ab-f575cc0a7242`），再写请求关闭 HUD/names/worldEsp/worldTraj/worldOre/killAura/scaffold/stealer，置 `invManagerDelay=50`、`invManager=true`；初始 `ack` 第二行 `idle 53556041275121`。
- 进入世界后 `/gamemode survival @s`、`/clear @s`，用 `/item replace entity @s hotbar.0 with minecraft:dirt 5`（热键栏受保护样本），`inventory.0..3` 放入未合并主背包 `[dirt10, diamond5, dirt10, stone3]`。

## 结果（PASS）
- 按 E 打开生存背包后日志：
  - `invmanager menu open invCount=33`
  - `before`: slot0 `dirt:0 count=5`、slot9 `dirt:0 count=10`、slot10 `diamond:0 count=5`、slot11 `dirt:0 count=10`、slot12 `stone:0 count=3`
  - `invmanager plan moves=3 clicks=7 invCount=33`
  - `invmanager move index=1/3 clicks=2 slots=11,9`
  - `invmanager move index=2/3 clicks=3 slots=12,10,12`
  - `invmanager move index=3/3 clicks=2 slots=12,11`
  - `invmanager sorted moves=3 clicks=7 invCount=33`
  - `invmanager clean invCount=33`
  - `after`: slot0 `dirt:0 count=5`（热键栏不变）、slot9 `dirt:0 count=20`（两堆合并）、slot10 `stone:0 count=3`、slot11 `diamond:0 count=5`
- 截图 `01-inventory-sorted.png` / `01b-inventory-open.png` 显示整理后的主背包（dirt×20、stone×3、diamond×5）与未变的热键栏 dirt×5。
- `state/ack` 轮询记录 `idle → active`（`active 53556338452296`，`ack-tokens.txt`）。
- 关闭测试：背包打开时置 `invManager=false` → `invmanager enabled=false`、`invmanager stop reason=disabled`；`02-disabled-inventory-open.png` 显示界面保持打开、内容不变。
- FrameLog 7216 行正常；无 `world tick unavailable`/`world render unavailable`/崩溃/异常栈；13 条告警为可选资源与 Narrator `libflite` 缺失。

## 未覆盖
- 创造模式背包界面；护甲/武器/食物/药水分类排序；同类别不同物品排序细节；`invManagerDelay` 其他取值；界面打开期间手动拖拽/点击冲突；`screen_closed` 停止路径（在 1.21.11 已验证）。

## 证据
`evidence/fabric-invmanager-1.21.1-2026-12-26/`：`summary.md`、`01-inventory-sorted.png`、`01b-inventory-open.png`、`02-disabled-inventory-open.png`、`invmanager-log.txt`、`ack-tokens.txt`、`frames.jsonl`、`launch.log`。
