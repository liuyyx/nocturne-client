# Fabric 1.16.5 worldOre 可见矿物真机验证（2026-12-26）

## 配置
- 新 `probe.jar` 12-26 13:29 构建（81585B，含 1.16.5 `WorldOverlay` worldOre）。
- 缓存 `~/.cache/nocturne-fabric-p00/1.16.5` + `/tmp/p14-1165/save`（`allowCommands=1`，沿用轨迹测试的修改）+ 临时 state `/tmp/p14-ore1165/state`；手动 Singleplayer→存档→Play；经 `state/request` 关闭 HUD/names/worldEsp/worldTraj，置 `worldOre=true`。
- 场景：新建默认世界，出生点树顶，第一人称静止，viewport 624×372；剪贴板粘贴在 1.16.5 会附加 `v`，用 BackSpace 修正。

## 结果（PASS）
- 启用日志：`world feature ore=true`、`ores filter=all marks=0`（场景无天然矿物）。**PASS**。
- `/setblock ~ ~1 ~3 minecraft:diamond_ore` 成功（`Changed the block at -52, 82, -167`）；日志 `marks=1 [-52,82,-167=diamond]`；`01-diamond-ore.webp` 显示准星处 **Diamond Ore** 标签与青绿色矿物框。**PASS**。
- `/setblock ~ ~1 ~3 minecraft:stone` 后日志 `marks=0`，`02-stone-cleared.webp` 中矿物框/标签消失。**PASS**。
- `worldOre=false` 后日志 `[Nocturne] world feature ore=false cleared`，`03-ore-disabled.webp` 无残留。**PASS**。
- **FrameLog**：`frames.jsonl` 4700 行正常写入；无崩溃/异常栈，日志仅离线 Realms 认证与 OpenAL 打开失败（无声卡）告警。
- 未覆盖：自然生成矿物的可见路径（本存档 marks=0）、ore filter 与遮挡分支。

## 证据
`evidence/fabric-ore-1.16.5-2026-12-26/`：`summary.md`、`01-diamond-ore.webp`、`02-stone-cleared.webp`、`03-ore-disabled.webp`、`frames.jsonl`、`launch.log`。
