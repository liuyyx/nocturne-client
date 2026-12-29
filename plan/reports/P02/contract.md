# P02 最小契约 · 2026-12-14 封存基线

仅包含三个锚点已用到的本地单人场景标签、框与开关。下表是最小模块定义，不把独立探针算成已接入功能。

| ID | 类别 | 翻译键 | 设置 | 默认 | 前置能力 |
|---|---|---|---|---|---|
| `names` | 视觉 | `nocturne.module.names` | 布尔，只接受 `true` / `false` | `true` | 单人世界、同帧相机投影、文本绘制 |

框是当前探针的参照输出，不是已注册、可配置的第二个模块。物品栏不在此版本契约中。

```mermaid
flowchart LR
    Panel[独立窗口与覆盖面板] -->|保存意图与发布请求| Files[本地协议]
    Files -->|解析| Worker[Java 文件工作线程]
    Worker -->|发布最新意图| Frame[客户端帧]
    Host[版本宿主] -->|同帧数据| Frame
    Frame -->|发布已应用修订| Worker
    Worker -->|确认| Files
    Files -->|读取确认| Panel
```

## 消息与所有权

- `settings` 是面板持久化的意图：`1 names true` 或 `1 names false`。`request` 形如 `1 00000000-0000-0000-0000-000000000001 names 1 true`。以单空格分隔；会话为小写规范 UUID；修订为无符号前缀的十进制正整数，最大为 `9223372036854775807`。
- 面板拥有设置与请求；Java 文件线程拥有 `ack`。第一行为完整请求，第二行是刷新标记（已应用）或 `not-ready <标记>`、`unsupported <标记>`、`failed <标记>`，以及已应用后的运行状态 token（见下）。仅客户端帧应用了当前意图才算已应用。面板对匹配当前请求且 tick 合法的回报视为已确认；未知状态 token 不更新显示，避免重发；标记不是可跨进程比较的时间戳。
- 同会话重复或倒退修订不重新应用；新会话可从 1 开始。版本未知、字段缺失、多余字段或值越界均不作为合法意图。跨端样本见 [`intent-cases.tsv`](../../../probe/intent-cases.tsv)。
- 客户端线程拥有应用状态和活动世界；离开世界清除已应用状态与运行状态、转为未准备，保留最后合法意图及粘滞的 `labelFailed`。进入下一世界后，首个有效绘制帧可重新应用同一修订。客户端线程不做设置文件 I/O。`cameraView` 是可选的帧日志字段；缺失与未知视角不得被当作第一人称。

## 能力状态

| 状态 | 判定 | 消费方行为 |
|---|---|---|
| 可用 | 当前宿主具备且当前上下文可调用 | 可应用意图并产出确认 |
| 未准备 | 已具备，但无活动世界或输入上下文 | 保留意图，不确认新应用 |
| 未验证 | 缺乏对应宿主或场景证据 | 不默认启用 |
| 不支持 | 已知缺少必要入口 | 不启用，报告缺项 |
| 失败 | 当前路径抛错，组件停止更新 | 保留原因，显式恢复后再试 |

未知能力或无有效回报按未验证处理，面板显示等待，不确认启用。单人标签契约以外的能力尚未注册。Forge 主菜单与入世状态已真机验证。Fabric 1.21.11 [回环专用服](loopback-12111/)中，开关往返均为 `unsupported`，断开连接后同一修订转为 `not-ready`。

## 运行状态扩展（2026-12-25 架构批准）

- 已应用后，模块开关 ID（`names`、`worldEsp`、`worldTraj`、`worldOre`、`killAura`、`scaffold`、`stealer`、`invManager` 及 `hud*`）可在第二行使用单 token：`active`（运行）、`idle`（已启用待触发/待目标界面/待投掷物）、`paused-screen`、`paused-inactive`、`paused-world`（死亡/旁观/骑乘/使用物品）、`no-material`。参数类 ID 仍回空（applied）；模块关闭也回空（applied）；`names` 标签失败仍为 `failed`。
- 状态选择优先级：未应用→worldState；`applied.raw != request.raw`→`not-ready`；`names` 已启用且 `labelFailed`→`failed`；运行状态 ID 且已启用→对应 token；其中 `worldTraj`/`killAura`/`scaffold`/`stealer`/`invManager` 尚无上报按 `idle`，`names`/`worldEsp`/`worldOre`/`hud*` 尚无上报回空（applied）；其余→空。
- 兼容 marker：新 GUI 启动时原子写 `$NOCTURNE_STATE/runtime`，内容为当前 Bridge 会话 UUID；写失败仅记录、不阻断启动。Java 仅当 marker 内容等于当前 request 的 session 时才发送新 token，否则回旧状态（空/`not-ready`/`unsupported`/`failed`）。旧 GUI 无 marker 维持旧行为；旧 Java 忽略 marker。降级残留 marker 因会话不匹配失效。

