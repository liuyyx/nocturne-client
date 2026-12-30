# P12.3 大箱重测 - Fabric 1.21.11(2026-12-29)

## 结论:PASS(正确形成 Large Chest 并取物)
- **构建**:catalog `/tmp/nocturne-r3-catalog/probe-1.21.11.jar` → `/tmp/p12-large-12111/probe.jar`,**291739 B**,sha256 `2cfcaf9083f233c0a67d4b39121a7bd0c45db714954a007ea3e288e05eb2c1a7`(匹配);独立 `/tmp/p12-large-12111/save`(`reference-p00-20261219` 副本)/state;`probe/fabric/run.sh ~/.cache/nocturne-fabric-p00/1.21.11`、`PROBE_QUICKPLAY=1`;无 FRAMES/FIXTURE。
- **正确大箱形成方法**:先前 `/setblock` 直接放 chest 不触发邻接合并;本轮改为**玩家右键放置**:
  - creative 建 y=100 平台(49 块);`/setblock -1 101 2 minecraft:stone`、`/setblock 0 101 2 minecraft:stone` 建立 y=102 顶面承托方块;清理 `-1/0,102,2` 为 air;
  - `/item replace entity nocturnetest container.0 with minecraft:chest 2`,按 1 选中 hotbar 0;
  - 玩家分别站 `(-0.5,101,0.5, yaw0,pitch20)` 右键、`(0.5,101,0.5, yaw0,pitch20)` 右键,在 `(-1,102,2)` 与 `(0,102,2)` 放置相邻同朝向 chest;
  - `01-large-place.png`:合并后的宽大箱(单锁扣居中、横向双宽),非两个单箱。
- 在 `(0,102,2)` 半箱 `/item replace block 0 102 2 container.0 with minecraft:diamond_sword 1`、`container.1 apple 1`;玩家 `(0.5,101,0.5)` yaw0 pitch0 右键,`stealer=true`:
  - `stealer menu open rows=6 title=Large Chest chestCount=2 invCount=0`
  - `stealer chest slot=0 item=diamond_sword count=1` / `slot=1 item=apple count=1`
  - `stealer take slot=0 item=diamond_sword name=diamond_sword count=1 window=1`
  - `stealer take slot=1 item=apple name=apple count=1 window=1`
  - `stealer close reason=no_eligible chestCount=0 invCount=2`
  - ack `stealer 2 true | idle`;`02-large-take.png`:界面自动关闭,热键栏出现 apple + diamond_sword、HUD inventory 新增两件图标;大箱清空,无误取;`stealer=false`(rev 3)。仅共享 `StealerBindings`/`[Nocturne]` 单路径,无 `confirm-mismatch`/`write_rejected`/`fault`。
- **日志/异常/清理**:`FATAL` 0、`Exception` 25(离线 auth/缓存缺 assets objects/旧 reference Forge 属性解码等既有环境告警)、`world render unavailable` 0、无 `frames.jsonl`;bad 0;无旧双路径。`launch.log`/`request`/`ack`/`runtime`/`latency.jsonl`/`launch.json` 已保存;已停止游戏/隔离桌面(`state=stopped`),无 KnotClient 残留;未提交 git。

## 未覆盖/说明
- 1.21.11 下聊天用 xdotool+wchord 输入 `:`/`_`(XTEST 修饰符失效,测试工具限制);未测中文标题(en_us 为 `Large Chest`)/容量满/末影箱(前轮已 PASS)/GUI。
- 1.16.5 中放入 -27 半箱映射 slot=27/28;本轮 1.21.11 放入 (0,102,2) 半箱映射 slot=0/1。

## 证据
`evidence/p12-stealer-2026-12-29/large-fix/12111/`:
`summary.md`、`launch.log`、`launch.json`、`request`、`ack`、`runtime`、`latency.jsonl`、`01-large-place.png`、`02-large-take.png`。
