# P11.1 Kill Aura · Forge 1.8.9 离线两轮与补充场景

日期：2026-12-21
范围：Linux Niri 隔离桌面、Forge 1.8.9（11.15.1.2318）、Java 8、离线单人世界。仅自有测试世界与测试实体，未连接公共服务器。

## 实现与入口

- 纯模型：`probe/combat/KillAura.java`，测试 `probe/combat/KillAuraTest.java`（26 checks，见 [11.1-tests.log](../11.1-tests.log)）。
- 宿主适配：`probe/forge189/KillAuraOverlay.java`；由 `Probe.java` 在 `NOCTURNE_KILLAURA=1` 时注册，并复用 `Probe.render` 的投影/矩阵上下文绘制 ESP。
- 配置环境变量：`NOCTURNE_KA_DEBUG`、`NOCTURNE_KA_SEARCH`、`NOCTURNE_KA_AIM`、`NOCTURNE_KA_CPS`、`NOCTURNE_KA_TARGET`、`NOCTURNE_KA_SWITCH_MS`、`NOCTURNE_KA_PRIORITY`、`NOCTURNE_KA_MOBS` 等目标开关、`NOCTURNE_KA_ESP`、`NOCTURNE_KA_ESP_MODE`（`CAPTURE_MARK`/`CIRCLE`/`FIREFLY`/`DEOBF`）、`NOCTURNE_KA_ESP_SIZE`、`NOCTURNE_KA_CIRCLE`、`NOCTURNE_KA_DEOBF_*`、`NOCTURNE_KA_ESP_MAIN/SECOND`。
- 运行脚本：`probe/forge189/run.sh` 支持 `TEST_SAVE2` 第二存档与 `NOCTURNE_SOFTWARE_GL=1`；本次两轮使用默认 `prime-run` 硬件渲染，通过隔离桌面持续截图推进帧。

## 两轮固定场景

两轮使用独立副本世界，分别启动新进程；从相同初始状态执行 `/gamemode 1`、`/fill 4 129 8 16 129 26 stone`、`/tp 10.5 130 10.5 0 0`、关闭刷怪/昼夜、`/time set 18000`、`/weather clear`。

| 场景 | 第一轮（默认配置，Search 4） | 第二轮（Search 6，保持击退后的活跃目标） |
|---|---|---|
| 空世界 | [game.log](r1/game.log)、[01-empty.png](r1/01-empty.png)；无 target/attack 日志 | [game.log](r2/game.log)、[01-empty.png](r2/01-empty.png)；无 target/attack 日志 |
| 单个假人 | 目标 `id=301`，攻击并伤害 20→18.16；[02-single.png](r1/02-single.png) | 目标 `id=270`，`candidates=1`，攻击/伤害；[02-single.png](r2/02-single.png) 检出 ESP 像素 |
| 多个目标 | 第二只生成后目标 `id=307`；[07-multiple.png](r1/07-multiple.png) | 在独立平台生成两只，`id=295`、`candidates=2`；[07-multiple.png](r2/07-multiple.png) 检出 ESP 像素 |
| 暂停 | 聊天界面 `state=paused:screen`，之后无攻击；恢复 `state=active`；[03-paused.png](r1/03-paused.png)、[04-resumed.png](r1/04-resumed.png) | 目标活跃时开聊天：先清目标，`state=paused:screen` 期间无攻击；[03-paused.png](r2/03-paused.png)、[04-resumed.png](r2/04-resumed.png) |
| 禁用 | `enabled=false` → `state=disabled`，之后无攻击；再启用恢复；[05-disabled.png](r1/05-disabled.png)、[06-reenabled.png](r1/06-reenabled.png) | 活跃目标 `id=270` 在 `enabled=false` 前记录 `target cleared id=270`；再启用恢复；[05-disabled.png](r2/05-disabled.png)、[06-reenabled.png](r2/06-reenabled.png) |
| 退出世界 | 暂停菜单保存退出 → `world changed` → `state=idle`；[08-pause-menu.png](r1/08-pause-menu.png)、[09-title.png](r1/09-title.png) | 同上；[08-pause-menu.png](r2/08-pause-menu.png)、[09-title.png](r2/09-title.png) |
| 切换世界 | 进入 `Reference2` 后 `world changed` 且无旧目标，再生成新目标 `id=645`；[10-world2-empty.png](r1/10-world2-empty.png)、[11-world2-target.png](r1/11-world2-target.png) | 进入 `Reference2` 无旧目标；初始化后生成目标 `id=600`；[10-world2-empty.png](r2/10-world2-empty.png)、[11-world2-target.png](r2/11-world2-target.png) |
| 最终退出 | 再次保存退出 → `state=idle`；[12-final-title.png](r1/12-final-title.png) | 同左；[12-final-title.png](r2/12-final-title.png) |

