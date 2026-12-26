# Fabric 1.21.6 Stealer 真机验证（2026-12-26）

## 配置
- 当前 `probe.jar`（121450B，含 1.21.6 `StealerOverlay` 与共享 `nocturne.player.Stealer`）。
- 1.21.6 缓存 + `/tmp/nocturne-1216-mapped` + `reference-1.21.1`（`allowCommands=1`）+ quickplay + 临时 state `/tmp/p14-ws1216/state`；session `184756fb-f98e-4371-8ee5-c226cb57b077`。
- 关闭 Scaffold 等模块，置 `stealer=true`、`stealerEnderChest=false`；初始 `ack` 第二行 `idle 60233776491960`。
- 玩家 `(1.5, 83.0, 9.5)`；`/setblock ~ ~1 ~1 minecraft:chest` → `Changed the block at 1, 84, 10`；`/item replace block ~ ~1 ~1 container.0 with minecraft:diamond_sword 1` → `Replaced a slot at 1, 84, 10 with [Diamond Sword]`；`/tp @s 1.5 83 9.5 0 0` 后右键打开。

## 结果（PASS）
- 开箱日志：
  - `stealer menu open rows=3 title=Chest chestCount=1 invCount=13`
  - `stealer chest slot=0 item=minecraft.diamond_sword count=1`
  - `stealer take slot=0 item=minecraft.diamond_sword name=minecraft.diamond_sword count=1 window=1`
  - `stealer close reason=no_eligible chestCount=0 invCount=14`
- 背包 13→14（`01-menu-open-active.png` 开箱界面中钻石剑已进入快捷栏末槽、`02-after-take-closed.png` 界面自动关闭、快捷栏见剑），箱子清空。
- `state/ack` 轮询记录 `idle → active → idle`（`active 60310498569819`，`ack-tokens.txt`）。
- 关闭测试：箱内放入 `iron_pickaxe`×1，右键开箱后 40ms 内置 `stealer=false`：日志 `stealer enabled=false`、`stealer stop reason=disabled chestCount=1 invCount=14`、`chest-after slot=0 item=minecraft.iron_pickaxe count=1`；未取物，界面保持打开（`03-disabled-chest-open.png`）。
- FrameLog 29451 行；无 `world tick unavailable`/`world render unavailable`/崩溃/异常栈；13 条告警为可选资源与 Narrator `libflite` 缺失。

## 未覆盖
- 末影箱（`stealerEnderChest=true`）；大箱子（rows=6）；纯钻石等 `Kind.OTHER` 过滤；装备评分比较与跳过；背包满（hasRoom=false）；连续多件取物；关闭后重复开箱状态。

## 证据
`evidence/fabric-stealer-1.21.6-2026-12-26/`：`summary.md`、`01-menu-open-active.png`、`02-after-take-closed.png`、`03-disabled-chest-open.png`、`stealer-log.txt`、`ack-tokens.txt`、`frames.jsonl`、`launch.log`。