## 组件生命周期与隔离

| 事件 | 结果 |
|---|---|
| 启用、无世界 | 等待，不回调更新 |
| 已启用并进入可用世界 | 启动一次，同激活期开始更新 |
| 离开、暂停或禁用 | 活跃时停止一次，随后不更新 |
| 启动、更新或停止抛错 | 进入粘滞失败；更新抛错时清理一次；保留原因 |
| 显式恢复 | 清除错误；若仍符合激活条件，启动新激活期 |

复审范围：`Lifecycle` 与未来版本配置保护是[独立回归](guard-results.log)，不是游戏模块总线。游戏宿主仅注册一次帧与 tick 入口，按客户端进程存活；`Markers` 在异常后停止调用标签绘制而不注销框的入口，原异常只记一次，面板提示关开恢复。[失败与恢复](label-fault-panel/)与[缺相机字段](camera-missing-189/)分别验证，后者只影响可选视角，不取消宿主的投影。相机包装值和未知枚举是模拟；整数、直接枚举有真机日志。

面板重启发新会话的完整意图；[同进程重进](world-exit-12111/)可重用原意图但必须重新确认。[面板断连](reconnect/)期间不清空运行值。面板保存自己最后一次成功发布的请求，不从可被替换的请求文件推断自身意图；同一会话、修订和值出现[不兼容版本](../P01/01.1/input-trace/protocol.png)只提示错误，过期后回到等待。

强模型复审边界：任何协议字段或配置格式、线程归属、世界代次、投影采样时机、故障恢复与订阅所有权变更均退回 P02。只扩展宿主时不得改动 `common.sha256` 列出的内容。版本目录外的 `forge189/Settings.java` 虽沿用初始路径，但不依赖 Forge，属于冻结公共代码。

## 延迟测量与诊断辅助扩展（2026-12-25 架构批准）

- 协议字段、线程归属、世界代次与投影采样时机不变。`Settings` 新增延迟测量仅读取已接受 `request` 的 mtime 作为 `publishMs`，在单人世界内以 FIFO pending 队列暂存，渲染线程在 `frameLog.commit()` 后写入独立 `$NOCTURNE_STATE/latency.jsonl`；非世界/菜单回放不记录，`leaveWorld`/非世界 render 丢弃队列；写失败只记一次并禁用，无 pending 零 I/O。
- 2026-12-26 轮询拆分：`Settings.synchronize` 将 `request`/`overlay-key` 读取轮询缩短到 5ms，ack 写盘保持 200ms 心跳；读到新 raw 或 status 变化时立即写一次 ack，无新 raw 不按 5ms 额外写 ack（仅心跳）；`lastRaw` 去重、`inWorld` pending、同帧 FIFO/`leaveWorld` 语义不变；`apply()` 仍只在客户端 tick 线程调用，线程归属、协议字段与世界代次不变。
- `ReferenceProjection.clearOfNearPlane` 仅为 `NOCTURNE_WORLD_ALIGN` 诊断过滤纯函数（检查 8 个包围盒角点与标签的 forward 安全余量），不改变既有投影公式或产品绘制路径。
- 其余冻结内容不变。

## 覆盖键 token 扩展（2026-12-26 架构批准）

- `secondKey`/`overlay-key` 默认 `RSHIFT`（未设置或 `none` 回退 `RSHIFT`）；单键 token 保持兼容；和弦 token 使用规范顺序 `Ctrl+Alt+Shift+Key`（如 `Ctrl+Shift+Q`、`Shift+F8`），GUI `KeyState` 与 Probe `OverlayKey` 要求主键及声明修饰键同时按下。
- 无效/未知/缺主键 token：纯解析回退 `RSHIFT`，GUI `KeyState` 保留当前有效绑定不切换；协议字段、线程归属、世界代次与投影采样时机不变。

## R3 共享模块接入说明（2026-12-28，真机 PASS，已提交）