说明：僵尸击退会把目标推出默认 Search 4；第一轮因此常在截图前丢失目标，但攻击/伤害/清空与恢复日志完整。第二轮使用 Search 6 让目标在击退后仍留在候选集，专门验证活跃目标上的暂停与禁用清理。`Esp2D.clip` 会拒绝近镜头整屏框，故极近目标（如第二轮世界二 0.2 格）不显示 ESP 框，但目标选择与攻击仍正常。

## 补充场景

| 场景 | 环境/输入 | 结果与证据 |
|---|---|---|
| 目标切换 + CaptureMark | `NOCTURNE_KA_TARGET=SWITCH NOCTURNE_KA_SWITCH_MS=300 NOCTURNE_KA_CPS=1 NOCTURNE_KA_ESP_MODE=CAPTURE_MARK`，两只僵尸 | 日志交替记录目标 `id=82/84`，`candidates=2`；[game.log](capturemark-switch/game.log)、[capturemark.png](capturemark-switch/capturemark.png)（检出粉色谱线） |
| Firefly ESP | `NOCTURNE_KA_ESP_MODE=FIREFLY NOCTURNE_KA_CPS=1`，单目标 | [game.log](firefly/game.log)、[firefly.png](firefly/firefly.png)（检出粉色谱线） |
| Deobf ESP | `NOCTURNE_KA_ESP_MODE=DEOBF NOCTURNE_KA_CPS=1`，单目标；攻击后禁用再恢复，退出世界 | 命中记录 `deobf mark id=82`；旧效果超时 `deobf clear id=39`；禁用后截图无粉色谱线；[game.log](deobf/game.log)、[deobf.png](deobf/deobf.png)、[deobf-disabled.png](deobf/deobf-disabled.png) |
| ESP 关闭 + 类别过滤 | `NOCTURNE_KA_ESP=0 NOCTURNE_KA_MOBS=0 NOCTURNE_KA_ANIMALS=1`，先僵尸后牛 | 只选到 `category=ANIMAL health=10.0`（牛），`esp=OFF`；截图无粉色谱线；[game.log](espoff-filter/game.log)、[espoff-filter.png](espoff-filter/espoff-filter.png) |
| Pause On Eat 近似（使用物品） | 生存模式给予弓+箭，跨帧按住右键；默认 `pauseOnEat=true` | `state=paused:use` 期间无攻击，释放后 `state=active`；[game.log](pause-use/game.log)、[before-use.png](pause-use/before-use.png)、[paused-use.png](pause-use/paused-use.png) |

## 差异与限制

- 仅接入 Forge 1.8.9；Fabric 1.21.11/26.3、1.16.5 与其他加载器未接入 P11.1 宿主。
- `1.9+` 攻击蓄力仅在纯模型测试中验证；1.8.9 宿主固定传入攻击强度 1.0。
- `Pause On Eat` 按旧 Nocturne 的“正在使用任意物品”近似（`isUsingItem`），不是只判定食物；`Pause On Scaffold` 因 Scaffold 模块尚未实现而保持配置字段。
- 失焦、死亡、旁观、载具暂停分支已实现但本轮未逐项真机注入；ESP Deobf 的击杀淡出未单独做击杀计时，已测命中标记、超时清理和禁用清理。
- 未连接公共服务器；未覆盖 Windows/macOS。

