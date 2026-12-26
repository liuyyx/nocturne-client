# Fabric 1.19.2 Stealer 真机验证（2026-12-26）

## 配置
- 当前 `probe.jar`（121559B，含 1.19.2 `StealerOverlay` 与共享 `nocturne.player.Stealer`）。
- 1.19.2 缓存（assets 已补全）+ `/tmp/nocturne-1192-mapped` + `reference-1.21.1`（`allowCommands=1`，临时副本降级加载；1.19.2 无 quickplay，手动 Singleplayer→Reference→Play→确认 `I know what I'm doing!`）+ 临时 state `/tmp/p14-st1192/state`；写 `state/runtime` 为 session UUID（`c6d5c7e2-bc28-4b7c-b843-ea79df32457e`），请求关闭 HUD/names/worldEsp/worldTraj/worldOre/killAura/scaffold/invManager，置 `stealer=true`、`stealerEnderChest=false`；初始 `ack` 第二行 `idle 68273141725676`。
- 玩家 `(5.5, 82.0, 6.5)`；`/setblock ~ ~1 ~1 minecraft:chest` → `Changed the block at 5, 83, 7`；`/item replace block ~ ~1 ~1 container.0 with minecraft:diamond_sword 1` → `Replaced a slot at 5, 83, 7 with [Diamond Sword]`；`/tp @s ~ ~ ~ 0 0` 后右键打开。

## 结果（PASS）
- 开箱日志：
  - `stealer menu open rows=3 title=Chest chestCount=1 invCount=0`
  - `stealer chest slot=0 item=minecraft.diamond_sword count=1`
  - `stealer take slot=0 item=minecraft.diamond_sword name=minecraft.diamond_sword count=1 window=1`
  - `stealer close reason=no_eligible chestCount=0 invCount=1`
- 背包 0→1，界面自动关闭，快捷栏末槽出现钻石剑（`01-menu-open-active.png` 开箱界面、`02-after-take-closed.png` 取后关闭）。
- `state/ack` 轮询记录 `idle → active → idle`（`active 68273515008643`，`ack-tokens.txt`）。
- 关闭测试：箱内放入 `iron_pickaxe`×1，右键开箱后 40ms 内置 `stealer=false`：日志 `stealer enabled=false`、`stealer stop reason=disabled chestCount=1 invCount=1`、`chest-after slot=0 item=minecraft.iron_pickaxe count=1`；未取物，箱子界面保持打开（`03-disabled-chest-open.png` 显示 Chest 界面、铁镐与背包钻石剑）。
- FrameLog 7459 行正常；无 `world tick unavailable`/`world render unavailable`/产品异常栈；bad 9 为可选资源缺失与降级世界数据包 `MapLike` 非致命告警（日志行数 5669）。

## 未覆盖
- 末影箱（`stealerEnderChest=true`）；大箱子（rows=6）；纯钻石等 `Kind.OTHER` 过滤；装备评分比较与跳过；背包满（hasRoom=false）；连续多件取物；关闭后重复开箱状态；1.19.2 原生存档新建。

## 证据
`evidence/fabric-stealer-1.19.2-2026-12-26/`：`summary.md`、`01-menu-open-active.png`、`02-after-take-closed.png`、`03-disabled-chest-open.png`、`stealer-log.txt`、`ack-tokens.txt`、`frames.jsonl`、`launch.log`。
