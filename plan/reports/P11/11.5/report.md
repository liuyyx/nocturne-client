# P11.5 InvManager · Forge 1.8.9 离线两轮

## R2 共享物品栏运行时接入（2026-12-27，已提交）

- 纯模型 `InvManager.java` 未改业务规则；Forge 1.8.9 与 Fabric 1.21.1 的产品路径接入共享 `InventoryRuntime`/`InventoryTickRunner`：窗口 generation、单一写入权（Stealer 优先）、`Move.expected`/多 click 精确最终状态确认、合法前缀 WAIT、超时/非法立即失败清 plan、HUD 确认快照、模块故障隔离（FAULT 显式 `module-failed`，仅显式 recover 或新窗口/世界恢复；GUI 显示“模块失败，请重新打开窗口或重进世界重试”）。
- 真机已 PASS：`evidence/r2-inventory-fix-2026-12-27/`、`evidence/r2-inventory-final-2026-12-27/`、`evidence/r2-inventory-final2-2026-12-27/` 中 Forge 1.8.9 与 Fabric 1.21.1 的 InvManager 排序（`plan moves=3 clicks=7`、热键栏不变、HUD 确认快照 `5 | 20 3 5`）、Forge 快速关闭 `moves=0` 无写入、关闭 disabled 无后续写入，final2 双宿主 PASS 且无 confirm-mismatch；首轮差异见 `evidence/r2-inventory-1211-2026-12-27/`、`evidence/r2-inventory-forge-2026-12-27/`。
- 未覆盖/缺失：A→B 双箱快速切换、计划执行中手动改槽、故障 GUI 状态真机（无 fault UI 真机）；其余 Fabric 版本未接入 R2。

日期：2026-12-21
范围：Linux Niri 隔离桌面、Forge 1.8.9（11.15.1.2318）、Java 8、离线单人世界，自建箱子测试位与可恢复测试背包；两轮同时注册 Stealer 与 InvManager 验证组合行为。

## 实现

- 纯模型：`probe/player/InvManager.java`，测试 `probe/player/InvManagerTest.java`（86 checks，见 [11.5-tests.log](../11.5-tests.log)）。
- 宿主：`probe/forge189/InvManagerOverlay.java`，由 `Probe.java` 在 `NOCTURNE_INVMANAGER=1` 时注册；`M` 键可切换启停（界面外）。
- 宿主行为：只在 `GuiInventory` 打开的玩家背包界面工作；读取 36 格 `mainInventory`；受保护热键栏 `0..8` 与盔甲栏不触碰；只整理主背包 `9..35`；同一物品键重复堆合并、按装备/食物/方块/药水/其他分类排序；每个原子移动组（2/3 次 `PlayerControllerMP.func_78753_a(windowId, slot, 0, 0, player)` 点击）在同一个客户端 tick 内完成，组间固定 95 ms；关闭界面立即 `screen_closed` 停止且不残留 carried 物品；已整理后记录 `clean` 不再动作。
- 纯模型默认配置按 eps/Nyx 基线：`Min Delay=95`、`Max Delay=135`、`Protected Slots=9`；完整规则与差异见 [11.5-behavior-spec.md](../11.5-behavior-spec.md)。

## 两轮固定场景

两轮独立启动、独立存档副本；每轮从生存模式、平台 `x=296..302, z=296..301, y=129` 开始，同时启用 `NOCTURNE_STEALER=1 NOCTURNE_INVMANAGER=1`。两轮关键结果一致（组合关闭位置因时序分别为 5/4 个移动组，均满足关闭后停止与总量守恒）。

| 场景 | 第一轮 | 第二轮 |
|---|---|---|
| 乱序/重复/受保护 | `invCount=138`；`plan moves=7 clicks=17`；执行 7 组后 `clean invCount=138`；热键栏 0..2 与 before 相同；主背包 `bow,bow,apple32,stone32,arrow32,stick16`；[01-sorted.png](r1/01-sorted.png) | 同样 `moves=7 clicks=17`、`clean 138`、受保护位不变、排序一致；[01-sorted.png](r2/01-sorted.png) |
| 已整理第二次 | 重新打开 `invCount=138`；无 `move`，直接 `clean`；[02-second-clean.png](r1/02-second-clean.png) | 同样 `clean` 且 `moves=0`；[02-second-clean.png](r2/02-second-clean.png) |
| 满格 | 36 格全满；`invCount=36`；`plan moves=9 clicks=27`；9 组交换后 `clean 36`；热键栏 9 弓不变；主背包 9 药水→9 船→9 矿车；[03-full-sorted.png](r1/03-full-sorted.png) | 同样 `moves=9 clicks=27`、`clean 36`、全满且排序一致；[03-full-sorted.png](r2/03-full-sorted.png) |
| 与 Stealer 组合/取物隔离 | 箱子 `apple16`+`bow1`，`stealer open chestCount=17 invCount=145`，取 `slot0 apple`，`close chestCount=1 invCount=161`；箱子期间无 `invmanager plan/move` | 同样取 `apple`、`145→161`、箱子期间无 InvManager 动作 |
| 关闭背包中停止/恢复 | 打开背包 `invCount=161`，`plan moves=7 clicks=16`；执行 5 组后按 E：`stop reason=screen_closed moves=5`，无后续移动；重新打开仍 `invCount=161`，`plan moves=2 clicks=5` 完成排序并 `clean 161`；[04-closed-during.png](r1/04-closed-during.png)、[05-combined-sorted.png](r1/05-combined-sorted.png) | 执行 4 组后按 E：`stop moves=4`；重新打开仍 `invCount=161`，`plan moves=3 clicks=8` 完成并 `clean 161`；[04-closed-during.png](r2/04-closed-during.png)、[05-combined-sorted.png](r2/05-combined-sorted.png) |

