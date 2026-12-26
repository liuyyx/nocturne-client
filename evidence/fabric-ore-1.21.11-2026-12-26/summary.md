# Fabric 1.21.11 worldOre 可见矿物真机验证（2026-12-26）

## 配置
- 新 `probe.jar` 12-26 13:24 构建（81957B，含 `WorldOverlay` worldOre/VisibleOres）。
- 缓存 `~/.cache/nocturne-fabric-p00/1.21.11` + reference 存档 + `PROBE_QUICKPLAY=1` + 临时 state `/tmp/p14-ore12111/state`；经 `state/request` 关闭 HUD 7 组件、names/worldEsp/worldTraj，置 `worldOre=true`。
- 场景：reference P00 盔甲架，相机 `[0.5, ~5.62, 0.5, yaw 0, pitch 0]`（夜间/室内，默认）。初始日志 `world feature ore=true`、`ores filter=all marks=3 [2,9,-5=redstone, ...]`（矿物在相机后方，画面不可见）。

## 结果（PASS）
- **放置矿物**：聊天命令 `/setblock ~ ~1 ~3 minecraft:diamond_ore`（剪贴板粘贴 + BackSpace 去除粘贴附加的 `v`）成功：`Changed the block at 0, 5, 3`；日志 `ores filter=all marks=4 [0,5,3=diamond, ...]`；`02-diamond-ore.webp` 显示准星处 `Diamond Ore` 标签与青绿色矿物框。**PASS**。
- **换 stone**：`/setblock ~ ~1 ~3 minecraft:stone` 后日志 `marks=3`（diamond 移除），`03-stone-cleared.webp` 中矿物框与标签消失。**PASS**。
- **关闭 worldOre**：`state/request` 写 `worldOre=false` 后日志 `[Nocturne] world feature ore=false cleared`；`04-ore-disabled.webp` 无矿物标记。**PASS**。
- **FrameLog**：`frames.jsonl` 4797 行正常写入；无崩溃/异常栈，日志仅离线缺失可选资源 `NoSuchFileException`、Realms 401 等告警。
- 未覆盖：自然生成矿物在相机前方的可见路径（本场景初始 3 个 redstone 在背后）、矿物过滤（worldOre filter）与透视遮挡分支。

## 证据
`evidence/fabric-ore-1.21.11-2026-12-26/`：`summary.md`、`01-ore-initial.webp`、`02-diamond-ore.webp`、`03-stone-cleared.webp`、`04-ore-disabled.webp`、`frames.jsonl`、`launch.log`。