- Forge 1.8.9 产品路径（`settings != null`）Stealer/InvManager 已接入共享 `StealerBindings`/`InvManagerBindings` + `StealerPresenter`/`InvManagerPresenter`，继续经 `InventoryRuntime`/`InventoryTickRunner` 使用既有 generation/单一写入权/确认快照/故障隔离；`settings == null` legacy 与 L/M 键保留。`StealerCapabilities.ItemView`/`InvManagerCapabilities.SlotView` 的 `explicitFlags` 区分显式（Forge/Fabric 1.21.1）与旧 Fabric 12 版本名称回退，不改变本契约协议字段、线程归属或世界代次语义。
- 真机最终 PASS 证据：`evidence/r3-inv-2026-12-28/{forge,forge-final}/`（`forge-final/summary.md`：jar 376816B/sha `2fea1b14ead5037bff8da1d930dde4851bf0ec138bb7cc8e0dfb3733a700250f`；Stealer sword `take slot=0 item=sworddiamond` + apple `take slot=0 item=apple`，禁用 stealer 不取物见前轮 `forge/`；InvManager `plan moves=3 clicks=7`/sorted/after 合并/hotbar 不变/`stop reason=disabled`；无 write_rejected/confirm-mismatch/fault/FATAL/render unavailable/frames；1 条 Exception 为测试脚本连续写 request 的 revision 竞态，非产品）；离线验证 `StealerInvBindingsTest` 64/`StealerInvManagerPresenterTest` 39/`InventoryRuntimeTest` 248/`StealerTest` 72/`InvManagerTest` 86 等全部 Java 测试、Forge jar 376816B/sha `2fea1b14ead5037bff8da1d930dde4851bf0ec138bb7cc8e0dfb3733a700250f`、13 Fabric ready、targets 103/13、bash -n、diff-check PASS；未覆盖项如实保留：Forge Stealer 大箱/末影箱/中文 locale/legacy L/M、InvManager 创造/盔甲/药水/自动穿甲、统一运行时调度器仍缺、其他 Fabric 12 版本未迁移 explicitFlags/InventoryRuntime 统一路径。

## R3/R4 补充（2026-12-29，已提交）

