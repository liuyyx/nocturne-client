# P11.4 Stealer · Forge 1.8.9 离线两轮

日期：2026-12-21
范围：Linux Niri 隔离桌面、Forge 1.8.9（11.15.1.2318）、Java 8、离线单人世界，自建箱子测试位与可恢复测试背包。

## 实现

- 纯模型：`probe/player/Stealer.java`，测试 `probe/player/StealerTest.java`（当前 53 checks；初始 40 checks 见 [11.4-tests.log](../11.4-tests.log)）。
- 宿主：`probe/forge189/StealerOverlay.java`，由 `Probe.java` 在 `NOCTURNE_STEALER=1` 时注册；`L` 键可切换启停（界面外）。
- 宿主行为：只在打开的 `GuiChest` 中工作；读取 3/6 行箱子标题与槽位；按纯模型筛选有用物品、比较装备档位、检查 36 格主背包容量；通过 `PlayerControllerMP.func_78753_a(windowId, slot, 0, 1, player)` 每次移动一个槽位；每次 take 固定 110 ms 间隔；无可拿项 100 ms 后调用 `EntityPlayerSP.func_71053_j` 自动关闭；界面消失/按 Esc 立即记录 `screen_closed` 并停止。
- 纯模型默认配置按 eps/Nyx 主基线：`Min Delay=110`、`Max Delay=140`、`Close Delay=100`、`Auto Close=true`、`Pick Ender Chest=false`、`Useful Loot Only=true`；完整筛选规则与差异见 [11.4-behavior-spec.md](../11.4-behavior-spec.md)。

## 两轮固定场景

两轮独立启动、独立存档副本；每轮从生存模式、平台 `x=296..302, z=296..301, y=129`、箱子 `(300,130,301)`、玩家 `(300.5,130,299.5)`、yaw 0/pitch 29 开始。两轮结果逐项一致。

| 场景 | 第一轮 | 第二轮 |
|---|---|---|
| 空箱 | [game.log](r1/game.log)、[01-empty.png](r1/01-empty.png)；`open chestCount=0 invCount=0` → `close reason=no_eligible chestCount=0 invCount=0`，无 take | [game.log](r2/game.log)、[01-empty.png](r2/01-empty.png)；同样无 take 自动关闭 |
| 部分物品/筛选 | 箱子 `bow`、`stick`、`apple`、`stone×16`；`open chestCount=19 invCount=0`；取 `slot0 bow`、`slot2 apple`、`slot3 stone`，未取 `slot1 stick`；`close chestCount=1 invCount=18`；`chest-after slot=1 stick`；[02-partial.png](r1/02-partial.png) | 同样 3 次 take、跳过 `stick`、`1/18` 自动关闭；[02-partial.png](r2/02-partial.png) |
| 满背包 | 36 格 `bow`（`invCount=36`），箱子 `bow`；无 take；`close chestCount=1 invCount=36`；`chest-after slot=0 bow`；[03-full.png](r1/03-full.png) | 同样无 take、`1/36` 不变；[03-full.png](r2/03-full.png) |
| 不可容纳 | 35 格 `bow` + `stone×63`（`invCount=98`），箱子 `stone×64`；取 `slot0 stone count=64`（仅移动 1）；`close chestCount=63 invCount=99`；`chest-after slot=0 stone count=63`；总数 162 守恒；[04-uncontainable.png](r1/04-uncontainable.png) | 同样移动 1、`63/99`、`chest-after stone 63`；[04-uncontainable.png](r2/04-uncontainable.png) |
| 操作中关界面 | 9 格 `apple×16`（`chestCount=144`）；首个 take 触发 Esc，关闭前共 4 次 take；`stop reason=screen_closed chestCount=80 invCount=64`；关闭后无 take；`chest-after` 为 slot4..8 各 16，和 80；总数 144 守恒；[05-closed-during.png](r1/05-closed-during.png) | 同样首个 take 触发 Esc、关闭前 4 次 take，`stop chestCount=80 invCount=64`，无关闭后 take；[05-closed-during.png](r2/05-closed-during.png) |

## 差异与限制

- 覆盖空箱、部分物品筛选、满背包、不可容纳剩余、操作中关界面五类场景；未实现来源的 `Instant`、类别开关、`Useful Loot Only` 运行时切换、末影箱开关 UI、carried 物品检查与容器同步校验。
- 装备比较按材质档位（4/3/2/1），未精算耐久/附魔/保护；箱子格按槽位升序确定性选择，未复刻随机洗牌。
- 仅 Forge 1.8.9；未覆盖其他版本/加载器与公共服务器。

## 2026-12-27 Stealer 本地化标题修复（Forge 中文真机 PASS；Fabric 26.3 zh_cn 环境缺资产，英文回退 PASS）