## 2026-12-27 killAuraVillagers 补丁（Fabric 26.3 真机 PASS）

- 缺口修复：`KillAura.Config.villagers` 默认 false，但 Settings/GUI/Presenter/Forge Overlay 未映射；已新增 `killAuraVillagers` 布尔（默认 false）到 `probe/forge189/Settings.java`、`plan/reports/P04/common.sha256`、`probe/host/KillAuraPresenter.java`、`probe/forge189/KillAuraOverlay.java`、`gui/src/settings.rs`（`HOST_SETTINGS` 与 Combat 定义 `Target villagers`/`目标村民`，Animals 后，`defs.retain` 可见）及测试。
- 验证：`SettingsTest` 覆盖默认 false/接受 true/false/拒绝非法；GUI `cargo test` 49 PASS、`cargo build` PASS；Java 8 probe 编译、SettingsTest/FrameLogTest/HudTest 130/WorldFeaturesTest 129/KillAuraTest 26/ReferenceProjection 5/Near 6、13 Fabric build、sha256 17/17 PASS；日志 `/tmp/nocturne-killaura-villagers/`。
- 真机 26.3（`evidence/phase1-263-villagers-2026-12-27/`）：GUI Combat 开关默认 false，无 VILLAGER target；开启后 `category=VILLAGER` target/attack/damage+ESP；关闭 cleared/disabled，`gui.conf` 恢复默认；无异常。

## 2026-12-27 Fabric MISS 过滤修复与 26.3 回归

- 全部 11 个 Fabric `WorldBindings` 过滤 `HitResult.Type.MISS`（1.14.4–1.21.11：`hit.method_17783() == class_239.class_240.field_1333`；26.3/26.4：`hit.getType() == BlockHitResult.Type.MISS`）；`WorldCapabilities.BlockRay` 明确 null=未命中；`WorldPresenter`/`Trajectory` 按 null 继续轨迹，Forge `rayTraceBlocks` 无 MISS 当命中问题。
- 26.3 真机 PASS（`evidence/phase1-263-traj-fix-2026-12-27/`）：雪球多步 `ticks=5`、`ticks=0` 0 次；ore 遮挡 marks 4→3→4；KillAura 5 次真实伤害；HUD names ack；无异常。Stealer 大箱 `rows=6`/`take slot=0` PASS、末影箱开关 PASS（空箱未测实际 take）；修复前 FAIL 证据 `evidence/phase1-263-subscenarios2-2026-12-27/` 保留。
- 验证：Java 8 probe 编译、WorldFeaturesTest 129、ReferenceProjection 5/Near 6、13 Fabric build PASS（日志 `/tmp/nocturne-world-raycast/`）；仍缺 Scaffold yaw0 精确坐标/毫秒级延迟/精确 6 tick/obsidian/bedrock 黑名单、InvManager 自动穿甲未移植（预期）、Stealer 满包不可堆叠/部分堆叠多物品、末影箱实际物品、拉弓/发射消耗箭、其余 Fabric 版本逐版本真机回归。

## 2026-12-27 Fabric 26.3 Stealer 满包与弓+箭轨迹

- 证据 `evidence/phase1-263-fullinv-bow-2026-12-27/`：Stealer 满包 invCount=2304 开箱 no_eligible 不取/箱内 sword 保留；清 1 格后 take slot=0 window=2 invCount 2240→2241；空箱 no_eligible；弓+箭 `kind=ARROW ticks=2`、ticks=0 0 次、终点框、cleared；无异常。
- 未覆盖：满包不可堆叠/部分堆叠多物品、末影箱实际物品、拉弓/发射消耗箭、其余 Fabric 版本/子场景。

