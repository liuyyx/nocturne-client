# P12.3 Stealer 边界 - Fabric 1.16.5(2026-12-29)

## 结论:部分 PASS(末影箱 PASS;大箱未能形成,FAIL/未覆盖)
- **构建**:`/tmp/nocturne-r3-catalog/probe-1.16.5.jar` → `/tmp/p12-stealer-1165/probe.jar`,**288901 B**,sha256 `238a4467d5621ac54d34fe86d72606e83a1c8a8f66e2f91f5f04951de4300b83`(匹配 summary);独立 game(缓存 `mods/*.jar` + probe.jar,Java8 手动 `KnotClient` 1.16.5)、临时 state、存档副本;无 FRAMES/FIXTURE。
- **场景**:沿用 1.16.5 Reference y=100 平台;玩家 `(-26.5,101,282.5)` yaw0 pitch10 面向 `(-27,102,284)`。

### 1. 大箱:FAIL/未覆盖(命令放置未合并为 Large Chest)
- 尝试 `/setblock -28 102 284 minecraft:chest` + `/setblock -27 102 284 minecraft:chest`,并尝试在箱上方 `setblock` 触发邻接更新、以及显式 `minecraft:chest[facing=north,type=right/left]`;箱子仍渲染为两只独立单箱(截图 `01-large-chest.png`:两侧各有独立锁扣)。
- 将物品放入 `-28` 的 `container.0 diamond_sword`、`container.1 apple`,右键面向 `-27` 时仅打开单箱:
  - `stealer menu open rows=3 title=Chest chestCount=0 invCount=33` → `close reason=no_eligible`
- 最终将物品分别置于 `-28`(sword)/`-27`(apple)后打开右侧单箱:
  - `stealer menu open rows=3 title=Chest chestCount=1 invCount=34`
  - `stealer chest slot=1 item=apple count=1`
  - `stealer take slot=1 item=apple name=apple count=1 window=12`
  - `stealer close reason=no_eligible chestCount=0 invCount=35`
- **未观察到 `rows=6` / `Large Chest` / `key=container.chestDouble`**,无法确认大箱标题/槽位合并/无误取;记录为 FAIL/未覆盖(疑似命令 setblock 未触发 chest 邻接合并,非 Stealer 取物错误;但按任务要求不能标 PASS)。单箱取物正常。

### 2. 末影箱:PASS
- `/setblock -28 102 284 stone`、`-27 102 284 ender_chest`;`/replaceitem entity @s enderchest.0 minecraft:apple 1` 成功(`Replaced a slot on NocturneTest with [Apple]`)。
- **`stealerEnderChest=false`**:右键打开 Ender Chest GUI(`02-ender-disabled.png`,GUI 内 slot0 apple 可见),apple 未被取;共享 Presenter 在 pickEnderChest=false 时忽略末影箱,不输出 menu open/take 日志;`Escape` 关闭。
- **`stealerEnderChest=true`**:
  - `stealer menu open rows=3 title=Ender Chest chestCount=1 invCount=33`
  - `stealer chest slot=0 item=apple count=1`
  - `stealer take slot=0 item=apple name=apple count=1 window=10`
  - `stealer close reason=no_eligible chestCount=0 invCount=34`
  - `03-ender-take.png`:界面自动关闭,热键栏出现 apple,HUD inventory 新 apple 图标;末影箱清空。
- **空箱重开**:`menu open rows=3 title=Ender Chest chestCount=0 invCount=34` → `close reason=no_eligible chestCount=0 invCount=34`。
- 恢复 `stealerEnderChest=false`、`stealer=false`(ack 连续正常);无 `confirm-mismatch`/`write_rejected`/`fault`。

## 日志/异常/清理
- 仅共享 `[Nocturne]`/`Bindings` 单路径,无旧 names/StealerOverlay/Hud 双路径;bad 0;`FATAL` 0、`world render unavailable` 0、无 `frames.jsonl`;`Exception` 1 为 1.16.5 离线 Realms 告警(既有环境项)。
- `launch.log`/`request`/`ack`/`runtime`/`latency.jsonl`/`launch.json` 已保存;已停止游戏/隔离桌面(`state=stopped`),无 KnotClient 残留;本轮提交纳入仓库。

## 未覆盖/说明
- 大箱 `rows=6`/`title=Large Chest`/`container.chestDouble`/双槽合并未验证(命令放置未形成双箱);中文 locale 未测(本轮 options en_us);未测其他物品/容量满/GUI。
- 1.16.5 `/replaceitem entity @s slot.enderchest.0` 槽名无效(正确 `enderchest.0`),已修正。