- 问题：原仅按 `getTitle().getString()` 本地化显示名匹配英文 `Chest`/`Large Chest`/`Ender Chest`，中文客户端会判 `not_chest`。
- 修复：Fabric 保留 `StealerCapabilities.ContainerView.titleKey()` 与 key 优先 `Stealer.acceptsTitle(key,title,rows,pick)`（11 个 `StealerBindings` 提取翻译键：1.14.4/1.15.2 `Screen.getTitle()`→`class_2588.method_11022()`；1.16.5/1.18.1 `method_25440()` 判 `class_2588`；1.19.2–1.21.11 `method_10851()` contents 判 `class_2588`；26.3/26.4 `Component.getContents() instanceof TranslatableContents`→`getKey()`；1.21.2 复用 1.21.1）。Forge 1.8.9 最终修复：`StealerOverlay` 优先 `IInventory.getName()`（`func_70005_c_`）匹配 `container.*`，再以 `StatCollector.translateToLocal`（`func_74838_a`）取当前语言 `container.chest`/`container.chestDouble`/`container.enderchest` 标准标题与屏幕 title 匹配，自定义名不等于标准标题拒绝，本地化不可用时英文兜底；`Stealer.keyForLocalizedTitle`/本地化 `acceptsTitle` 重载，保留 `ChatComponentTranslation.func_150268_i` 兜底；日志含 `title`/`key`；共享层无 MC 依赖。失败历史证据保留 `evidence/forge189-stealer-locale-2026-12-27/`、`evidence/forge189-stealer-locale-fix-2026-12-27/`。
- 验证：`StealerTest` 72 checks；Java 8 probe 编译、SettingsTest、HudTest 130、WorldFeaturesTest 129、InvManager 86、13 Fabric build、`common.sha256` 17/17 PASS（日志 `/tmp/nocturne-stealer-locale-fix2/`）；Forge 中文真机 PASS（`evidence/forge189-stealer-locale-fix2-2026-12-27/`：普通箱 `title=箱子 key=container.chest` take apple/close；大箱 `rows=6 title=大型箱子 key=container.chestDouble` take；末影箱 `key=container.enderchest` take；`not_chest` 0、无异常）；Fabric 26.3 `zh_cn` 资产缺失（translations 加载失败，界面回退英文），英文回退 PASS（`evidence/phase1-263-stealer-locale-2026-12-27/`：普通/大/末影箱英文标题 take/close，`not_chest` 0）。
- 未覆盖/限制：自定义名真机、GUI 改 stealer、其他物品、其他语言、其余 Fabric 中文未覆盖；Fabric 26.3 中文资产缺失属环境限制；P12.3/P15.2 仍非 PASS。

## 2026-12-27 Fabric 26.3 Stealer 多物品/部分容量/末影箱多物品（真机 PASS）

- 证据 `evidence/phase1-263-stealer-multi-2026-12-27/`（未启动 GUI，游戏直连 state/request；test agent 验证）：
- 单箱多物品/部分堆叠/部分容量 PASS：箱 98 件、背包 2208 件（1 空位）；取 sword×1、dirt×64（仅 32 补满 dirt×32，余 32 留箱槽），无空间后 `close no_eligible`；`98+2208=2306`、`65+2241=2306` 守恒，无复制/丢失。
- 末影箱多物品/部分容量 PASS：背包 35 格 dirt×64 + 1 空位（2240），末影箱 98 件；仅取 sword×1，余物保留，`close no_eligible`；`98+2240=2338`、`97+2241=2338` 守恒。
- 未覆盖/限制：末影箱场景未验证部分堆叠合并（单箱已验证）；仅单次样本、未测多空位/更多物品类型/空箱重开；中文客户端 Forge PASS，Fabric 26.3 zh_cn 环境缺资产（英文回退 PASS）；P12.3/P15.2 仍非 PASS。

## R3 Forge 产品路径共享 Presenter（2026-12-28，真机 PASS，已提交）