- **R3 ModuleRuntime 核心/Host 接入**：核心新增 `probe/host/ModuleRuntime.java` + `ModuleRuntimeTest.java`（135 checks，审查 PASS），覆盖能力缺失/禁用/无世界不执行、RuntimeException 隔离/清理、显式 recover/reset、窗口/观察 generation 拒绝旧请求；Host/Probe 接入于 2026-12-29 完成：Forge 1.8.9 新增 `ForgeModules.java`/`ForgeModulesTest.java`，`Probe` 产品 `settings!=null` 由 ModuleRuntime 统一注册/顺序/生命周期，关闭产品 EventBus 重复路径，legacy/fixture/align/`settings==null` 保留；`Probe.render` 非玩家相机帧走 `renderWorldOnly` 仅渲染 World/NameTag，KillAura/markers 保留 player guard；非 inventory FAILED 模块下一 tick 记录原因并 `recover`，inventory 保持显式恢复，`InventoryTickRunner` finally 仍释放 focus。Fabric 1.21.1 `Host` 接入 ModuleRuntime，保留 `InventoryTickRunner`/焦点/顺序/legacy；`InventoryBindings` 补齐 food/potion/gear 显式 flags，并以只读 `method_57826(class_9334.field_50075)` 修复 `method_57381` 破坏性消费组件（explicitFlags=true）。真机 `evidence/r3-host-forge-2026-12-29/{summary.md,fix/summary.md}`（首轮核心 PASS、fix 冒烟 PASS）、`evidence/r3-host-1211-2026-12-29/{summary.md,fix/,fix2/summary.md}`（首轮部分 PASS→fix apple FAIL→fix2 PASS）；最终 jar Forge `/tmp/nocturne-r3-host-forge2/nocturne-probe-forge.jar` 431720B/sha `7297af85824cc438b5452d001d033a32fba12ab9bcbd3ee4c4d4cc79b90b2ec5`，Fabric 1.21.1 `/tmp/nocturne-r3-1211-fix2/fabric/1.21.1-probe.jar` 282988B/sha `0448855877a621ccd9fc149961d5a732f4cffb91de2d963164770f3a47face02`；离线 Forge build/probe_only、13 Fabric ready、全部 Java 测试（ForgeModulesTest 7、InventoryBindingsTest 12、ModuleRuntime 135 等）、targets 103/15、bash -n、diff-check、common 17/17 PASS。
- **R4 Fabric 1.21.11 接入 R1/R2**：新增 `NameTagBindings`/`InventoryBindings` 并接入 Host/World/Hud/Stealer/InvManager；`explicitFlags=false`（gear 类不全，名称回退），food/potion/block/可识别 gear 已填；targets 1.21.11 增 `nametag`/`inventory` source_groups+extra_sources；真机 `evidence/r4-anchors-2026-12-29/12111/summary.md` PASS（NameTag 单标签 100/150/off、Stealer sword+apple、InvManager moves=3 clicks=7、HUD、离世重进），未覆盖大箱/末影箱/容量满/多人 guard；jar 278514B/sha `24feef979858220e25af478ac5ed90427c4523dc74710a4d655886734f1696db`。
- **R3 Forge KillAura 产品路径**：`settings != null` 且无 fixture/env 走共享 `KillAuraBindings`/`KillAuraPresenter`，`alive && hp > 0`、`Render.esp()` 向后兼容；Forge category 含 WATER/AMBIENT，产品 ESP 支持 CIRCLE/CAPTURE_MARK/FIREFLY，DEOBF 产品降级为框；legacy `settings==null`/fixture/`NOCTURNE_KA_*`/K 键保留旧 Overlay。测试 25+41；真机 PASS 仅限 `evidence/r3-killaura-2026-12-29/forge/summary.md`（分类/攻击/村民开关/CIRCLE ESP/禁用/离世重进，无旧路径双写）；未覆盖额外 ESP 模式真机、玩家/多目标/优先级、离世时开启强制清理、多人端。最终 Forge jar `/tmp/nocturne-parallel-final/forge/nocturne-probe.jar` 399292B/sha `704ccf84ec36064e5e5cda98541a80cb63706aab868c1792af7d4f97a7a1ec59`。
- **R4 Fabric 1.16.5/26.3/26.4 接入 R1/R2**：食物词表补 `potato`/`baked_potato`/`pumpkin_pie`/`beetroot_soup`/`dried_kelp`/`cake`/`beetroot`；`targets.json` 为 1.16.2-5 与 26.3/26.4 增加 `nametag`/`inventory` source_groups+extra_sources（别名 `bindings_dir` 1.16.5/26.3，无重复缺失）。1.16.5 真机 PASS 见 `evidence/r4-anchors-2026-12-29/1165/summary.md`（`run.sh` 缓存缺 fabric-api，测试等价手动启动，脚本未改）；26.3 核心 PASS/NameTag 视觉部分 PASS 见 `evidence/r4-anchors-2026-12-29/263/summary.md`；**26.4 真机 PASS（修正重测）**见 `evidence/r4-anchors-2026-12-29/264-fix/summary.md`（Stealer `take diamond_sword` + `take baked_potato`、NameTag 单标签 100/150/off、Host 快照 0→1→2、离世重进无残留；`264/` 首轮部分证据留作历史；未覆盖 InvManager 26.4 完整流程/大箱/末影箱/多人 guard）；`evidence/r3-inv-2026-12-28/forge-edge*` 保留为历史未完成/FAIL 证据（大箱 dirt 行为观察、末影箱/中文未完成/未打开；不计 PASS，随本轮提交保留），`evidence/r3-inv-2026-12-29/forge-ender-zh/summary.md` 后续补齐英文/中文末影箱与中文普通箱取物 PASS。
- **R4 锚点 Host 统一接入 ModuleRuntime（1.16.5/26.3/26.4/1.21.11，2026-12-29，真机 PASS，审查 PASS，本轮提交）**：四版产品 `Host` 以 `ModuleRuntime` 注册/调度全部模块，顺序/能力/阶段与 1.21.1 一致；保留 `settings.apply`、`InventoryTickRunner` observe→modules→commit→finally focus、legacy/fixture/`settings==null`、`OverlayController`/焦点、`InventoryGuard`、26.3 同帧 `inventoryObservedWorld`/`invalidateAll` 修复；关闭旧直接调用，无双调/双画。真机 `evidence/r4-host-2026-12-29/{1165,12111,263,264}/summary.md` 全核心 PASS（HUD/World/NameTag、KillAura 伤害、Stealer sword+apple、InvManager 3/7/sorted/after、HUD 快照、离世重进无残留、无旧双路径/FATAL/bad/render unavailable/frames；未覆盖大箱/末影箱/容量满/GUI 焦点/legacy 等按 summary），`evidence/r3-host-1211-2026-12-29/focus/summary.md` PASS（1.21.1 RSHIFT overlay/焦点恢复、GUI Name tags request/ack、离世重进；未覆盖 Name size/Frame style/失焦隐藏）；jar 1.16.5 280005B/sha `e9fe99c1…`、26.3 281815B/sha `f0700714…`、26.4 281841B/sha `b223e9b9…`、1.21.11 282651B/sha `b6c1abaf…`；离线 targets 103/15、13 Fabric 构建、Java 纯测试、bash -n、diff --check PASS；P14.3 FAIL/P15.2 PARTIAL/P15.3 BLOCKED/P12.3 非 PASS 不变。

