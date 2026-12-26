# P12.3 · ACCEPTANCE C 逐格验收准入与阻塞矩阵（未开始）

日期：2026-12-21
状态：**未完成**。本轮只核对准入条件与已有证据覆盖，不新增伪造 PASS，不把 P12.2 的 P00 短测当作 ACCEPTANCE C。

## 验收前置

- 首个原生环境：Linux Niri/XWayland 隔离桌面，RTX 5060，窗口化。
- P12.3 要求在首个可用原生环境对每个适用版本与加载环境执行 ACCEPTANCE C：真实启动、加载世界、逐项测试（P00/P02/P04 与 P08/P09/P10/P11 功能）。
- 当前阶段依赖 P07–P11；P11 仍 BLOCKED（仅 11.2 模型资产来源/授权待用户确认；11.1、11.3、11.4、11.5 已完成 Forge 1.8.9 两轮离线验收，见 [P11/report.md](../../P11/report.md)），不能签 P12.3。

## 现有证据覆盖（Linux）

| 组合 | P00 | P02/P04 | P08 | P09 | P10 | P11 | 结论 |
|---|---|---|---|---|---|---|---|
| Forge 1.8.9 | PASS（P00 锚点 + P12.2 短测） | PASS（P02/P04 锚点） | PASS（本机范围） | PASS（1.8.9 范围） | PASS（1.8.9 范围） | BLOCKED（11.1/11.3/11.4/11.5 PASS；11.2 BLOCKED） | **BLOCKED** |
| Fabric 1.16.5 | PASS（P03 锚点） | PASS（P03/P04 锚点） | 未接线/未测 | 未接线/未测 | 未接线/未测 | BLOCKED | **BLOCKED** |
| Fabric 1.21.11 | PASS（P00 锚点） | PASS（P04 锚点） | 未接线/未测 | 未接线/未测 | 未接线/未测 | BLOCKED | **BLOCKED** |
| Fabric 26.3 | PASS（P00 锚点） | PASS（P04 锚点） | 未接线/未测 | 未接线/未测 | 未接线/未测 | BLOCKED | **BLOCKED** |
| 其余 Fabric/Forge 适用版本 | P00 短测 PASS（见 `12.2/*-p00.log`） | 未逐版本跑 P12.3 | 未逐版本 | 未逐版本 | 未逐版本 | BLOCKED | **NOT RUN** |
| 原版（vanilla） | 无受支持入口 | — | — | — | — | — | **BLOCKED**（201 行） |
| NeoForge | 官方元数据不可达 | — | — | — | — | — | **UNKNOWN**（201 行） |

## 环境准备进展

- Java 16 持久缓存 `$HOME/.cache/nocturne-jre16` 已登记到 P12.1 清单的 1.17/1.17.1 行；`probe/fabric/run.sh` 在未设置 `PROBE_JAVA` 且要求 Java 16 时自动回退该路径，已用 `bash -x` 验证解析到 `/home/liuyyx/.cache/nocturne-jre16/bin/java`。
- P00/P12.2 的 Forge 54 版、Fabric 49 版短测日志仍在 `plan/reports/P12/12.2/`；它们只证明各版本 P00 投影/标签一致性，不替代 P02/P04/P08/P09/P10/P11 的逐项验收。

## 解除条件

1. P11 解除阻塞或用户明确允许按当前状态记录 P12 阻塞。
2. 将 P08/P09/P10 等功能按版本族接入对应 Fabric/Forge 宿主，并按 P12.3 要求在 Linux 原生环境逐格真实执行、保留证据。
3. 每次适配器改动后复测对应族首尾、改动版本和受牵连能力；不得用组内相似替代逐个实测。

## 2026-12-26 Fabric 1.21.11 HUD 接线进度（真机 PASS）