- Forge 1.8.9 `settings != null` 产品路径改由 `StealerBindings` + 共享 `StealerPresenter` 经 `InventoryRuntime`/`InventoryTickRunner` 驱动，Probe RuntimeBridge 包装 generation/pendingConfirmation/submit/reportModuleToken 并注册 `resetAfterFault`；`settings == null` legacy 保留旧 `StealerOverlay`/L 键；产品路径不再实例化/驱动旧 Overlay。Bindings 适配 Forge raw item 归一/别名、`key=`/标题键、显式 gear/food/potion flags、损坏值 room key。
- `StealerCapabilities.ItemView` 增加 `explicitFlags`：旧构造器默认 false；Forge 与 Fabric 1.21.1 传 true，显式 `gearKind=other` 不回退名称，`useful` 按显式 flags；其余 Fabric 12 版本旧构造器名称回退。
- 验证（`/tmp/nocturne-r3-inv/`）：StealerTest 72、StealerInvBindings 64、StealerInvManagerPresenter 39、InventoryRuntime 248 及全部 Java 测试、Forge jar 376816B/sha `2fea1b14ead5037bff8da1d930dde4851bf0ec138bb7cc8e0dfb3733a700250f`、13 Fabric ready、targets 103/13、bash -n、diff-check PASS；真机最终 PASS：`evidence/r3-inv-2026-12-28/{forge,forge-final}/`（`forge-final/summary.md`：同 jar 376816B/sha `2fea1b14…`，Stealer `take slot=0 item=sworddiamond` + `take slot=0 item=apple`，禁用 stealer 不取物见前轮 `forge/`；无 write_rejected/confirm-mismatch/fault/FATAL/render unavailable/frames；1 条 Exception 为测试脚本连续写 request 的 revision 竞态，非产品）。未覆盖项如实保留：Forge Stealer 大箱/末影箱/中文 locale/legacy L/M 路径；InvManager 创造/盔甲/药水/自动穿甲；统一 ModuleRuntime 已接入 Host/Probe（见 2026-12-29 条目）；其他 Fabric 12 版本未迁移 explicitFlags/InventoryRuntime 统一路径。P12.3 仍非 PASS。

## R4 Fabric 1.16.5/26.3/26.4 Stealer 接入（2026-12-29，真机 PASS，已提交）

- 1.16.5/26.3 新增 `NameTagBindings`/`InventoryBindings` 并改造 Host/StealerBindings，产品路径走共享 `StealerPresenter` + `InventoryRuntime`；26.4 Host 复用 26.3 Bindings；共享食物词表补齐 `potato`/`baked_potato`/`pumpkin_pie`/`beetroot_soup`/`dried_kelp`/`cake`/`beetroot`，供显式食物分类。
- 1.16.5 真机 PASS（`evidence/r4-anchors-2026-12-29/1165/summary.md`）：Chest 中 diamond_sword slot0 take/close，背包 2→3，HUD 确认快照；NameTag/InvManager/离世重进同轮 PASS；缓存缺 `fabric-api.jar` 用等价手动启动，`run.sh` 未改。26.3 核心 PASS（`evidence/r4-anchors-2026-12-29/263/summary.md`）：Chest 四件 diamond_sword/apple/baked_potato/potato 全部 take/close，食物分类生效；未覆盖见 summary。**26.4 真机 PASS（修正重测）**见 `evidence/r4-anchors-2026-12-29/264-fix/summary.md`：Stealer `take diamond_sword` + `take baked_potato`、NameTag 单标签 100/150/off、Host 快照 0→1→2、离世重进无残留；`264/` 首轮部分证据留作历史；未覆盖 InvManager 26.4 完整流程/大箱/末影箱/多人 guard。
- 历史证据与收尾（2026-12-29，本轮提交）：`evidence/r3-inv-2026-12-28/forge-edge/`（大箱 rows=6 PASS 但 dirt×64 被取、末影箱/中文未完成）与 `forge-edge2/`（中文菜单确认、末影箱未打开）保留但不计 PASS，随本轮提交保留；`evidence/r3-inv-2026-12-29/forge-ender-zh/summary.md` PASS（英文末影箱 `title=Ender Chest`/禁用不取/take apple、中文 `title=末影箱`/`title=箱子` take，无旧路径/异常）；Fabric 1.21.1 `InventoryBindings` 补 food/potion/gear 显式 flags 并修复 `method_57381` 为只读 `method_57826(class_9334.field_50075)`，`InventoryBindingsTest` 12 checks，`r3-host-1211-2026-12-29/fix2` PASS（Stealer sword+apple/InvManager/HUD/离世重进）；R4 Fabric 1.21.11 `NameTagBindings`/`InventoryBindings` 以 `explicitFlags=false` 名称回退接入且 `r4-anchors-2026-12-29/12111` PASS。统一 ModuleRuntime 已接入 Forge 1.8.9/Fabric 1.21.1 Host（本轮提交），未覆盖项仍为 legacy L/M、大箱/末影箱变体/其他食物等。
- P12 Stealer 边界补测（2026-12-29，部分 PASS）：`evidence/p12-stealer-2026-12-29/{1165,12111}/summary.md`：1.16.5/1.21.11 末影箱 PASS（disabled 不取/true 取 apple/空箱 no_eligible），大箱因测试场景两箱未合并为 Large Chest（仅单箱 rows=3）记录 FAIL/未覆盖（不是产品失败），单箱取物正常；无旧双路径/FATAL/bad/render unavailable/frames；未覆盖大箱/中文 locale/容量满/GUI。