## 2026-12-27 Fabric 26.3 Scaffold/InvManager 子场景补充

- Scaffold（`evidence/phase1-263-scaffold-inv-2026-12-27/`）：yaw90/180/270 精确落 `(-1,99,0)`/`(0,99,-1)`/`(1,99,0)`；yaw0 方向 +z 但落 `(-1,99,1)`（`/tp` 后 Pos 读回 `[-0.4144,100.0,0.0800]`，测试场景偏移）；delay=6 两次 place 日志间隔约 2s，仅确认 >=300ms 下限，无法精确测 6 tick/毫秒级；默认黑名单 glass_pane 被跳过选 slot1 石料（obsidian/bedrock 未列入/未覆盖）；关闭恢复槽位 2。
- InvManager（同上证据）：creative 打开创造背包无 menu/plan/move 日志、无异常（按预期不处理）；生存盔甲/药水 plan moves=4 clicks=8、一次 clean、热键栏不变、主槽排序，盔甲未自动穿（符合 P11.5 仅整理主背包规格）；无异常。
- 未覆盖：yaw0 精确坐标、毫秒级延迟/精确 6 tick、obsidian/bedrock 黑名单、自动穿甲未移植/预期。

## 2026-12-27 Fabric 26.3 末影箱实际物品与 Scaffold yaw0 精确坐标

- 证据 `evidence/phase1-263-enderchest-yaw0-2026-12-27/`（未启动 GUI，游戏直连 state/request）：**Stealer 末影箱实际物品 PASS**（`/item replace entity @s enderchest.0` diamond_sword → `menu open rows=3 title=Ender Chest chestCount=1 invCount=0` → `take slot=0 count=1 window=1` → `close no_eligible`，背包 `HAS_SWORD`、末影箱空；重开空箱 `no_eligible`；仅单件，未测多物品/满末影箱/开关切换）；**Scaffold yaw0 精确坐标 PASS**（首次 `/tp @s 0.5 100 0.5 0 0` 后 `(0,100,0)` 实体方块碰撞将玩家推到 `[-0.4144,100.0,0.0800]` 且稳定；`/setblock 0 100 0 air` 后 Pos `[0.5,100.0,0.5]`、Rotation `[0.0,0.0]`，`scaffold place x=0 y=99 z=1 slot=0 before=64 after=64 ok=true placed=1`，`placed_yaw0` 确认 stone，关闭恢复槽位 2；根因为测试场景碰撞，不是 Scaffold 逻辑缺陷）。
- 仍缺：Scaffold 毫秒级 delay/精确 6 tick、obsidian/bedrock 黑名单；Stealer 末影箱仅单件/未测多物品与开关切换；本次未启动 GUI；其余 Fabric 版本逐版本真机回归。

## 2026-12-27 Forge 1.8.9 killAuraVillagers 真机与单测补充（PASS）

- 真机 PASS（`evidence/forge189-villagers-2026-12-27/`）：GUI Combat `Target villagers` 默认 off；默认关闭时开启 Kill Aura 无 VILLAGER target；GUI 开启后 `category=VILLAGER` target/attack/damage、ack `killAuraVillagers 30 true`、ESP 截图；关闭后 `target cleared`/`disabled`，`gui.conf` 恢复 `killAuraVillagers false`；无异常；与 Fabric 26.3 `evidence/phase1-263-villagers-2026-12-27/` 一致。
- 离线审查/单测：Forge 1.8.9 `EntityVillager`（混淆 `wi`）分类 VILLAGER，`KillAuraOverlay.syncConfig` 读取 `killAuraVillagers` 默认 false；Fabric 1.14.4–1.21.11 `class_1646`（VillagerEntity）、26.3 `Villager`、26.4 复用 26.3 bindings 一致；`KillAuraTest` 强化 `villagers=false` 排除/`true` 选中且类型 VILLAGER（保持 26 checks）；`gui/src/settings.rs` 补 Toggle 保存/加载断言（`cargo test` 49）；Java 8 probe 编译、SettingsTest、HudTest 130、WorldFeaturesTest 129、benchmark self-test、13 Fabric build PASS（日志 `/tmp/nocturne-villagers-audit/`）。
- 未覆盖/限制：WanderingTrader（`AbstractVillager`/`class_3989`）不归类为 VILLAGER；其余 Fabric 版本/子场景未逐版本真机；P12.3/P15.2 仍非 PASS。