- 已新增 `probe/fabric/1.21.11/HudOverlay.java`，由 `Host` 在现有 fixture markers/FrameLog 之后调用；仅 `NOCTURNE_STATE` 设置时启用产品 HUD，未设置时保持旧行为。
- 已接入 7 个组件：Target HUD（准星 `class_3966` 实体，回退自身玩家；显示玩家名/血量/上限/护甲/食物）、ArrayList（模块开关）、Keybinds（`hud-keybinds.conf`，默认 menu/editor/language）、Keystrokes（GLFW 实时按键）、Potions（真实状态效果）、Notifications、Inventory（36 格真实物品栏）。HUD 编辑器 UI 未接入。
- `probe/fabric/build.sh` 已加入 `probe/hud/*` 纯模型与 `HudOverlay.java` 编译；针对 1.21.11 缓存及 Fabric Loader 基线 mapped 目录离线编译 PASS（`/tmp/fabric-12111-hud-build.log`），未启动游戏/桌面。
- 真机验证 2026-12-26 PASS（`evidence/fabric-hud-1.21.11-2026-12-26/summary.md`）：Target HUD、ArrayList、Keybinds、Keystrokes、Inventory 36 格、Notifications PASS；Potions 面板显示 "No effects"，带效果列表未覆盖（`/effect` 虚拟键盘输入失败）；Markers/FrameLog PASS（6064 行、targets=3）；无崩溃/异常栈。HUD 编辑器 UI 未接入；其他 Fabric/Forge 版本未接线；P12.3 矩阵结论不变（仍 BLOCKED）。

## 2026-12-26 Fabric 1.21.11 世界层接线进度（真机 PASS）

- 新增 `probe/fabric/1.21.11/WorldOverlay.java`，由 `Host` 在现有 fixture markers/FrameLog 之后、HUD 之前调用；仅 `NOCTURNE_STATE` 设置时按 `settings.flag("names", false)` / `settings.flag("worldEsp", false)` 绘制 living 实体与 fixture ArmorStand 的名称标签/可见框。
- 复用 `ReferenceProjection.bounds`、`Esp2D.clip/renderable`、`NameTagStyle` 与 Host `outline`/`centered`；可见性用 `game.field_1724.method_6057(entity)`（与现有 fixture markers 一致），跳过自身；`probe/fabric/build.sh` 已加入 `WorldOverlay.java`、`probe/world/Esp2D.java`、`NameTagStyle.java` 编译。
- 离线编译 PASS（`/tmp/fabric-12111-world-build.log`）；真机验证 2026-12-26 PASS（`evidence/fabric-world-1.21.11-2026-12-26/summary.md`）：fixture ArmorStand 可见名称/框（Right/Left 显示、Hidden 遮挡不绘制、关闭后消失）；FrameLog/markers 正常（6619 行、targets=3）；living 实体真机未覆盖。
- Fabric 端 `Settings` 不读取 `gui.conf`，目前通过 `$NOCTURNE_STATE/request` 生效（限制/下一步）；矿石/轨迹/战斗/移动/背包整理模块仍未接线；P12.3 矩阵结论不变（仍 BLOCKED）。

## 2026-12-26 Fabric 1.21.11 worldTraj 接线进度（代码完成，真机 PASS）

- 真机验证 2026-12-26 PASS（`evidence/fabric-traj-2026-12-26/summary.md`）：雪球近距命中 `ticks=0` 终点框、切空槽 `traj preview cleared (no throwable held)` 无残留、FrameLog 正常；多步飞行轨迹/右键投掷/关闭 `worldTraj=false` 分支未覆盖。

- 扩展 `probe/fabric/1.21.11/WorldOverlay.java`：按 `settings.flag("worldTraj", false)` 接入 `probe/world/Trajectory` 纯模型（`Kind`/`Preview`/`Collision`），仅主手弓/雪球/蛋/末影珍珠生效；物品字段经 `javap` 核对为 `class_1802.field_8102/8543/8803/8634`；1.21.11 世界射线使用 `class_1922.method_17742(class_3959)`（`COLLIDER`/`NONE`/`class_3726.method_16194`），命中位置/轴取 `class_3965.method_17784`/`method_17780` 与 `class_2350.method_10166`。
- 语义参考 Forge 产品轨迹路径：玩家眼位（`method_5836`，y-0.1）与插值朝向（`method_5695`/`method_5705`），1.8.9 初速度箭 3.0/其余 1.5，160 步；`settings.runtime("worldTraj", active/idle/null)`；日志 `traj preview kind=... axis=... ticks=...` 与 cleared；无投掷物/关闭/射线异常取消旧预览；2px 轨迹点与终点框经 `ReferenceProjection.bounds`/`Esp2D.clip`/Host `outline` 绘制（`0x60D8FF`），names/worldEsp/HUD/fixture markers/FrameLog 不变。
- `probe/fabric/build.sh` 加入 `probe/world/Trajectory.java`；离线编译 PASS（`/tmp/fabric-12111-traj-build.log`，1.21.11 缓存 + `/tmp/tmp.A6OW1tl2C4` mapped 基线）；真机验证 2026-12-26 PASS（`evidence/fabric-traj-2026-12-26/summary.md`；雪球近距 `ticks=0` 终点框、切空槽 cleared 无残留；多步飞行轨迹/右键投掷未覆盖）；1.8.9 轨迹模型与 1.21.11 实际物理参数有差异（版本限制）；仅主手；其他版本/模块未接线；P12.3 矩阵结论不变（仍 BLOCKED）。

