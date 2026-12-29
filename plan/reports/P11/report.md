# P11 · 离线玩法行为迁移（BLOCKED，未签）

状态：BLOCKED（仅 11.2 源资产未确认；其余 11.1、11.3、11.4、11.5 已完成本机 Forge 1.8.9 实现与两轮离线验收）。按总计划，源资产无法确认时继续别项，P11 保持 BLOCKED。

## 来源核对

- 本地只读行为来源存在：旧 Nocturne 快照 `50b30594`、`/home/liuyyx/项目/eps-plus`、`/home/liuyyx/项目/Nyx-client`、`/home/liuyyx/项目/NeoRaven26.3`、`/home/liuyyx/项目/neoraven`。未复制上游实现到本仓库。
- 11.2 候选模型文件实测哈希与计划记录逐字节一致：
  - `19kc8kp.bin` = `b0e79df3c7c36b0186346b3645a26549df8ad17812b4f35f513191f6fa559dc5`
  - `21kc11kp.bin` = `1edfcbcf11dd1b5a55422314eb01a3f7918d410cc96223a103500b3607a3f2eb`
- Nyx 与 eps-plus 两份同名文件内容相同，只能证明候选资源一致；没有证据确认用户最终训练的版本或已有分发授权（eps-plus 根目录无 LICENSE 文本）。因此 11.2 只记候选，不能签字，也不把模型二进制纳入本仓库。

## 11.1 行为基准（草稿）

- 已从旧 Nocturne `50b30594`、eps-plus、Nyx 提取 Kill Aura 可观察设置/默认值/启停/暂停/选靶/攻击/ESP 行为，见 [11.1-behavior-spec.md](11.1-behavior-spec.md)；仅行为核对，未复制来源实现。
- 纯模型 `probe/combat/KillAura.java` 已实现设置默认值、目标过滤/优先级、Single/Switch、转角步进、1.8/1.9+ 攻击节奏及 ESP 配置；`probe/combat/KillAuraTest.java` 26 checks 通过（[11.1-tests.log](11.1-tests.log)）。
- Forge 1.8.9 宿主 `probe/forge189/KillAuraOverlay.java` 已接入选靶/攻击/暂停/禁用/世界切换及四种 ESP 模式；两轮默认场景与切换/ESP/过滤/使用物品补充场景见 [11.1/report.md](11.1/report.md)。仍仅覆盖 Forge 1.8.9，未改变 P11 BLOCKED。

## R3 共享 Presenter 接入（2026-12-28，真机 PASS，已提交）

- Forge 1.8.9 产品路径（`settings != null`）的 11.4 Stealer/11.5 InvManager 已接入共享 `StealerBindings`/`InvManagerBindings` + `StealerPresenter`/`InvManagerPresenter` + `InventoryRuntime`/`InventoryTickRunner`；旧 `StealerOverlay`/`InvManagerOverlay` 仅在 `settings == null` legacy/fixture 与 L/M 键路径保留；`InventoryBindings` 仍为 runtime source。共享 `ItemView`/`SlotView` 的 `explicitFlags` 对 Forge 与 Fabric 1.21.1 为 true（严格按显式 gear/food/potion/block，不回退名称），其余 Fabric 12 版本旧构造器默认 false/名称回退。
- 离线验证（`/tmp/nocturne-r3-inv/`）：`StealerTest` 72、`InvManagerTest` 86、`InventoryRuntimeTest` 248、`StealerInvBindingsTest` 64、`StealerInvManagerPresenterTest` 39、`HudPresenterTest` 83、`WorldPresenterTest` 108 及全部 Java 测试、Forge 产品 jar 376816B/sha `2fea1b14ead5037bff8da1d930dde4851bf0ec138bb7cc8e0dfb3733a700250f`、13 Fabric ready、targets validate 103/unittest 13、bash -n、diff-check PASS。真机最终 PASS：`evidence/r3-inv-2026-12-28/{forge,forge-final}/`（`forge-final/summary.md`：Stealer sword `take slot=0 item=sworddiamond` + apple `take slot=0 item=apple`，禁用 stealer 不取物见前轮 `forge/`；InvManager `plan moves=3 clicks=7`/sorted/after 合并/hotbar 不变/`stop reason=disabled`；无 write_rejected/confirm-mismatch/fault/FATAL/render unavailable/frames；1 条 Exception 为测试脚本连续写 request 的 revision 竞态，非产品）。
- 未覆盖项如实保留：Forge Stealer 大箱/末影箱/中文 locale/legacy L/M 路径；InvManager 创造/盔甲/药水/自动穿甲；统一 ModuleRuntime 核心已落地，Host/Probe 接入见 2026-12-29 条目；其他 Fabric 12 版本未迁移 explicitFlags/InventoryRuntime 统一路径。P11 仍因 11.2 未确认源资产/授权而 BLOCKED，P12.3 非 PASS / P15.2 PARTIAL / P15.3 BLOCKED / P14.3 FAIL 不变。

