# P12.3 Stealer 边界 - Fabric 1.21.11(2026-12-29)

## 结论:部分 PASS(末影箱 PASS;大箱未能形成,FAIL/未覆盖)
- **构建**:`/tmp/nocturne-r3-catalog/probe-1.21.11.jar` → `/tmp/p12-stealer-12111/probe.jar`,**291739 B**,sha256 `2cfcaf9083f233c0a67d4b39121a7bd0c45db714954a007ea3e288e05eb2c1a7`(匹配 summary);独立 save(`reference-p00-20261219` 副本)/state;`probe/fabric/run.sh ~/.cache/nocturne-fabric-p00/1.21.11`、`PROBE_QUICKPLAY=1`;无 FRAMES/FIXTURE。
- **场景/工具**:Welcome→Continue;creative 建 y=100 平台,chest 位于 `(-1,102,2)`/`(0,102,2)`,玩家 `(0.5,101,0.5)` yaw0 pitch5;survival+resistance;`options.txt` en_us。1.21.11 Xwayland 下 XTEST 修饰符失效,聊天用 xdotool+wchord 输入 `:`/`_`;目标用小写 `nocturnetest`。

### 1. 大箱:FAIL/未覆盖(命令放置未合并为 Large Chest)
- `/setblock -1 102 2 minecraft:chest` + `/setblock 0 102 2 minecraft:chest`;`/item replace block 0 102 2 container.0 diamond_sword 1`、`container.1 apple 1`;右键打开 `(0,102,2)`:
  - `stealer menu open rows=3 title=Chest chestCount=2 invCount=0`
  - `stealer chest slot=0 item=diamond_sword count=1` / `slot=1 item=apple count=1`
  - `stealer take slot=0 item=diamond_sword window=1`
  - `stealer take slot=1 item=apple window=1`
  - `stealer close reason=no_eligible chestCount=0 invCount=2`
  - `01-large-chest.png`:实际打开单箱并取走两物品(单箱流程正常);**未出现 `rows=6`/`Large Chest`/`key=container.chestDouble`**;两相邻 setblock 箱在该环境未合并,记录为 FAIL/未覆盖。
- 无 `confirm-mismatch`/`write_rejected`/`fault`。

### 2. 末影箱:PASS
- `/setblock -1 102 2 stone`、`/setblock 0 102 2 ender_chest`;`/item replace entity nocturnetest enderchest.0 with minecraft:apple 1` 成功(`Replaced a slot on NocturneTest with [Apple]`)。
- **`stealerEnderChest=false`**:右键打开 Ender Chest GUI(`02-ender-disabled.png`,含 apple);无 `stealer menu open/take` 日志(共享 Presenter 对 pickEnderChest=false 直接忽略),apple 保留;Escape 关闭。
- **`stealerEnderChest=true`**:
  - `stealer menu open rows=3 title=Ender Chest chestCount=1 invCount=2`
  - `stealer chest slot=0 item=apple count=1`
  - `stealer take slot=0 item=apple name=apple count=1 window=3`
  - `stealer close reason=no_eligible chestCount=0 invCount=3`
  - `03-ender-take.png`:界面自动关闭,热键栏/HUD 出现 apple(新增),末影箱清空。
- **空箱重开**:`menu open rows=3 title=Ender Chest chestCount=0 invCount=3` → `close reason=no_eligible chestCount=0 invCount=3`。
- 恢复 `stealerEnderChest=false`、`stealer=false`;ack 正常,无 `confirm-mismatch`/`write_rejected`/`fault`。

## 日志/异常/清理
- 仅共享 `[Nocturne]`/`Bindings` 单路径;无旧 names/StealerOverlay/Hud 双路径;bad 0;`FATAL` 0、`world render unavailable` 0、无 `frames.jsonl`;`Exception` 26 为离线 auth/缓存缺 assets objects/旧 reference Forge 属性解码等既有环境告警,非产品异常。
- `launch.log`/`request`/`ack`/`runtime`/`latency.jsonl`/`launch.json` 已保存;已停止游戏/隔离桌面(`state=stopped`),无 KnotClient 残留;本轮提交纳入仓库。

## 未覆盖/说明
- 大箱 `rows=6`/`title=Large Chest`/`key=container.chestDouble` 未验证(两相邻 setblock 箱未合并);中文 locale 未测(本轮 en_us);未测其他物品/容量满/GUI。
- 1.21.11 标题为英文 `Chest`/`Ender Chest`,未出现本地化差异。