## 2026-12-27 Scaffold 6 tick 边界与默认黑名单单测补充

- 单测（`probe/movement/ScaffoldTest.java`，37 checks）：`placeDelayTicks=6, placeDelayRandom=0` 精确边界 `step(1000)=PLACE`、`step(1299)=NONE`、`step(1300)=PLACE`（6 tick=300ms）；默认黑名单包含 `chest`/`glass_pane`/`tnt`，`obsidian`/`bedrock` 不在默认黑名单（按 P11.3 基准为允许材料，非缺陷/漏项）。
- 验证：Java 8 probe 编译、ScaffoldTest 37、HudTest 130、WorldFeaturesTest 129、benchmark self-test PASS（日志 `/tmp/nocturne-scaffold-edge-tests/`）。
- 未覆盖/限制：真机仍仅秒级间隔测量（`delay=6` 约 2s，受聊天/清目标耗时限制），未做毫秒级真机时序；其余 Fabric 版本/子场景未逐版本真机；P12.3/P15.2 仍非 PASS。

## R3 Forge 1.8.9 KillAura 产品路径共享 Presenter（2026-12-29，真机 PASS，已提交）

- 新增 `probe/forge189/KillAuraBindings.java`：反射适配实体遍历/位置眼位/速度/血量/可见性/命中框、攻击/挥手/旋转/冷却、ESP 渲染/字体、SettingsView/RuntimeReporter/日志；category 完整含 WATER/AMBIENT；`settings != null` 且无 fixture/env 时 `Probe` 经 `InventoryTickRunner` 单 tick 驱动共享 `KillAuraPresenter`，render 在单人/第一人称 guard 后传相机帧值调用无参 `renderEsp()`；旧 `KillAuraOverlay` 仅在 `settings==null`/fixture/`NOCTURNE_KA_*`/K 键 legacy 路径保留，无同帧双打/双画/双日志。
- 共享：`KillAuraPresenter` 存活条件修正 `entity.alive && hp > 0.0f`（Fabric 各版本 alive=hp>0 含义一致）；`KillAuraCapabilities.Render.esp(...)` 默认方法保留 Fabric 原 `outline(...,0xFFFF85A1)`，Forge 覆盖适配 CIRCLE/CAPTURE_MARK/FIREFLY，DEOBF 产品降级为框（完整 DEOBF 仅 legacy env 旧 Overlay）；现有 GUI 8 项映射、`hitSelect`/蓄力固定 `1.0f` 不变。
- 测试：`KillAuraBindingsTest` 25、`KillAuraPresenterTest` 41；全部 Java 测试 PASS。
- 真机 PASS 仅限 `evidence/r3-killaura-2026-12-29/forge/summary.md`（jar `/tmp/nocturne-parallel-final/forge/nocturne-probe.jar` 399292B/sha `704ccf84ec36064e5e5cda98541a80cb63706aab868c1792af7d4f97a7a1ec59`）：MONSTER/ANIMAL 攻击、村民默认 false 与 true 切换、默认 CIRCLE ESP 可见/清除、禁用不攻击、离世重进无残留；日志仅 `KillAuraBindings:info`，无旧路径双写、无异常/FATAL/frames。
- 未覆盖：CAPTURE_MARK/FIREFLY/DEOBF 真机切换（无 GUI 键）、玩家目标/多目标/优先级、离世时仍开启强制清理、多人端 guard；legacy `settings==null`/`NOCTURNE_KA_*` 真机未测。