## 2026-12-26 Fabric 26.3 worldTraj 接线进度（代码完成，真机 PASS）

- 真机验证 2026-12-26 PASS（`evidence/fabric-traj-2026-12-26/summary.md`）：雪球近距命中 `ticks=0` 终点框、切空槽 cleared 无残留、FrameLog 正常；多步飞行轨迹/右键投掷/关闭 `worldTraj=false` 分支未覆盖。

- 扩展 `probe/fabric/26.3/WorldOverlay.java` 与 `probe/fabric/26.3/Host.java`（新增 `fill` 封装，将 26.3 `GuiGraphicsExtractor.fill(x1,y1,x2,y2)` 从 x,y,w,h 转换）：按 `settings.flag("worldTraj", false)` 接入 `probe/world/Trajectory` 纯模型，仅主手 `Items.BOW`/`SNOWBALL`/`EGG`/`ENDER_PEARL` 生效；玩家眼位 `getEyePosition(partial)`（y-0.1）与插值朝向 `getYRot(partial)`/`getXRot(partial)`，1.8.9 初速度箭 3.0/其余 1.5、160 步。
- 26.3 射线使用 `Level.clip(ClipContext)`（`ClipContext.Block.COLLIDER`/`ClipContext.Fluid.NONE`），命中位置/轴取 `BlockHitResult.getLocation()`/`getDirection().getAxis()`；`settings.runtime("worldTraj", active/idle/null)`；日志 `traj preview kind=... axis=... ticks=...` 与 cleared；无投掷物/关闭/射线异常取消旧预览；2px 轨迹点经 `Host.fill`、终点框经 `Host.outline` 与 `ReferenceProjection.bounds`/`Esp2D.clip` 绘制（`0x60D8FF`），names/worldEsp/HUD/fixture markers/FrameLog 不变。
- 离线编译 PASS（`/tmp/fabric-263-traj-build.log`，`bash probe/fabric/build.sh ~/.cache/nocturne-fabric-p00/26.3`）；真机验证 2026-12-26 PASS（`evidence/fabric-traj-2026-12-26/summary.md`；雪球近距 `ticks=0` 终点框、切空槽 cleared 无残留；多步飞行轨迹/右键投掷未覆盖）；1.8.9 轨迹模型与 26.3 实际物理参数有差异（版本限制）；仅主手；其他版本/模块未接线；P12.3 矩阵结论不变（仍 BLOCKED）。

## 2026-12-26 Fabric 1.21.11 worldOre 接线进度（代码完成，真机 PASS）

- 真机验证 2026-12-26 PASS（`evidence/fabric-ore-1.21.11-2026-12-26/summary.md`）：`/setblock ~ ~1 ~3 minecraft:diamond_ore` 后 `marks=4` 并显示 `Diamond Ore` 标签/框；改 `stone` 后 `marks=3` 框消失；`worldOre=false` 日志 cleared；FrameLog 4797 行正常、无异常；自然生成矿物前方可见/过滤/遮挡分支未覆盖。

