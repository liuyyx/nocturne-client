# Fabric 26.3 worldOre 可见矿物真机验证（2026-12-26）

## 配置
- 新 `probe.jar` 12-26 13:26 构建（82657B，含 26.3 `WorldOverlay` worldOre）。
- 缓存 `~/.cache/nocturne-fabric-p00/26.3` + `/tmp/p14-263/save`（升级确认）+ `PROBE_QUICKPLAY=1` + 临时 state `/tmp/p14-ore263/state`；经 `state/request` 关闭 HUD 7 组件、names/worldEsp/worldTraj，置 `worldOre=true`。
- 场景：P00 盔甲架 reference 场景，相机 `[0.5, ~5.62, 0.5, yaw 0, pitch 0]`（夜间/室内）。初始日志 `world feature ore=true`、`ores filter=all marks=3 [2,9,-5=redstone, ...]`（矿物在相机后方，画面不可见）。

## 结果（PASS）
- **放置矿物**：`/setblock ~ ~1 ~3 minecraft:diamond_ore` 成功（`Changed the block at 0, 5, 3`；首次因多按一次 BackSpace 导致 `diamond_or` 失败，26.3 剪贴板粘贴无需修正）。日志 `marks=4 [0,5,3=diamond, ...]`；`01-diamond-ore-ok.webp` 显示 **Diamond Ore** 标签与青绿色矿物框。**PASS**。
- **换 stone**：`/setblock ~ ~1 ~3 minecraft:stone` 后日志 `marks=3`，`02-stone-cleared.webp` 中框/标签消失。**PASS**。
- **关闭 worldOre**：`worldOre=false` 后日志 `[Nocturne] world feature ore=false cleared`，`03-ore-disabled.webp` 无残留。**PASS**。
- **FrameLog**：`frames.jsonl` 5876 行正常写入；无崩溃/异常栈，日志仅离线缺失可选资源 `NoSuchFileException`、Realms 401 等告警。
- 未覆盖：自然生成矿物位于相机前方的可见路径（初始 3 个 redstone 在背后）、ore filter 与遮挡分支。

## 证据
`evidence/fabric-ore-26.3-2026-12-26/`：`summary.md`、`01-diamond-ore-ok.webp`、`02-stone-cleared.webp`、`03-ore-disabled.webp`、`frames.jsonl`、`launch.log`。
