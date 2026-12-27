# Forge 1.8.9 Stealer 中文本地化标题真机验证（2026-12-27）

## 结论：FAIL（中文界面正常，但 Stealer 未接受中文箱子标题，无 menu open/take）
- 1.8.9 `zh_CN` 资源存在（`zh_CN.lang`：`container.chest=箱子`、`container.chestDouble=大型箱子`、`container.enderchest=末影箱`）；临时 game `options.txt` 设置 `lang:zh_CN` 后，标题界面/世界列表/聊天全部为中文（`01-title-zh_CN.png`）。
- 用当前最新 Forge 源码构建（`run.sh --product` 自动构建 `nocturne-probe.jar` 214246B，15:27:49，含 key 优先 `acceptsTitle(titleKey,title,...)`）并启动 `client.sh --overlay`；state/request 置 `stealer=true`（日志 `stealer enabled=true`），打开中文普通箱（GUI 标题 `箱子`，`02-normal-chest-zh.png`），**未出现 `stealer menu open`、`stealer take` 或 `not_chest`**；ack 第二行保持 `idle`；箱子界面保持打开未自动取物/关闭。
- 为排除偶发：在箱子界面打开期间将 `stealer` 置 false 再 true，日志正常记录 `stealer enabled=false/true`（证明 tick 在运行），仍无 `menu open/take`；无 Exception/FATAL。

## 环境/现场
- 严格仅隔离桌面 `mcp-niri_cua_isolated`；先停止残留；不提交 git。
- `client.sh --overlay`（`NOCTURNE_SOFTWARE_GL=1`，GUI 启动，`gui.log` 0 字节）；临时 game `/tmp/stealer-locale-forge/game`（1.8.9 存档副本 `Reference`、`options.txt lang:zh_CN`）；临时 state `/tmp/stealer-locale-forge/state`；未设 FRAMES/FIXTURE。
- 进入世界后因地面大量史莱姆阻挡，搭 y=100 石平台，传送玩家至 `(-454.5,101,-1333.5)` yaw 0；`/setblock -455 102 -1331 chest` 并 `/replaceitem block -455 102 -1331 slot.container.0 apple 1`（1.8.9 有效槽名 `slot.container.0`；物品用 apple 因 xdotool 无法输入下划线，日志 `将0号物品栏的物品替换为了1 * [苹果]`）；右键打开箱子，GUI 标题显示中文 `箱子`。

## 关键日志/状态
- 启动：`Built probe jar: /tmp/stealer-locale-forge/game/mods/nocturne-probe.jar`；`stealer registered`。
- 15:29:06：`stealer enabled=true`；15:33:57 箱内切换：`stealer enabled=false` / `stealer enabled=true`。
- 整份日志统计：`stealer menu open` **0**、`stealer take` **0**、`not_chest` **0**、`stealer enabled=true` 2、`stealer enabled=false` 1；`FATAL` 0、`Exception` 0、`world tick unavailable` 0、`world render unavailable` 0；ERROR 5 为离线资源/音频等既有告警。
- 最终 `ack`：`1 276d68c5-944c-0c0f-d6c3-8ea1425466e0 stealer 31 true`，第二行 `idle`；`runtime` 同会话；`request`/`ack`/`runtime`/`gui.log`/`overlay-key`/`game.log`/`options.txt` 已保存；无 `frames.jsonl`。
- 游戏/GUI 已关闭、隔离桌面已停止，无残留。

## 未覆盖/说明
- 因普通中文箱未被接受，未继续验证大箱/末影箱（按当前行为预计同样无法通过 key 识别）；未测英文 locale 对照（本轮仅中文客户端）。
- 需检查 Forge `StealerOverlay` 的 `titleKey` 提取：1.8.9 中文箱子 `getDisplayName()` 的组件类型/`func_150268_i` 结果可能未命中 `ChatComponentTranslation`，导致 `titleKey=null` 后按中文显示文本 `箱子` 回退比较失败（[INFERENCE]，基于无 menu open + 中文标题截图与源码路径）。
- 未测 GUI 修改 stealer（使用 state/request）；未测其他物品类型/大箱/末影箱。

## 证据
`evidence/forge189-stealer-locale-2026-12-27/`：
`summary.md`、`forge-client.log`、`game.log`、`options.txt`、`01-title-zh_CN.png`、`02-normal-chest-zh.png`、`request`、`ack`、`runtime`、`gui.log`、`overlay-key`、`hold`。