- **R3 公共 ModuleCatalog（2026-12-29，审查 PASS，真机 PASS，本轮提交）**：新增 `probe/host/ModuleCatalog.java` + `ModuleCatalogTest.java`（72 checks，审查 PASS），集中 7 模块 ID/顺序/Phase/requires/清理/标准钩子与 HostHooks/presenter actions；Fabric 1.21.1/1.16.5/26.3/26.4/1.21.11 Host 已迁移，删除约 900 行重复注册；`targets.json` 新增 `modulecatalog` 源组并加入 13 Fabric 目标；旧 Fabric/legacy Forge 路径未受影响。Forge 产品路径通过 low-level `ModuleCatalog.create(capabilities, hooks)` 接入标准 7 模块，ModuleCatalog 扩展 Stage/Invocation/Actions context/World livingName/serverTick 默认向后兼容 Fabric；WorldOverlay `setExternalNames` 关闭产品内置 NameTag 双画；legacy/fixture/align/`settings==null` 保留。离线 `ModuleCatalogTest` 72/`ForgeModulesTest` 7、Forge jar 442416B/sha `9b3faf87…`、probe_only 1.9/1.10/1.21.9、13 Fabric build、全部 Java 测试、targets 103/15、bash -n、diff-check PASS。真机 Fabric `evidence/r3-catalog-2026-12-29/{1211,1165,263,264,12111}/summary.md` 全 PASS：1.21.1 292074B/`4028aa1f…`、1.16.5 288901B/`238a4467…`、26.3 290903B/`2d9323a3…`、26.4 290933B/`5169683b…`、1.21.11 291739B/`2cfcaf90…`；HUD/World/NameTag、KillAura 1.21.1+26.3 真实伤害、Stealer 剑+苹果、InvManager 3/7/sorted/after/HUD 快照（26.4/1.21.11 本轮未测 InvManager）、离世重进无残留、无旧双路径/FATAL/bad/render unavailable/frames；未覆盖大箱/末影箱/容量满/GUI RSHIFT/legacy、1.16.5 本轮未测 KillAura/Scaffold、26.4/1.21.11 未测 KillAura/InvManager/Scaffold。真机 Forge `evidence/r3-forge-catalog-2026-12-29/summary.md` PASS：7 模块各注册 1 次/无旧 EventBus 双路径/NameTag 无双画、KillAura 真实伤害、Scaffold 放置、Stealer 剑+苹果、InvManager 3/7/sorted/after/HUD、离世重进无残留、FATAL/Exception/bad/render unavailable 0/无 frames（jar 442416B/sha `9b3faf87…`；未覆盖 F7/GUI/RSHIFT/legacy）。

- **P12.3 容器协作真机补测（2026-12-29，真机 PASS）**：`evidence/p12-window-switch-2026-12-29/summary.md` PASS（Forge 1.8.9 + Fabric 1.21.1）：A→B 切箱无旧窗口二次写入/无 confirm-mismatch/write_rejected/fault；InvManager delay=500 快速关屏 `screen_closed moves=0` 重开重算；无旧双路径/异常/FATAL/bad/render unavailable/frames；未覆盖 InvManager 执行间隙手动拖槽竞态、同 tick 确认未完成强制 A→B、大箱/末影箱/容量满、GUI overlay；Forge Exception 2 为探针 `invManagerDelay out of range`，Fabric 19 为离线/缺资产告警。

- **P12.3 Stealer 边界补测（2026-12-29，部分 PASS）**：`evidence/p12-stealer-2026-12-29/{1165,12111}/summary.md`：1.16.5/1.21.11 末影箱 PASS（disabled 不取/true 取 apple/空箱 no_eligible），大箱因测试场景两箱未合并为 Large Chest（仅单箱 rows=3）记录 FAIL/未覆盖（不是产品失败），单箱取物正常；无旧双路径/FATAL/bad/render unavailable/frames；未覆盖大箱/中文 locale/容量满/GUI。P12.3 仍非 PASS。

- 本补充不改变 P02 协议字段、线程归属、世界代次与投影采样时机。
