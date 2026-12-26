# Phase 1 共享 InvManagerPresenter parity（1.21.1 / 1.21.2，2026-12-27）

## 配置
- 1.21.1：`probe.jar` 193550B（含 `InvManagerPresenter`/`InvManagerBindings`，旧 `InvManagerOverlay` 仍编译未实例化）+ 1.21.1 缓存 + `reference-1.21.1` + `PROBE_QUICKPLAY=1` + 临时 state `/tmp/p14-imp1211/state`（session `692e758f-4e73-4974-8a98-a87fe83397ab`）；未设 `NOCTURNE_FRAMES`。
- 1.21.2：`probe.jar` 193547B（同结构）+ 1.21.2 缓存 + `/tmp/nocturne-1212-mapped` + 同存档 + quickplay + 临时 state `/tmp/p14-imp1212/state`（session `5d21c3a4-4f89-4471-9e24-89e338302709`）；未设 `NOCTURNE_FRAMES`。
- 两版本写 `state/runtime`（同 session UUID），request 关闭 HUD/names/worldEsp/worldTraj/worldOre/killAura/scaffold/stealer，置 `invManagerDelay=50`、`invManager=true`；`/gamemode survival @s`、`/clear @s`；`/item replace entity @s` 放热键栏 `hotbar.0 dirt×5`（受保护）与主背包 `inventory.0..3 = [dirt10, diamond5, dirt10, stone3]`；按 E 打开生存背包。

## 结果：两版本均 PASS（parity 一致）
- **日志（两版本逐行一致）**：
  - `invmanager menu open invCount=33`
  - `before`: slot0 dirt×5、slot9 dirt×10、slot10 diamond×5、slot11 dirt×10、slot12 stone×3
  - `invmanager plan moves=3 clicks=7 invCount=33`
  - `move index=1/3 clicks=2 slots=11,9`
  - `move index=2/3 clicks=3 slots=12,10,12`
  - `move index=3/3 clicks=2 slots=12,11`
  - `invmanager sorted moves=3 clicks=7 invCount=33`
  - `invmanager clean invCount=33`
  - `after`: slot0 dirt×5（热键栏不变）、slot9 dirt×20、slot10 stone×3、slot11 diamond×5
- **截图**：`1211-inventory-sorted.png` / `1212-inventory-sorted.png` 均显示主背包 dirt×20、stone×3、diamond×5 与未变的热键栏 dirt×5；`*-inventory-open.png` 为整理前/过程中画面。
- **ack**：两版本轮询均 `idle → active`（1.21.1 active `83280540702845`；1.21.2 最终 ack `83436191028446`）。
- **关闭**：背包打开时置 `invManager=false` → 两版本日志 `invmanager enabled=false`、`invmanager stop reason=disabled`；`1211-disabled-inventory-open.png` / `1212-disabled-inventory-open.png` 显示界面保持打开、内容不变。
- **无 frames.jsonl**：工作目录 `/tmp/tmp.t1Va5cvyG4`（1.21.1）、`/tmp/tmp.lEx9fLriad`（1.21.2）均未生成；日志 413/408 行；无 `world tick unavailable`/`world render unavailable`/产品异常栈。

## 未覆盖
- 创造模式背包界面；护甲/武器/食物/药水分类排序；同类别不同物品排序细节；`invManagerDelay` 其他取值；界面打开期间手动拖拽/点击冲突；`screen_closed` 停止路径；1.21.1/1.21.2 原生新建世界。

## 证据
`evidence/phase1-invmanager-parity-2026-12-27/`：`summary.md`、`1211-inventory-sorted.png`、`1211-inventory-open.png`、`1211-disabled-inventory-open.png`、`1211-launch.log`、`1211-state-info.txt`、`1212-inventory-sorted.png`、`1212-inventory-open.png`、`1212-disabled-inventory-open.png`、`1212-launch.log`、`1212-state-info.txt`。