## R3/R4 补充（2026-12-29，已提交）

- **R3 ModuleRuntime 核心/Host 接入**：核心新增 `probe/host/ModuleRuntime.java` + `ModuleRuntimeTest.java`（135 checks，审查 PASS）；Forge 1.8.9 新增 `ForgeModules.java`/`ForgeModulesTest.java`，`Probe` 产品 `settings!=null` 由 ModuleRuntime 统一注册/顺序/生命周期，关闭产品 EventBus 重复路径，legacy/fixture/align/`settings==null` 保留；`Probe.render` 非玩家相机帧走 `renderWorldOnly` 仅渲染 World/NameTag，KillAura/markers 保留 player guard；非 inventory FAILED 模块下一 tick 记录原因并 `recover`，inventory 保持显式恢复；Fabric 1.21.1 `Host` 接入 ModuleRuntime，保留 `InventoryTickRunner`/焦点/顺序/legacy，`InventoryBindings` 补齐 food/potion/gear 显式 flags 并修复 `method_57381` 破坏性消费组件为只读 `method_57826(class_9334.field_50075)`。真机 `evidence/r3-host-forge-2026-12-29/{summary.md,fix/summary.md}`、`evidence/r3-host-1211-2026-12-29/{summary.md,fix/,fix2/summary.md}`（fix2 PASS：Stealer sword+apple、InvManager、HUD、离世重进、无旧路径）；最终 jar Forge 431720B/sha `7297af85824cc438b5452d001d033a32fba12ab9bcbd3ee4c4d4cc79b90b2ec5`、1.21.1 282988B/sha `0448855877a621ccd9fc149961d5a732f4cffb91de2d963164770f3a47face02`；离线 Forge build/probe_only、13 Fabric ready、全部 Java 测试（ForgeModulesTest 7、InventoryBindingsTest 12、ModuleRuntime 135 等）、targets 103/15、bash -n、diff-check、common 17/17 PASS。
- **R3 Forge KillAura 产品路径**：新增 `KillAuraBindings.java` + `KillAuraBindingsTest` 25、`KillAuraPresenterTest` 41；共享 `KillAuraPresenter` 存活条件 `entity.alive && hp > 0`、`Render.esp()` 默认向后兼容；Forge 产品 `settings!=null` 无 fixture/env 走共享 Presenter（CIRCLE/CAPTURE_MARK/FIREFLY，DEOBF 产品降级为框），legacy `settings==null`/fixture/`NOCTURNE_KA_*`/K 键保留；Forge category 含 WATER/AMBIENT。真机 PASS 仅限 `evidence/r3-killaura-2026-12-29/forge/summary.md`（分类/攻击/村民开关/CIRCLE ESP/禁用/离世重进，无旧路径双写；未覆盖额外 ESP 模式真机、玩家/多目标/优先级、离世时开启强制清理、多人端）；Forge 最终 jar `/tmp/nocturne-parallel-final/forge/nocturne-probe.jar` 399292B/sha `704ccf84ec36064e5e5cda98541a80cb63706aab868c1792af7d4f97a7a1ec59`。
- **R4 Fabric 1.16.5/26.3/26.4 接入 R1/R2**：1.16.5/26.3 接入 `NameTagBindings`/`InventoryBindings` 及 Host/Bindings，26.4 Host 复用 26.3 Bindings；共享食物词表补 `potato`/`baked_potato`/`pumpkin_pie`/`beetroot_soup`/`dried_kelp`/`cake`/`beetroot`；`targets.json`/`targets_test.py` 同步 1.16.2-5 与 26.3/26.4 源范围。1.16.5 真机 PASS 见 `evidence/r4-anchors-2026-12-29/1165/summary.md`；26.3 核心 PASS/NameTag 部分 PASS 见 `evidence/r4-anchors-2026-12-29/263/summary.md`；**26.4 真机 PASS（修正重测）**见 `evidence/r4-anchors-2026-12-29/264-fix/summary.md`（Stealer `take diamond_sword` + `take baked_potato`、NameTag 单标签 100/150/off、Host 快照 0→1→2、离世重进无残留；`264/` 首轮部分证据留作历史；未覆盖 InvManager 26.4 完整流程/大箱/末影箱/多人 guard）。`evidence/r3-inv-2026-12-28/forge-edge*` 保留为历史未完成/FAIL 证据（大箱 dirt 行为观察、末影箱/中文未完成/未打开；不计 PASS，随本轮提交保留），`evidence/r3-inv-2026-12-29/forge-ender-zh/summary.md` 后续补齐末影箱/中文标题 PASS。
- **R4 Fabric 1.21.11 接入 R1/R2**：新增 `NameTagBindings`/`InventoryBindings` 并接入 Host/World/Hud/Stealer/InvManager；`explicitFlags=false`（gear 类不全，名称回退），food/potion/block/可识别 gear 已填；targets 1.21.11 增 `nametag`/`inventory` source_groups+extra_sources；真机 `evidence/r4-anchors-2026-12-29/12111/summary.md` PASS（NameTag 单标签 100/150/off、Stealer sword+apple、InvManager moves=3 clicks=7、HUD、离世重进；未覆盖大箱/末影箱/容量满/多人 guard），jar 278514B/sha `24feef979858220e25af478ac5ed90427c4523dc74710a4d655886734f1696db`。
- **R3 Forge Stealer 边界收尾**：`evidence/r3-inv-2026-12-29/forge-ender-zh/summary.md` PASS（英文末影箱 `title=Ender Chest`/禁用不取/take apple、中文 `title=末影箱`/`title=箱子` take；无旧路径/异常）；`forge-edge/`、`forge-edge2/` 历史保留不计 PASS；P12 Stealer 边界 `evidence/p12-stealer-2026-12-29/{1165,12111}/summary.md`：1.16.5/1.21.11 末影箱 PASS（disabled 不取/true 取 apple/空箱 no_eligible），大箱因测试场景两箱未合并为 Large Chest（仅单箱 rows=3）记录 FAIL/未覆盖（不是产品失败），单箱取物正常，无旧双路径/FATAL/bad/render unavailable/frames；未覆盖大箱/中文 locale/容量满/GUI。
- P11 仍因 11.2 未确认源资产/授权而 BLOCKED；P12.3 非 PASS / P15.2 PARTIAL / P15.3 BLOCKED / P14.3 FAIL 不变。

