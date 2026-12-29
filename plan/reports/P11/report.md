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
- 未覆盖项如实保留：Forge Stealer 大箱/末影箱/中文 locale/legacy L/M 路径；InvManager 创造/盔甲/药水/自动穿甲；统一运行时调度器仍缺；其他 Fabric 12 版本未迁移 explicitFlags/InventoryRuntime 统一路径。P11 仍因 11.2 未确认源资产/授权而 BLOCKED，P12.3 非 PASS / P15.2 PARTIAL / P15.3 BLOCKED / P14.3 FAIL 不变。

## 未通过项与解除条件

- 11.2 BLOCKED：需要用户确认目标模型是哪一份哈希、对应训练版本和可再分发/使用授权；确认后才实现并验证原模型加载、回放精度、缺失/损坏/不兼容/切换/关闭处理。
- 11.3 Scaffold 已完成 Forge 1.8.9 核心实现与两轮离线场景（见 [11.3/report.md](11.3/report.md)），但未移植 GodBridge/Polar/Elowen/Raven、旋转管理、SafeWalk 等来源扩展能力。
- 11.4 Stealer 已完成 Forge 1.8.9 核心实现与两轮离线场景（见 [11.4/report.md](11.4/report.md)），覆盖空箱、部分物品筛选、满背包、不可容纳剩余、操作中关界面；未实现 Instant、类别开关、carried 检查等来源扩展能力。
- 11.5 InvManager 已完成 Forge 1.8.9 主背包分类整理与两轮离线场景（见 [11.5/report.md](11.5/report.md)），覆盖乱序、重复合并、满格、受保护热键栏、连续整理两次、与 Stealer 同时开启及关闭界面立即停止；未实现自动穿甲、热键栏供应切换、丢弃清理等来源扩展能力。
- P11 阶段仍因 11.2 未确认源资产/授权而未签，后续需在资产确认后完成 11.2 并复核 11.1–11.5。

解锁最小条件：确认 11.2 资产来源与授权（或明确决定只保留阻塞状态）后，再按计划逐项完成 11.1–11.5 并复核；在此之前不将 P11 记为 PASS。
