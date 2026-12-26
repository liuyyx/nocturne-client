# Fabric 1.21.11 Stealer 真机验证（2026-12-26）

## 配置
- 新 `probe.jar` 12-26 17:22 构建（120709B，含 `StealerOverlay` 与共享 `nocturne.player.Stealer`）。
- 缓存 + reference 存档 + `PROBE_QUICKPLAY=1` + 临时 state `/tmp/p14-st12111/state`；写 `state/runtime` 为 request session UUID（`8374fc95-7341-4207-8fdd-a8acb3605555`），再写请求关闭 HUD/names/worldEsp/worldTraj/worldOre/killAura/scaffold，置 `stealerEnderChest=false`、`stealer=true`。
- 场景：reference 存档玩家 `[0.5,4.0,0.5]`、Rotation `[0,0]`。`~ ~1 ~3` 的箱子被中央盔甲架遮挡，右键命中盔甲架；改在 `~ ~1 ~1` 放置箱子并 `item replace block ~ ~1 ~1 container.0 ...` 填充后，右键（`--button right`）成功打开。

## 结果（PASS）
- 纯钻石测试：日志 `stealer menu open rows=3 title=Chest chestCount=8 invCount=0`、`stealer chest slot=0 item=minecraft.diamond count=8`、`stealer close reason=no_eligible chestCount=8 invCount=0`。说明：`diamond` 为 `Kind.OTHER` 且非方块/特殊/食物，`usefulOnly` 下被过滤，未取物（符合模型设计）。
- 装备测试（箱子 slot0=`diamond_sword`×1，slot1=`diamond`×8）：
  - `stealer menu open rows=3 title=Chest chestCount=9 invCount=0`
  - `stealer take slot=0 item=minecraft.diamond_sword name=minecraft.diamond_sword count=1 window=2`
  - `stealer close reason=no_eligible chestCount=8 invCount=1`
  - `stealer chest-after slot=1 item=minecraft.diamond count=8`
  - 背包从 0→1（`03-after-take-closed.webp` 快捷栏可见钻石剑）；界面自动关闭；箱子中钻石保留。`02-menu-open-active.webp` 为打开瞬间界面。
  - `state/ack` 轮询记录 `idle → active → idle`（`active 48177045377903`，`ack-tokens.txt`）。
- 关闭测试：箱内放入 `iron_pickaxe`×1，右键打开后在 40ms 内置 `stealer=false`：日志 `stealer enabled=false`、`stealer stop reason=disabled chestCount=9 invCount=1`，`chest-after` 两槽物品完整；`04-disabled-chest-open.webp` 显示箱子界面保持打开、未取物。
- 共 3 次菜单打开；FrameLog 24720 行正常；无崩溃/异常栈，仅离线缺失可选资源 `NoSuchFileException` 告警（18 行）。

## 未覆盖
- 末影箱（`stealerEnderChest=true`）；大箱子（rows=6）；护甲/工具按已有装备评分比较与跳过逻辑；背包满（hasRoom=false）；一次打开连续取多件物品；关闭后再次打开同一箱子的去重/状态。

## 证据
`evidence/fabric-stealer-1.21.11-2026-12-26/`：`summary.md`、`02-menu-open-active.webp`、`03-after-take-closed.webp`、`04-disabled-chest-open.webp`、`stealer-log.txt`、`ack-tokens.txt`、`frames.jsonl`、`launch.log`。