## 未通过项与解除条件

- 11.2 BLOCKED：需要用户确认目标模型是哪一份哈希、对应训练版本和可再分发/使用授权；确认后才实现并验证原模型加载、回放精度、缺失/损坏/不兼容/切换/关闭处理。
- 11.3 Scaffold 已完成 Forge 1.8.9 核心实现与两轮离线场景（见 [11.3/report.md](11.3/report.md)），但未移植 GodBridge/Polar/Elowen/Raven、旋转管理、SafeWalk 等来源扩展能力。
- 11.4 Stealer 已完成 Forge 1.8.9 核心实现与两轮离线场景（见 [11.4/report.md](11.4/report.md)），覆盖空箱、部分物品筛选、满背包、不可容纳剩余、操作中关界面；未实现 Instant、类别开关、carried 检查等来源扩展能力。
- 11.5 InvManager 已完成 Forge 1.8.9 主背包分类整理与两轮离线场景（见 [11.5/report.md](11.5/report.md)），覆盖乱序、重复合并、满格、受保护热键栏、连续整理两次、与 Stealer 同时开启及关闭界面立即停止；未实现自动穿甲、热键栏供应切换、丢弃清理等来源扩展能力。
- P11 阶段仍因 11.2 未确认源资产/授权而未签，后续需在资产确认后完成 11.2 并复核 11.1–11.5。

解锁最小条件：确认 11.2 资产来源与授权（或明确决定只保留阻塞状态）后，再按计划逐项完成 11.1–11.5 并复核；在此之前不将 P11 记为 PASS。
