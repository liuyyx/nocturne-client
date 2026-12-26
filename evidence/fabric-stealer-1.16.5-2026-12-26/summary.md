# Fabric 1.16.5 Stealer 真机验证（2026-12-26）

## 配置
- 新 `probe.jar` 12-26 17:34 构建（119816B，含 1.16.5 `StealerOverlay` 与共享 `nocturne.player.Stealer`）。
- 缓存 + `/tmp/p14-1165/save`（`allowCommands=1`）+ 临时 state `/tmp/p14-st1165/state`；手动 Singleplayer→存档→Play；写 `state/runtime` 为 request session UUID（`9df59e1e-ae0a-4c8e-9c77-2939620a2cd9`），再写请求关闭 HUD/names/worldEsp/worldTraj/worldOre/killAura/scaffold，置 `stealer=true`、`stealerEnderChest=false`。
- 进入世界后 `ack` 第二行 `idle ...`（`idle 48653369142823`）。

## 结果（PASS）
- 命令成功：`/setblock ~ ~1 ~1 minecraft:chest` → `Changed the block at -52, 82, -169`；`/replaceitem block ~ ~1 ~1 container.0 minecraft:diamond_sword 1` → `Replaced a slot at -52, 82, -169 with [Diamond Sword]`。
- 玩家 `[-51.5,81.0,-169.5]`、Rotation `[0,0]`；对准箱子右键后日志：
  - `stealer menu open rows=3 title=Chest chestCount=1 invCount=0`
  - `stealer chest slot=0 item=minecraft.diamond_sword count=1`
  - `stealer take slot=0 item=minecraft.diamond_sword name=minecraft.diamond_sword count=1 window=1`
  - `stealer close reason=no_eligible chestCount=0 invCount=1`
- 背包 0→1，界面自动关闭，快捷栏可见钻石剑（`01-menu-open-active.webp` 开箱瞬间、`02-after-take-closed.webp` 取后关闭）。
- `state/ack` 轮询记录 `idle → active → idle`（`active 48669736923949`，`ack-tokens.txt`）。
- 关闭测试：箱内放入 `iron_pickaxe`×1，右键开箱后 40ms 内置 `stealer=false`：日志 `stealer enabled=false`、`stealer stop reason=disabled chestCount=1 invCount=1`、`chest-after slot=0 item=minecraft.iron_pickaxe count=1`；未取物，界面保持打开（`03-disabled-chest-open.webp`）。
- FrameLog 6376 行正常；无崩溃/异常栈，仅离线 `Failed to open OpenAL device` 与 Realms 401 告警。

## 未覆盖
- 末影箱（`stealerEnderChest=true`）；大箱子（rows=6）；纯钻石等 `Kind.OTHER` 过滤；装备评分比较与跳过；背包满（hasRoom=false）；连续多件取物；关闭后重复开箱状态。

## 证据
`evidence/fabric-stealer-1.16.5-2026-12-26/`：`summary.md`、`01-menu-open-active.webp`、`02-after-take-closed.webp`、`03-disabled-chest-open.webp`、`stealer-log.txt`、`ack-tokens.txt`、`frames.jsonl`、`launch.log`。
