# Fabric 1.21.2 Stealer 真机验证（2026-12-26）

## 配置
- 新 `probe.jar` 12-26 19:18 构建（121413B，含 1.21.2 `StealerOverlay` 与共享 `nocturne.player.Stealer`）。
- 1.21.2 缓存 + `1.21.1/reference-1.21.1`（`allowCommands=1`，临时副本自动升级）+ `PROBE_QUICKPLAY=1` + 临时 state `/tmp/p14-st1212/state`；写 `state/runtime` 为 request session UUID（`ae0a7ee6-be80-4c54-8415-18efce7bfaa6`），再写请求关闭 HUD/names/worldEsp/worldTraj/worldOre/killAura/scaffold/invManager，置 `stealer=true`、`stealerEnderChest=false`；初始 `ack` 第二行 `idle 55534792396344`。
- 玩家 `(0.5, 81.0, 9.5)`；`/setblock ~ ~1 ~1 minecraft:chest` → `Changed the block at 0, 82, 10`；`/item replace block ~ ~1 ~1 container.0 with minecraft:diamond_sword 1` → `Replaced a slot at 0, 82, 10 with [Diamond Sword]`；`/tp @s ~ ~ ~ 0 0` 面向箱子后右键打开。

## 结果（PASS）
- 开箱日志：
  - `stealer menu open rows=3 title=Chest chestCount=1 invCount=0`
  - `stealer chest slot=0 item=minecraft.diamond_sword count=1`
  - `stealer take slot=0 item=minecraft.diamond_sword name=minecraft.diamond_sword count=1 window=1`
  - `stealer close reason=no_eligible chestCount=0 invCount=1`
- 背包 0→1，界面自动关闭，快捷栏末槽出现钻石剑（`01-menu-open-active.png` 开箱界面、`02-after-take-closed.png` 取后关闭）。
- `state/ack` 轮询记录 `idle → active → idle`（`active 55535182175151`，`ack-tokens.txt`）。
- 关闭测试：箱内放入 `iron_pickaxe`×1，右键开箱后 40ms 内置 `stealer=false`：日志 `stealer enabled=false`、`stealer stop reason=disabled chestCount=1 invCount=1`、`chest-after slot=0 item=minecraft.iron_pickaxe count=1`；未取物，箱子界面保持打开（`03-disabled-chest-open.png` 显示 Chest 界面、铁镐与背包钻石剑）。
- FrameLog 27355 行正常；无 `world tick unavailable`/`world render unavailable`/崩溃/异常栈；13 条告警为可选资源与 Narrator `libflite` 缺失。

## 未覆盖
- 末影箱（`stealerEnderChest=true`）；大箱子（rows=6）；纯钻石等 `Kind.OTHER` 过滤；装备评分比较与跳过；背包满（hasRoom=false）；连续多件取物；关闭后重复开箱状态。

## 证据
`evidence/fabric-stealer-1.21.2-2026-12-26/`：`summary.md`、`01-menu-open-active.png`、`02-after-take-closed.png`、`03-disabled-chest-open.png`、`stealer-log.txt`、`ack-tokens.txt`、`frames.jsonl`、`launch.log`。