## 差异与限制

- 覆盖乱序、重复合并、满格、受保护栏位、已整理二次、与 Stealer 同时开启及关闭界面立即停止；未实现自动穿甲、热键栏供应切换、丢弃清理、offhand、耐久/附魔评分等来源扩展。
- 受保护栏位固定为热键栏 0..8 与盔甲栏；物品分类按 1.8.9 非本地化名与伤害值归一化。
- 仅 Forge 1.8.9；未覆盖其他版本/加载器与公共服务器。

## R3 Forge 产品路径共享 Presenter（2026-12-28，真机 PASS，已提交）

- Forge 1.8.9 `settings != null` 产品路径改由 `InvManagerBindings` + 共享 `InvManagerPresenter` 经 `InventoryRuntime`/`InventoryTickRunner` 驱动，Probe RuntimeBridge 包装 generation/pendingConfirmation/submit(含 `Move.expected`)/reportModuleToken 并注册 `resetAfterFault`；`settings == null` legacy 保留旧 `InvManagerOverlay`/M 键；产品路径不再实例化/驱动旧 Overlay。Bindings 映射 menu `36..44` ↔ 逻辑 `0..8`，expected 槽位快照与确认一致。
- `InvManagerCapabilities.SlotView` 增加 `explicitFlags`：旧构造器默认 false；Forge 与 Fabric 1.21.1 传 true，严格按 `gearKind != other -> 0; foodItem -> 1; blockItem -> 2; potionItem -> 3; else 4`，不回退名称；其余 Fabric 12 版本旧构造器名称回退。
- 2026-12-29 收尾（本轮提交）：Fabric 1.21.1 `InventoryBindings` 补齐 food/potion/gear 显式 flags 并修复 `method_57381` 破坏性消费组件为只读 `method_57826(class_9334.field_50075)`；`InventoryBindingsTest` 12 checks，`r3-host-1211-2026-12-29/fix2` PASS（InvManager moves=3 clicks=7/sorted/热键栏不变、HUD/离世重进无回归）；R4 Fabric 1.21.11 接入 `NameTagBindings`/`InventoryBindings`（`explicitFlags=false` 名称回退）并 `r4-anchors-2026-12-29/12111` PASS（InvManager 3/7、HUD）；Forge/Fabric 1.21.1 统一 ModuleRuntime Host 接入见主报告 2026-12-29 条目。
- 验证（`/tmp/nocturne-r3-inv/`）：InvManagerTest 86、StealerInvBindings 64、StealerInvManagerPresenter 39、InventoryRuntime 248 及全部 Java 测试、Forge jar 376816B/sha `2fea1b14ead5037bff8da1d930dde4851bf0ec138bb7cc8e0dfb3733a700250f`、13 Fabric ready、targets 103/13、bash -n、diff-check PASS；真机最终 PASS：`evidence/r3-inv-2026-12-28/{forge,forge-final}/`（`forge-final/summary.md`：同 jar 376816B/sha `2fea1b14…`，InvManager `plan moves=3 clicks=7`/sorted/after 合并/hotbar 不变/`stop reason=disabled`；无 write_rejected/confirm-mismatch/fault/FATAL/render unavailable/frames；1 条 Exception 为测试脚本连续写 request 的 revision 竞态，非产品）。未覆盖项如实保留：Forge Stealer 大箱/末影箱/中文 locale/legacy L/M 路径；InvManager 创造/盔甲/药水/自动穿甲；统一 ModuleRuntime 已接入 Host/Probe（见 2026-12-29 条目）；其他 Fabric 12 版本未迁移 explicitFlags/InventoryRuntime 统一路径。P12.3 仍非 PASS。

## R4 Fabric 1.16.5/26.3/26.4 InvManager 接入（2026-12-29，真机 PASS，已提交）

- 1.16.5/26.3 接入共享 `InvManagerBindings` + `InventoryRuntime`（经 Host 产品路径），26.4 Host 复用 26.3 Bindings；`targets.json` 为 1.16.2-5 与 26.3/26.4 增加 `nametag`/`inventory` source_groups+extra_sources（别名 bindings_dir 1.16.5/26.3，无重复缺失）。
- 1.16.5 真机 PASS（`evidence/r4-anchors-2026-12-29/1165/summary.md`）：生存背包 `plan moves=3 clicks=7`、sorted/after 合并、hotbar 不变、`stop reason=disabled`、HUD 快照 `5 | 20 3 5`、离世重进保留；同轮 NameTag/Stealer/HUD 通过。26.3 核心 PASS（`evidence/r4-anchors-2026-12-29/263/summary.md`）：同样 `moves=3 clicks=7`/合并/hotbar 不变/disabled/离世重进 HUD 保留；未覆盖见 summary。**26.4 真机 PASS（修正重测）**见 `evidence/r4-anchors-2026-12-29/264-fix/summary.md`（Stealer diamond_sword + baked_potato、NameTag 100/150/off、Host 快照 0→1→2、离世重进无残留）；`264/` 首轮证据留作历史；26.4 未覆盖 InvManager 完整流程/大箱/末影箱/多人 guard（264-fix 本轮未复测 InvManager）。
