# Forge 1.8.9 Stealer 中文标题修复复测（2026-12-27）

## 结论：FAIL（中文界面正常，但修复后 Stealer 仍未接受普通中文箱，无 menu open/take）
- 当前 Forge 源码经 `client.sh --overlay` 自动构建：`/tmp/forge189-stealer-locale-fix/game/mods/nocturne-probe.jar` **214481B，15:57:24**；字节码确认含 `custom:`、`func_70005_c_`（getName）、`func_145818_k_`（hasCustomName）新逻辑。
- 临时 game `options.txt` 为 `lang:zh_CN`；标题/世界列表/聊天及箱子 GUI 均中文（`01-normal-chest-zh.png` 标题 `箱子`，slot0 苹果）。
- state/request 置 `stealer=true`（日志 `stealer enabled=true`），右键打开普通箱后：`stealer menu open` **0**、`stealer take` **0**、`not_chest` **0**；ack 第二行保持 `idle`；箱子 GUI 保持打开未自动取物。箱内将 stealer 置 false/true，日志正常记录 `enabled=false/true`（tick 在运行），仍无 `menu open/take`。
- 因普通箱即未被接受，大箱/末影箱/自定义名箱子未继续验证（未伪造结果）。

## 环境/步骤
- 严格仅隔离桌面 `mcp-niri_cua_isolated`；先停止残留；不提交 git。
- `client.sh --overlay`（`NOCTURNE_SOFTWARE_GL=1`，`gui.log` 0 字节）；临时 game `/tmp/forge189-stealer-locale-fix/game`（1.8.9 存档副本 `Reference` + `options.txt lang:zh_CN`）；临时 state `/tmp/forge189-stealer-locale-fix/state`；未设 FRAMES/FIXTURE。
- 因地面史莱姆阻挡，搭 y=100 石平台并传送玩家至 `(-454.5,101,-1333.5)` yaw 0；`/setblock -455 102 -1331 chest`；`/replaceitem block -455 102 -1331 slot.container.0 apple 1`（日志 `将0号物品栏的物品替换为了1 * [苹果]`）；右键打开箱子，GUI 标题中文 `箱子`。
- 关键日志：15:58:12 `stealer enabled=true`；15:59:53/54 箱内切换 `stealer enabled=false` / `stealer enabled=true`；无 `stealer menu open`/`take`/`close`/`not_chest`。
- 最终 `ack`：`1 7eff702e-3bb2-fbd0-2fbe-c76671978608 stealer 35 false`，第二行 `idle`；`runtime` 同会话；`request`/`ack`/`runtime`/`gui.log`/`overlay-key`/`hold`/`game.log`/`options.txt` 已保存；无 `frames.jsonl`。
- 日志统计：`FATAL` 0、`Exception` 0、`world tick unavailable` 0、`world render unavailable` 0；游戏/GUI 已关闭、隔离桌面已停止。

## 原因分析（INFERENCE）
- 1.8.9 客户端 `GuiChest` 的 lower inventory 是 `NetHandlerPlayClient` 根据打开窗口包创建的 `InventoryBasic(windowTitle, ...)`（`windowTitle` 已是本地化文本 `箱子`），其 `hasCustomName()` 返回 true、`getName()` 返回 `箱子`；`StealerOverlay` 新逻辑将其拼成 `custom:箱子` 并拒绝，因此所有普通箱（中文/英文窗口标题）都会进入 custom 拒绝分支。
- 需区分真实 `TileEntityChest` 自定义名与客户端 `InventoryBasic` 的本地化窗口标题（例如 `InventoryBasic` 场景回退组件 key `container.chest`，仅真实自定义名才 `custom:` 拒绝），再复测中文/大箱/末影箱/自定义名。

## 未覆盖
- 大箱（大型箱子）、末影箱（末影箱）、自定义名箱子（`/blockdata` CustomName）均因普通箱未接受而未达；未测 GUI 改 stealer（本轮 state/request）；未测英文 locale 对照。

## 证据
`evidence/forge189-stealer-locale-fix-2026-12-27/`：
`summary.md`、`forge-client.log`、`game.log`、`options.txt`、`01-normal-chest-zh.png`、`request`、`ack`、`runtime`、`gui.log`、`overlay-key`、`hold`。
