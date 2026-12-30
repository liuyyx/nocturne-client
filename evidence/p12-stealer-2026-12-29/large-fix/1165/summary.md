# P12.3 大箱重测 - Fabric 1.16.5(2026-12-29)

## 结论:PASS(正确形成 Large Chest 并取物)
- **构建**:catalog `/tmp/nocturne-r3-catalog/probe-1.16.5.jar` → `/tmp/p12-large-1165/probe.jar`,**288901 B**,sha256 `238a4467d5621ac54d34fe86d72606e83a1c8a8f66e2f91f5f04951de4300b83`(匹配);独立 game(缓存 `mods/*.jar` + probe.jar,Java8 手动 `KnotClient` 1.16.5)、临时 state、存档副本;无 FRAMES/FIXTURE。
- **正确大箱形成方法**:先前 `/setblock` 直接放 chest 不触发邻接更新,导致两个单箱。本轮改为**玩家右键放置**:
  - `/setblock -27 101 284 stone`、`/setblock -26 101 284 stone` 建立 y=102 顶面承托方块;清理 `-27/-26/-28,102,284` 为 air;
  - `/replaceitem entity @s hotbar.0 minecraft:chest 2`,按 1 选中 hotbar 0;
  - 玩家分别站 `(-26.5,101,282.5, yaw0,pitch18)` 右键、`(-25.5,101,282.5, yaw0,pitch18)` 右键,在 `(-27,102,284)` 与 `(-26,102,284)` 放置两只相邻同朝向 chest;
  - `01-large-place.png`:显示合并后的宽大箱(单锁扣居中、横向双宽),非两个单箱。
- 在 `-27` 半箱放入 `/replaceitem block -27 102 284 container.0 diamond_sword 1`(实际映射大箱 slot=27)、`container.1 apple 1`(slot=28);玩家 `(-26.5,101,282.5)` yaw0 pitch0 右键,`stealer=true`:
  - `stealer menu open rows=6 title=Large Chest chestCount=2 invCount=28`(共享 Presenter 未打印 key 字段,rows=6/title=Large Chest 已确认大箱)
  - `stealer chest slot=27 item=diamond_sword count=1` / `slot=28 item=apple count=1`
  - `stealer take slot=27 item=diamond_sword name=diamond_sword count=1 window=1`
  - `stealer take slot=28 item=apple name=apple count=1 window=1`
  - `stealer close reason=no_eligible chestCount=0 invCount=30`
  - ack `stealer 2 true | idle`;`02-large-take.png`:界面自动关闭,热键栏出现 apple + diamond_sword、HUD inventory 新增两件图标;大箱清空,无误取。
- 说明:物品放在 `-27` 半箱,所以大箱槽号为 slot=27/28(而非 0/1);若放在 `-26` 半箱会映射 0/1。两物品均正确取走、`close no_eligible`。仅共享 `StealerBindings`/`[Nocturne]` 单路径,无 `confirm-mismatch`/`write_rejected`/`fault`。
- **日志/异常/清理**:`FATAL` 0、`Exception` 1(1.16.5 离线 Realms 告警,既有环境项)、`world render unavailable` 0、无 `frames.jsonl`;bad 0;无旧双路径。`launch.log`/`request`/`ack`/`runtime`/`latency.jsonl`/`launch.json` 已保存(最终 request 为 `stealer 2 true`——本轮验证完成后直接 desktop stop,未再发 false;静态状态未影响本轮日志);已停止游戏/隔离桌面(`state=stopped`),无 KnotClient 残留;未提交 git。

## 未覆盖/说明
- 确认了 rows=6/Large Chest 与双物品 take;未测 slot=0/1 特定半箱(本轮因在 -27 半箱放入映射 27/28);未测中文标题(en_us 下为 `Large Chest`)/容量满/末影箱(前轮已 PASS)/GUI。

## 证据
`evidence/p12-stealer-2026-12-29/large-fix/1165/`:
`summary.md`、`launch.log`、`launch.json`、`request`、`ack`、`runtime`、`latency.jsonl`、`01-large-place.png`、`02-large-take.png`。