- 扩展 `probe/fabric/1.21.11/WorldOverlay.java`：按 `settings.flag("worldOre", false)` 接入 `probe/world/VisibleOres`/`OreCatalog` 纯模型；1.21.11 `class_2246` 矿物方块映射 1.8.9 ID：coal `field_10418`=16、iron `field_10212`=15、gold `field_10571`=14、diamond `field_10442`=56、redstone `field_10080`=73（1.21.11 单一 redstone_ore 方块含 lit 状态，`OreCatalog.ore(73/74)` 均返回 REDSTONE）、lapis `field_10090`=21、emerald `field_10013`=129、nether_quartz_ore `field_10213`=153。
- `exposed` 用 6 邻接 `method_26215()` 空气/`method_26218(...).method_1110()` 空碰撞形判定；`rayVisible` 从相机眼位到方块中心调用 `class_1922.method_17742(class_3959)`（`COLLIDER`/`NONE`/`class_3726.method_16194`），以 `class_3965.method_17777()` 对比目标 `class_2338`；射线异常禁用 ore ray、清空 marks 并记录一次日志。半径 8（参考 Forge `updateOres` 默认），每 10 次 render 更新；关闭/世界变化/射线不可用清除 marks，关闭记录 `[Nocturne] world feature ore=false cleared`；`runtime("worldOre", active/null)`；轨迹绘制复用 `ReferenceProjection.bounds`/`Esp2D.clip`/Host `outline`/`centered`（框 `0xFFC857`、标签 `0xFFFFE0A0`），names/worldEsp/worldTraj/HUD/fixture/FrameLog 不变。
- `probe/fabric/build.sh` 加入 `probe/world/VisibleOres.java`、`OreCatalog.java`；离线编译 PASS（`/tmp/fabric-12111-ore-build.log`，`bash probe/fabric/build.sh ~/.cache/nocturne-fabric-p00/1.21.11 /tmp/tmp.A6OW1tl2C4`）；真机验证 2026-12-26 PASS（`evidence/fabric-ore-1.21.11-2026-12-26/summary.md`）；deepslate 矿物变体未映射；其他版本/模块未接线；P12.3 矩阵结论不变（仍 BLOCKED）。

## 2026-12-26 Fabric 26.3 worldOre 接线进度（代码完成，真机 PASS）

- 真机验证 2026-12-26 PASS（`evidence/fabric-ore-26.3-2026-12-26/summary.md`）：`/setblock ~ ~1 ~3 minecraft:diamond_ore` 后 `marks=4` 并显示 `Diamond Ore` 标签/框；改 `stone` 后 `marks=3` 框消失；`worldOre=false` 日志 cleared；FrameLog 5876 行正常、无异常；自然生成矿物前方可见/过滤/遮挡分支未覆盖。

- 扩展 `probe/fabric/26.3/WorldOverlay.java`：按 `settings.flag("worldOre", false)` 接入 `probe/world/VisibleOres`/`OreCatalog` 纯模型；26.3 `Blocks` 常量（含 deepslate 变体）映射 1.8.9 ID：coal=16、iron=15、gold=14、diamond=56、redstone=73（单一 redstone 方块含 lit 状态，`OreCatalog.ore(73/74)` 均 REDSTONE）、lapis=21、emerald=129、nether_quartz_ore=153。
- `exposed` 用 6 邻接 `BlockState.isAir()`/`getCollisionShape(world,pos).isEmpty()` 判定；`rayVisible` 从相机眼位到方块中心调用 `Level.clip(ClipContext)`（`Block.COLLIDER`/`Fluid.NONE`），以 `BlockHitResult.getBlockPos()` 对比目标 `BlockPos`；射线异常禁用 ore ray、清空 marks 并记录一次日志。半径 8，每 10 次 render 更新；关闭/世界变化/射线不可用清除 marks，关闭记录 `[Nocturne] world feature ore=false cleared`；`runtime("worldOre", active/null)`；绘制复用 `ReferenceProjection.bounds`/`Esp2D.clip`/Host `outline`/`centered`（框 `0xFFC857`、标签 `0xFFFFE0A0`），names/worldEsp/worldTraj/HUD/fixture/FrameLog 不变。
- 离线编译 PASS（`/tmp/fabric-263-ore-build.log`，`bash probe/fabric/build.sh ~/.cache/nocturne-fabric-p00/26.3`）；1.21.11 worldOre 真机验证 PASS（`evidence/fabric-ore-1.21.11-2026-12-26/summary.md`）；26.3 worldOre 真机验证 2026-12-26 PASS（`evidence/fabric-ore-26.3-2026-12-26/summary.md`）；其他版本/模块未接线；P12.3 矩阵结论不变（仍 BLOCKED）。

## 2026-12-26 Fabric 26.3 HUD/世界层接线进度（真机 PASS）

