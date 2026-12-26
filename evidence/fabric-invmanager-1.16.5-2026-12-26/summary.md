# Fabric 1.16.5 InvManager 真机验证（2026-12-26）

## 配置
- 新 `probe.jar` 12-26 17:50 构建（130968B，含 1.16.5 `InvManagerOverlay` 与共享 `nocturne.player.InvManager`）。
- 缓存 + `/tmp/p14-1165/save`（`allowCommands=1`）+ 临时 state `/tmp/p14-im1165/state`；手动 Singleplayer→存档→Play；写 `state/runtime` 为 request session UUID（`1f4b1b79-3168-4ff9-8583-1986b863a865`），再写请求关闭 HUD/names/worldEsp/worldTraj/worldOre/killAura/scaffold/stealer，置 `invManagerDelay=50`、`invManager=true`；初始 `ack` 第二行 `idle 49642483840458`。
- 进入世界后执行 `/gamemode survival @s`、`/clear @s`（`No items were found`），`/give @s minecraft:dirt 10`、`diamond 5`、`dirt 10`、`stone 3`，再用 `/replaceitem entity @s inventory.0..3` 在主背包放置未合并布局 `[dirt10, diamond5, dirt10, stone3]`。

## 结果（PASS）
- 按 E 打开生存背包后日志：
  - `invmanager menu open invCount=56`
  - `before`: slot0 dirt20、slot1 diamond5、slot2 stone3、slot9 dirt10、slot10 diamond5、slot11 dirt10、slot12 stone3
  - `invmanager plan moves=3 clicks=7 invCount=56`
  - `invmanager move index=1/3 clicks=2 slots=11,9`
  - `invmanager move index=2/3 clicks=3 slots=12,10,12`
  - `invmanager move index=3/3 clicks=2 slots=12,11`
  - `invmanager sorted moves=3 clicks=7 invCount=56`
  - `invmanager clean invCount=56`
  - `after`: slot9 `dirt:0 count=20`（两堆 10 合并）、slot10 `stone:0 count=3`、slot11 `diamond:0 count=5`；热键栏 slot0..2 保持 `dirt20/diamond5/stone3` 不变（受保护）。
- 截图 `01-inventory-sorted.webp` / `01b-inventory-open.webp` 显示整理后的主背包与未变热键栏。
- `state/ack` 轮询记录 `idle → active`（`active 49689890460529`，`ack-tokens.txt`）。
- 关闭测试：背包打开时置 `invManager=false` → `invmanager enabled=false`、`invmanager stop reason=disabled`；截图 `02-disabled-inventory-open.webp` 显示界面保持打开、内容不变。
- FrameLog 7563 行正常；无崩溃/异常栈，仅离线 `Failed to open OpenAL device` 与 Realms 401 告警（2 行）。

## 未覆盖
- 创造模式背包界面；护甲/武器/食物/药水分类排序；同类别不同物品排序细节；`invManagerDelay` 其他取值；界面打开期间手动拖拽/点击冲突；`screen_closed` 停止路径（在 1.21.11 已验证）。

## 证据
`evidence/fabric-invmanager-1.16.5-2026-12-26/`：`summary.md`、`01-inventory-sorted.webp`、`01b-inventory-open.webp`、`02-disabled-inventory-open.webp`、`invmanager-log.txt`、`ack-tokens.txt`、`frames.jsonl`、`launch.log`。
