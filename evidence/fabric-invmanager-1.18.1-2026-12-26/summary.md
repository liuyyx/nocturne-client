# Fabric 1.18.1 InvManager 真机验证（2026-12-26）

## 配置
- 当前 `probe.jar`（132758B，含 1.18.1 `InvManagerOverlay` 与共享 `nocturne.player.InvManager`）。
- 1.18.1 缓存 + `/tmp/nocturne-1181-mapped` + `reference-1.21.1`（`allowCommands=1`，临时副本降级加载；手动 Singleplayer→Reference→Play，通过旧版本 + Experimental Settings 双确认，后者按钮 y≈0.567）+ 临时 state `/tmp/p14-im1181/state`；写 `state/runtime` 为 request session UUID（`5dc332a3-5534-44e8-94dc-f01fab4fb187`），再写请求关闭 HUD/names/worldEsp/worldTraj/worldOre/killAura/scaffold/stealer，置 `invManagerDelay=50`、`invManager=true`；初始 `ack` 第二行 `idle 70617117496915`。
- `/gamemode survival @s`、`/clear @s`；用 `/item replace entity` 放热键栏 `hotbar.0 dirt×5`（受保护样本）与主背包 `inventory.0..3 = [dirt10, diamond5, dirt10, stone3]`。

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
- `state/ack` 轮询记录 `idle → active`（`active 70617575695240`，`ack-tokens.txt`）。
- 关闭测试：背包打开时置 `invManager=false` → `invmanager enabled=false`、`invmanager stop reason=disabled`；`02-disabled-inventory-open.png` 显示界面保持打开、内容不变。
- FrameLog 3769 条正常；日志 5261 行；无 `world tick unavailable`/`world render unavailable`/产品异常栈；告警为离线认证/Realms/OpenAL/缺失声音与降级数据包告警。

## 未覆盖
- 创造模式背包界面；护甲/武器/食物/药水分类排序；同类别不同物品排序细节；`invManagerDelay` 其他取值；界面打开期间手动拖拽/点击冲突；`screen_closed` 停止路径；1.18.1 原生存档新建。

## 证据
`evidence/fabric-invmanager-1.18.1-2026-12-26/`：`summary.md`、`01-inventory-sorted.png`、`01b-inventory-open.png`、`02-disabled-inventory-open.png`、`invmanager-log.txt`、`ack-tokens.txt`、`frames.jsonl`、`launch.log`。