- 新增 `probe/fabric/26.3/HudOverlay.java`、`probe/fabric/26.3/WorldOverlay.java`，由 `Host` 在现有 fixture markers/FrameLog 之后调用；仅 `NOCTURNE_STATE` 设置时启用，未设置时保持旧行为。
- HUD 接入 7 组件（Target/ArrayList/Keybinds/Keystrokes/Inventory/Potions/Notifications），复用 `probe/hud/*` 与 `GuiGraphicsExtractor` fill/text；按键使用 `SDLKeyboard`/`SDLMouse`；`names`/`worldEsp` 复用 `ReferenceProjection.bounds`、`Esp2D`、`NameTagStyle` 与 Host `outline`/`centered`，覆盖 living 实体与 fixture ArmorStand，可见性 `game.player.hasLineOfSight`，跳过自身。
- 真机验证 2026-12-26：初测 HUD FAIL（面板放大/重叠），根因 `GuiGraphicsExtractor.fill` 参数为 `x1,y1,x2,y2`，而适配层按 1.21.11 的 `x,y,w,h` 传入；修复 `HudOverlay.fill` 转换为 `x+w,y+h` 后复测 PASS（`evidence/fabric-26.3-2026-12-26/summary-fixed.md`）：7 个 HUD 组件布局正常（Target/Keybinds/Inventory/Potions/Notifications/ArrayList/Keystrokes）、names PASS、FrameLog PASS（2665 行、viewport 416×248）、无崩溃；worldEsp 与 fixture markers 重叠无法独立判定、living 未测。
- 其他功能/版本未接线；Fabric `Settings` 仍通过 `$NOCTURNE_STATE/request` 生效（不读 `gui.conf`）；P12.3 矩阵结论不变（仍 BLOCKED）。

## 2026-12-26 Fabric 1.16.5 worldTraj 接线进度（代码完成，真机 PASS）

- 真机验证 2026-12-26 PASS（`evidence/fabric-traj-2026-12-26/summary.md`）：雪球近距命中 `ticks=0` 终点框、切空槽 cleared 无残留、FrameLog 正常；多步飞行轨迹/右键投掷/关闭 `worldTraj=false` 分支未覆盖。

- 扩展 `probe/fabric/1.16.5/WorldOverlay.java` 与 `probe/fabric/1.16.5/Host.java`（新增 `fill` 封装，调用 `class_332.method_25294(matrices, x, y, x+w, y+h, color)`）：按 `settings.flag("worldTraj", false)` 接入 `probe/world/Trajectory` 纯模型，仅主手 `class_1802.field_8102/8543/8803/8634`（弓/雪球/蛋/末影珍珠，经 `javap` 核对）生效；玩家眼位 `method_5836(partial)`（y-0.1）与插值朝向 `method_5695(partial)`/`method_5705(partial)`，1.8.9 初速度箭 3.0/其余 1.5、160 步。
- 1.16.5 射线使用 `class_1922.method_17742(class_3959)`（`class_3959.class_3960.field_17558` COLLIDER、`class_3959.class_242.field_1348` NONE、玩家上下文），命中位置/轴取 `class_3965.method_17784()`/`method_17780()` 与 `class_2350.method_10166().toString()`；`settings.runtime("worldTraj", active/idle/null)`；日志 `traj preview kind=... axis=... ticks=...` 与 cleared；无投掷物/关闭/射线异常取消旧预览；2px 轨迹点经 `Host.fill`、终点框经 `Host.outline` 与 `ReferenceProjection.bounds`/`Esp2D.clip` 绘制（`0x60D8FF`），names/worldEsp/HUD/fixture markers/FrameLog 不变。
- 离线编译 PASS（`/tmp/fabric-1165-traj-build.log`，`bash probe/fabric/build.sh ~/.cache/nocturne-fabric-p00/1.16.5 /tmp/tmp.Ha347EAySb`）；真机验证 2026-12-26 PASS（`evidence/fabric-traj-2026-12-26/summary.md`：雪球近距 `ticks=0` 终点框、切空槽 cleared 无残留、FrameLog 正常；多步飞行轨迹/右键投掷未覆盖）；1.8.9 轨迹模型与 1.16.5 实际物理参数有差异（版本限制）；仅主手；其他版本/模块未接线；P12.3 矩阵结论不变（仍 BLOCKED）。

## 2026-12-26 Fabric 1.16.5 worldOre 接线进度（代码完成，真机 PASS）

