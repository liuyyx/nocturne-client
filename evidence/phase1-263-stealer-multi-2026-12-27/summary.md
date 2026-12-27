# P12.3 Stealer 多物品/部分容量补充（Fabric 26.3，2026-12-27）

## 结论：PASS
- **单箱多物品/部分堆叠/部分容量：PASS** — 初始箱 98 件、背包 2208 件（1 空位）；按顺序取 sword×1、dirt×64（仅 32 个填入背包 dirt×32 部分堆叠，余 32 留在箱槽 1），无空间后 `close no_eligible`；总量守恒 2306=2306，无复制/丢失。
- **末影箱多物品/部分容量：PASS** — 背包 35 格 dirt×64 + 1 空位（2240）；末影箱 98 件；仅取 sword×1，剩余 dirt64/dirt32/pickaxe 因无空位保留，`close no_eligible`；总量守恒 2338=2338。
- **状态/日志/清理：PASS**。

## 环境
- 严格仅隔离桌面 `mcp-niri_cua_isolated`；先停止残留桌面/进程；不提交 git。
- 26.3 `probe.jar`（198553B，sha256 `2d807e30ceb4dea9…`）；缓存 + `/tmp/phase1-263-trajfix/save`（1.21.11 reference 副本）复制到 `/tmp/phase1-263-stealer-multi/save`，26.3 升级加载；临时 state `/tmp/phase1-263-stealer-multi/state`；未设 `NOCTURNE_FRAMES`/`NOCTURNE_FIXTURE`。
- 本次未启动 GUI，使用游戏 + state/request（runtime 会话 `66666666-7777-8888-9999-aaaaaaaaaaaa`）；`ack`/`runtime` 正常。

## 1. 单箱多物品 + 部分堆叠
- 箱子：`(0,5,1)`；`/item replace block 0 5 1 container.0..3` 放入 diamond_sword×1、dirt×64、dirt×32、iron_pickaxe×1（chestCount=98）。
- 背包：`/item replace entity @s container.0..33 with dirt 64` + `container.34 dirt 32`，slot35 留空；日志 `invCount=2208`（34×64+32），仅 1 空位。
- 开启 `stealer=true`，右键开箱（15:12:33）：
  - `stealer menu open rows=3 title=Chest chestCount=98 invCount=2208`
  - `chest slot=0 diamond_sword count=1`、`slot=1 dirt count=64`、`slot=2 dirt count=32`、`slot=3 iron_pickaxe count=1`
  - `stealer take slot=0 item=minecraft.diamond_sword name=minecraft.diamond_sword count=1 window=1`
  - `stealer take slot=1 item=minecraft.dirt name=minecraft.dirt count=64 window=1`
  - `stealer close reason=no_eligible chestCount=65 invCount=2241`
  - `chest-after slot=1 dirt count=32`、`slot=2 dirt count=32`、`slot=3 iron_pickaxe count=1`
- 结果：sword 填入唯一空位；dirt64 仅 32 个补满背包 dirt×32→64，余 32 留箱槽 1；dirt32 与 pickaxe 因无空位/无同物品未满堆叠空间未取，自动关闭 `no_eligible`；`98+2208=2306`、`65+2241=2306` 守恒；截图 `01-multi-chest-take.png`。

## 2. 末影箱多物品 + 1 空位
- 先 `stealer=false`；`/clear @s diamond_sword 1` 清出 1 空位（背包 35 格 dirt×64，invCount=2240）；`/setblock 0 5 1 ender_chest`；`/item replace entity @s enderchest.0..3` 放入 diamond_sword×1、dirt×64、dirt×32、iron_pickaxe×1（98 件）；`stealerEnderChest=true`、`stealer=true`。
- 右键打开（15:13:02–03）：
  - `stealer menu open rows=3 title=Ender Chest chestCount=98 invCount=2240`
  - `chest slot=0 diamond_sword count=1`、`slot=1 dirt count=64`、`slot=2 dirt count=32`、`slot=3 iron_pickaxe count=1`
  - `stealer take slot=0 item=minecraft.diamond_sword name=minecraft.diamond_sword count=1 window=2`
  - `stealer close reason=no_eligible chestCount=97 invCount=2241`
  - `chest-after slot=1 dirt count=64`、`slot=2 dirt count=32`、`slot=3 iron_pickaxe count=1`
- 结果：仅取 sword 填入唯一空位，余物无空间保留；`98+2240=2338`、`97+2241=2338` 守恒；无刷物品/异常；截图 `02-enderchest-multi.png`。随后 `stealer=false`、`stealerEnderChest=false`。

## 状态/日志/清理
- 最终 `ack`：`1 66666666-7777-8888-9999-aaaaaaaaaaaa stealerEnderChest 8 false`；`runtime` 同会话；`request`/`ack`/`runtime`/`latency.jsonl` 已保存；`stealer-log.txt` 汇总全部 stealer 日志。
- 未设 FRAMES，无 `frames.jsonl`。
- 无 `world tick unavailable`/`world render unavailable`/`product trajectory read failed`/FATAL；Exception 33/ERROR 9 为旧 reference 存档升级序列化/离线资源等既有告警；无产品功能异常。
- 游戏已关闭、隔离桌面已停止，无残留。

## 未覆盖/说明
- 本次未启动 GUI；仅 state/request。
- 末影箱测试时背包 dirt 全为满堆叠，仅验证“1 空位 + 多物品”选择/关闭，未验证末影箱场景下的部分堆叠合并（部分堆叠合并已在单箱验证）。
- 仅单次样本；未测多个空位、更多物品类型、负容量/异常槽位。
- 未在关闭后重新打开空箱验证 `chestCount=0`（本轮用 `chest-after` 日志确认剩余物）。

## 证据
`evidence/phase1-263-stealer-multi-2026-12-27/`：
`summary.md`、`launch.log`、`stealer-log.txt`、`01-multi-chest-take.png`、`02-enderchest-multi.png`、`request`、`ack`、`runtime`、`latency.jsonl`。
