# 1.21.11 共享 InvManagerPresenter parity（2026-12-27）

- 当前 `1.21.11/probe.jar`（193193B，含 `InvManagerPresenter`/`InvManagerBindings`，旧 `InvManagerOverlay` 仍编译未实例化）；1.21.11 缓存（Java 21、assets 29）+ `reference-1.21.1` 降级副本 + `PROBE_QUICKPLAY=1` + 临时 state `/tmp/p14-imp12111/state`（session `099f7dbd-7696-479e-9bbe-058a4c9a3f3a`）；**未设 `NOCTURNE_FRAMES`**；Welcome→Continue 入世 `(-5.5,75,7.5)`。
- 写 `state/runtime`（同 session UUID），request 关闭 HUD/names/worldEsp/worldTraj/worldOre/killAura/scaffold/stealer，置 `invManagerDelay=50`、`invManager=true`；`/gamemode survival @s`、`/clear @s`；`/item replace entity @s` 放热键栏 `hotbar.0 dirt×5`（受保护）与主背包 `inventory.0..3 = [dirt10, diamond5, dirt10, stone3]`；按 E 打开生存背包。
- **结果：PASS**
  - 日志：`invmanager menu open invCount=33`；`before` slot0 dirt×5、slot9 dirt×10、slot10 diamond×5、slot11 dirt×10、slot12 stone×3；`plan moves=3 clicks=7 invCount=33`；`move index=1/3 clicks=2 slots=11,9`；`2/3 clicks=3 slots=12,10,12`；`3/3 clicks=2 slots=12,11`；`sorted moves=3 clicks=7 invCount=33`；`clean invCount=33`；`after` slot0 dirt×5（热键栏不变）、slot9 dirt×20、slot10 stone×3、slot11 diamond×5。
  - 截图 `12111-inventory-sorted.png` / `12111-inventory-open.png` 显示整理后的主背包 dirt×20、stone×3、diamond×5 与未变的热键栏 dirt×5。
  - `state/ack` 轮询记录 `idle → active`（最终禁用 ack `83722078942922`）。
  - 背包打开时置 `invManager=false` → `invmanager enabled=false`、`invmanager stop reason=disabled`；`12111-disabled-inventory-open.png` 显示界面保持打开、内容不变。
  - 工作目录 `/tmp/tmp.ZO0qNq5ewm` 无 `frames.jsonl`；日志 315 行；无 `world tick unavailable`/`world render unavailable`/产品异常栈。

## 未覆盖
- 创造模式背包界面；护甲/武器/食物/药水分类排序；同类别不同物品排序细节；`invManagerDelay` 其他取值；界面打开期间手动拖拽/点击冲突；`screen_closed` 停止路径；1.21.11 原生新建世界。

## 证据
`evidence/phase1-invmanager-parity-2026-12-27/`：`12111-parity.md`、`12111-inventory-sorted.png`、`12111-inventory-open.png`、`12111-disabled-inventory-open.png`、`12111-launch.log`、`12111-state-info.txt`。