- 真机验证 2026-12-26 PASS（`evidence/fabric-ore-1.16.5-2026-12-26/summary.md`）：`/setblock ~ ~1 ~3 minecraft:diamond_ore` 后 `marks=1` 并显示 `Diamond Ore` 标签/框；改 `stone` 后 `marks=0` 框消失；`worldOre=false` 日志 cleared；FrameLog 4700 行正常、无异常；自然生成矿物可见/过滤/遮挡分支未覆盖。三 Fabric 锚点 HUD/names/worldEsp/worldTraj/worldOre 均已有代码，其中 ore 三端真机 PASS。

- 扩展 `probe/fabric/1.16.5/WorldOverlay.java`：按 `settings.flag("worldOre", false)` 接入 `probe/world/VisibleOres`/`OreCatalog` 纯模型；1.16.5 `class_2246` 矿物方块映射 1.8.9 ID：coal `field_10418`=16、iron `field_10212`=15、gold `field_10571`=14、diamond `field_10442`=56、redstone `field_10080`=73（1.16.5 单一 redstone_ore 方块含 lit 状态，`OreCatalog.ore(73/74)` 均 REDSTONE）、lapis `field_10090`=21、emerald `field_10013`=129、nether_quartz_ore `field_10213`=153；1.16.5 无 deepslate 变体。
- `exposed` 用 6 邻接 `method_26215()` 空气/`method_26218(world,pos).method_1110()` 空碰撞形判定；`rayVisible` 从相机眼位到方块中心调用 `class_1922.method_17742(class_3959)`（`COLLIDER`/`NONE`、玩家上下文），以 `class_3965.method_17777()` 对比目标 `class_2338`；射线异常禁用 ore ray、清空 marks 并记录一次日志。半径 8，每 10 次 render 更新；关闭/世界变化/射线不可用清除 marks，关闭记录 `[Nocturne] world feature ore=false cleared`；`runtime("worldOre", active/null)`；绘制复用 `ReferenceProjection.bounds`/`Esp2D.clip`/Host `outline`/`centered`（框 `0xFFC857`、标签 `0xFFFFE0A0`），names/worldEsp/worldTraj/HUD/fixture/FrameLog 不变。
- 离线编译 PASS（`/tmp/fabric-1165-ore-build.log`，`bash probe/fabric/build.sh ~/.cache/nocturne-fabric-p00/1.16.5 /tmp/tmp.Ha347EAySb`）；1.21.11/26.3/1.16.5 worldOre 真机验证均 PASS（`evidence/fabric-ore-1.21.11-2026-12-26/summary.md`、`evidence/fabric-ore-26.3-2026-12-26/summary.md`、`evidence/fabric-ore-1.16.5-2026-12-26/summary.md`）；其他版本/模块未接线；P12.3 矩阵结论不变（仍 BLOCKED）。

## 2026-12-26 Fabric 1.16.5 HUD/世界层接线进度（HUD 真机 PASS；names/worldEsp 可见绘制未覆盖）

- 新增 `probe/fabric/1.16.5/HudOverlay.java`、`probe/fabric/1.16.5/WorldOverlay.java`，由 `Host` 的 `HudRenderCallback` 在现有 fixture markers/FrameLog 之后调用；仅 `NOCTURNE_STATE` 设置时启用，未设置时保持旧行为。
- HUD 接入 7 组件（Target/ArrayList/Keybinds/Keystrokes/Inventory/Potions/Notifications），复用 `probe/hud/*`、`class_4587` 矩阵、`class_332.method_25294` 填充、`class_327.method_1720` 文本与 `class_1041.method_4486/method_4502` 逻辑 GUI 尺寸；按键使用 GLFW；`names`/`worldEsp` 复用 `ReferenceProjection.bounds`、`Esp2D`、`NameTagStyle` 与 Host `outline`/`centered`，覆盖 living 实体与 fixture ArmorStand，可见性 `game.field_1724.method_6057`，跳过自身。
- 真机验证 2026-12-26（`evidence/fabric-1.16.5-2026-12-26/summary.md`）：7 个 HUD 组件布局正常 PASS；names/worldEsp 代码已编译但该存档无 fixture 盔甲架、summon 命令未送达，可见绘制未覆盖；FrameLog PASS（4464 行、viewport 624×372、targets=0），无崩溃/异常栈。
- 离线编译 PASS（`/tmp/fabric-1165-hud-build.log`）；其他功能/版本未接线；Fabric `Settings` 仍通过 `$NOCTURNE_STATE/request` 生效（不读 `gui.conf`）；P12.3 矩阵结论不变（仍 BLOCKED）。
