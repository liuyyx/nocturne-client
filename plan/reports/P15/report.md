# P15 · 最终对账与收尾（ACTIVE；15.1 PARTIAL，15.2 PARTIAL，15.3 BLOCKED）

日期：2026-12-27（2026-12-25 初版）
状态：**ACTIVE**。当前不得报告 `PROJECT_COMPLETE`；P00–P14 仍有关键未完成项。

## 15.1 干净复现（PARTIAL）

- 已有 Linux Forge 1.8.9 正式入口证据：[README.md](../../../README.md)、[launch-status-2026-12-25](../../../evidence/launch-status-2026-12-25/)、[overlay-latency-2026-12-25](../../../evidence/overlay-latency-2026-12-25/)（正式启动、持久 state/game、独立窗口与 `--overlay`、运行状态、延迟测量）。
- Linux/Fabric 26.3 干净复现 PASS（2026-12-27，`evidence/p15.1-clean-26.3-2026-12-27/`）：干净 state 与临时存档副本、默认 Fatality、物理 RSHIFT 覆盖 GUI、Dropdown 持久、Name tags 保存及重启恢复、无产品异常；仅隔离桌面验证。
- Linux/Fabric 1.21.11 与 1.16.5 干净复现 PASS（2026-12-27，`evidence/p15.1-clean-1.21.11-1.16.5-2026-12-27/`）：空 state 与临时存档副本、默认 Fatality、物理 RSHIFT 覆盖 GUI、Name tags 保存/重启恢复、正常渲染、无产品异常；严格隔离桌面；1.16.5 使用 `probe/fabric/1.16.5/run.sh`。
- Linux/Forge 1.8.9 干净复现 PASS（2026-12-27，`evidence/p15.1-clean-forge189-2026-12-27/`）：空 state + save-source 副本，默认 Fatality/物理 RSHIFT/Dropdown 持久/Name tags 保存及重启恢复，无产品异常；严格隔离桌面。
- 首次无存档启动 PASS（同上证据）：空 saves 标题正常无崩溃、无自定义新建引导（保持 vanilla 标题+隐藏 GUI），vanilla 世界列表为空并可手动 Create New World 进入，默认 Fatality/RSHIFT/设置保存正常；未验证自动创建世界，自定义引导为可选缺口。
- Fabric 1.21.1 原生新建世界 PASS（2026-12-30，`evidence/p15.1-fabric-newworld-2026-12-30/summary.md`）：空 saves/state 首次启动→Singleplayer→Create New World 默认设置→进入世界，HUD/NameTag/ESP 正常，保存退出后重启同一存档重进成功；无 FATAL/frames；未测自定义世界设置，重进后未再开 names/worldEsp。
- Linux 本机四锚点干净复现覆盖 Forge 1.8.9 + Fabric 26.3/1.21.11/1.16.5。
- 旧配置升级/回退离线 CLI PASS（2026-12-27，`evidence/p15.1-config-upgrade-2026-12-27/`）：legacy-v1 preview/apply、重复导入 `no changes`、原文件/副本 sha256 不变、映射 `names`/`nameScale 150` 并报告 `bind`/`showOwn` 排除与未知字段；二次 apply 轮换 `.bak`，`--rollback` 恢复上一版并保留 `.bak`，缺失/无效 `.bak` exit 1 且不改当前。
- 缺口：Windows/macOS 候选产物、自定义世界设置/自定义引导（可选；Fabric 1.21.1 原生默认 Create New World 已 PASS，见上）；旧 `modules.json` 降级导出/完整版本迁移链未实现，已如实披露（非硬性）；P15.1 仍 PARTIAL。

## 15.2 反向检查（PARTIAL）

- 完整反查、旧模块去向、占位/未完成控件、依赖/许可证/分发限制、旧配置迁移/回退审计：[15.2-reverse-check.md](15.2-reverse-check.md)。
- 结论：23 个必选 ID 中 21 项在 Forge 1.8.9 本机范围有实现与证据（H04 编辑器快捷键已修复：配置绑定生效，默认 F7，经 `KeybindHud.lwjglKeyName` + `Keyboard.getKeyIndex` 映射；Java 8 编译/HudTest 121/LWJGL 键码核对；2026-12-27 真机 F8 PASS，`evidence/hud-editor-f8-2026-12-27/`）；C01 跨版本适配 PARTIAL；M02 无实现，BLOCKED。R4 已完成 7 个剩余 Fabric 版本迁移与 13 ready Host 统一接入（含 `inventoryObservedWorld` 修复），P15.2 仍 PARTIAL。
- 关键缺口：M02 模型训练版本/分发授权未确认；P12.3 与 P13.2/13.3 未完成；P05/P06 旧控件已与当前 `defs.retain` 对账并披露（历史记录保留，当前保留 31 项/剔除 23 项，见 P05/P06 报告）；仓库无 LICENSE/COPYING/NOTICE，11.2 模型未入库且 eps-plus 无根 LICENSE，系统 GTK4/Noto 字体/证据截图分发边界待用户决定；旧 `modules.json` 仍仅单向部分迁移，缺降级/完整版本迁移链（如实披露、非硬性；`gui.conf` 已支持自动 `.bak` + `--rollback`，P15.1 旧配置升级/回退 CLI PASS；`load_text_compat` 未知设置行警告已修并补单测，但未知行保存仍丢失）；`secondKey` 修饰键传递高风险暂缓。
- Fabric 1.21.11 HUD 真机验证 2026-12-26 PASS（`evidence/fabric-hud-1.21.11-2026-12-26/summary.md`）：Target HUD、ArrayList、Keybinds、Keystrokes、Inventory 36 格、Notifications PASS；Potions 带效果列表未覆盖（面板显示 "No effects"，`/effect` 虚拟键盘输入失败）；Markers/FrameLog PASS（6064 行、targets=3），无崩溃/异常栈；当时 HUD 编辑器 UI 未接入；该条为 2026-12-26 历史记录，R4 后 13 个 ready Fabric 已接入共享架构（见下条）。
- R4 迁移与大箱对账（2026-12-29/30，已提交 `0b20d2ae`）：Fabric 1.14.4/1.15.2/1.18.1/1.19.2/1.19.4/1.20.6/1.21.6 完成 NameTag/InventoryRuntime/统一 Host 迁移，13 ready 均接入 R1/R2/R3/ModuleRuntime，1.16.5/1.21.1 Host 补 `inventoryObservedWorld`；真机 `evidence/r4-all-2026-12-29/{1144,1152,1181,1192}/summary.md`、`evidence/r4-remaining-2026-12-30/{1194,1206,1216}/summary.md`、`evidence/r4-fix-2026-12-30/{1165,1211}/summary.md` 核心 PASS（范围/未覆盖按各 summary）；Stealer 大箱 `evidence/p12-stealer-2026-12-29/large-fix/{1165,12111}/summary.md` PASS（正确形成 Large Chest rows=6；此前未合并 FAIL 为历史）。P12.3 最新边界证据：`evidence/p12-manual-intervention-2026-12-30/{1211,forge}/summary.md` 手动介入触发 `confirm-mismatch` 旧计划失效并重排、无旧计划残留；`evidence/p12-edges-2026-12-30/{1211,forge}/summary.md` 立即禁用保留手动布局、Scaffold `delay=6` 实测 301.4ms、WanderingTrader 不归类 VILLAGER 而普通 Villager 正常选中（Forge 覆盖立即禁用，Scaffold/WT 为 1.21.1）；三项已从当前缺口移除，其他未覆盖项保留。P12.3 最新容器/标题/光环边界（2026-12-30，真机 PASS）：`evidence/p12-ender-partial-2026-12-30/{1211,forge}/summary.md`（apple 40+30 合并 64+6 共 70、单次 take/无 confirm-mismatch/fault；仅单组部分堆叠）、`evidence/p12-stealer-title-2026-12-30/{1211,forge}/summary.md`（MyChest 拒取、中文 `箱子` 识别并 take；仅 ASCII 自定义名，中文自定义名/铁砧/en_us 回归未测）、`evidence/p12-ka-natural-2026-12-30/1211/summary.md`（CPS=2 1.95/CPS=10 7.86 受软件渲染 tick 量化、未稳定 20TPS/硬件复测；单 Pig 单标签/框、石墙遮挡消失/恢复、关闭消失；仅 1.21.1 单 Pig/单墙）；对应旧缺口（末影箱部分堆叠合并、Stealer 自定义名/中文标题、KillAura CPS/自然实体与 ESP 遮挡）已覆盖并移出当前缺口；其他未覆盖项保留。P15.2 仍 PARTIAL。
- P12.3 GUI Stealer 与 P15.1 Fabric 原生新建世界（2026-12-30，真机 PASS）：`evidence/p12-gui-stealer-2026-12-30/{forge,1211}/summary.md`（Forge `client.sh --overlay` RSHIFT GUI 真实点击 Stealer 开/关、request/ack rev28→29、gui.conf 生效、取 diamond_sword/禁用不取 apple；Fabric 独立 GUI 窗口点击开/关、rev27、取剑/禁用不取 apple；无 confirm-mismatch/write_rejected/fault/FATAL/frames；Fabric 1.21.1 `--overlay` 物理 Shift_R 保持 1.9s 复测 PASS（hold 持续 open、GUI overlay 稳定显示、松开隐藏、游戏不暂停、无 FATAL/render unavailable/frames，见 `evidence/p12-gui-stealer-2026-12-30/1211-overlay-focus/summary.md`；早期失败为测试启动/输入环境差异非产品焦点抖动），未测末影箱开关/其他 GUI 设置/HUD 编辑器）、`evidence/p15.1-fabric-newworld-2026-12-30/summary.md`（Fabric 1.21.1 空 saves/state 首次启动→Singleplayer→Create New World 默认设置→进入世界 HUD/NameTag/ESP 正常、保存退出、重启同存档重进成功；自定义世界设置未测、重进未再开 names/worldEsp）；Stealer GUI 改 stealer、Fabric 原生新建世界已移出当前缺口；P12.3 仍非 PASS / P15.1 仍 PARTIAL / P15.2 仍 PARTIAL。
- P12.3 HUD 编辑器其余组件/缩放（2026-12-30，Forge 真机 PASS）：`evidence/p12-hud-editor-edges-2026-12-30/summary.md`（F7 开关、ArrayList/Keybinds 真实鼠标拖动、方向键、G/R、层序、Ctrl+S/Esc、缩放 100×68→112×80 / 96×54→108×68（snap4 高度 68）、保存后 F7 重开与重启重载保留；早期 FAIL 为坐标偏移已由 `forge-fix2/` 取代；无 FATAL/Exception/frames；未覆盖 Keystrokes/Target/Inventory/Notifications 编辑器操作、Fabric HUD 编辑器、多分辨率/窗口尺寸、其他非法值、像素级 parity）；HUD 编辑器 R/G/层序/方向键等旧缺口移出当前缺口；P12.3 仍非 PASS。
- P12.3 剩余真机补测（2026-12-31，PASS）：`evidence/p12-remaining-2026-12-31/{forge,fabric}/summary.md`（Forge 1.8.9 自然 Pig/Zombie 单标签/框、石墙仅遮挡 Pig/拆墙恢复/关闭清除；弓箭 preview 与发射消耗 5→4、无显式 traj cleared；Fabric 1.21.1 `--overlay` 物理 Shift_R 点击 Name tags request/ack `names 27 false`、latency 2405→2492 增长、松开不暂停、`NOCTURNE_FRAMES=1` 在工作目录生成文件 `1` 且帧计数 2651→2894/s）；对应旧缺口（Forge 自然实体/多遮挡、拉弓/发射消耗箭、Fabric overlay 内点击/FRAMES 帧计数）已移出当前缺口；未覆盖 Zombie 白天燃烧/箭落地 cleared/长距离弧形/其他 GUI 控件/FRAMES 命名路径，P12.3 仍非 PASS。
- P12.3 剩余补测二（2026-12-31，PASS）：`evidence/p12-remaining2-2026-12-31/{fabric,forge,forge-hud}/summary.md`（Fabric/Forge 默认 usefulOnly 末影箱 sword+apple40+apple30 取入并合并 64+6、不可堆叠正确、iron_ingot×5 预期留箱；Forge 英文 Chest 识别、emerald 留箱、iron_pickaxe/diamond_sword 取入、MyChest 拒绝且留箱、禁用不取；Forge HUD `NotAKey` 回退 F7、缺失/越界配置 clamp、Target 116×30→128×44、Inventory 140×64→128×52 保存重开）；旧缺口（末影箱多组/多物品/不可堆叠、Stealer 其他物品/英文标题/自定义名、Forge HUD 非法配置与其他组件部分）移出当前缺口；未覆盖 usefulOnly=false/anvil 路径/emerald 等其他物品/Keystrokes 重叠/Notifications 缩放/二次冷重启/像素级 parity/Fabric HUD 编辑器；P12.3 仍非 PASS。
- 证据：[15.2-reverse-check.md](15.2-reverse-check.md)、[P12/report.md](../P12/report.md)、[P14/report.md](../P14/report.md)、[PROGRESS.md](../../../PROGRESS.md)、[legacy-v1.json](../../../probe/migration/legacy-v1.json)、[import.rs](../../../gui/src/import.rs)、[FutureConfigGuard.java](../../../probe/config/FutureConfigGuard.java)、[fabric-hud-1.21.11-2026-12-26](../../../evidence/fabric-hud-1.21.11-2026-12-26/summary.md)。

## 15.3 最终结项（BLOCKED）

P00–P14 当前状态：

- P00–P10：PASS（本机/Forge 范围；各平台差异见 P00–P10 报告）。
- P11：BLOCKED（11.2 模型训练版本/分发授权未确认）。
- P12：ACTIVE/PARTIAL（12.1/12.2/12.4 完成，12.3 未完成；Fabric 1.21.11 HUD 真机 6/7 组件 PASS、Potions 带效果列表未覆盖；vanilla 无入口 BLOCKED，NeoForge UNKNOWN）。
- P13：ACTIVE（13.1 Linux 本机 PASS；13.2 Windows/13.3 macOS 缺原生环境）。
- P14：ACTIVE/PARTIAL（14.1 四锚点 1.8.9/1.21.11/26.3/1.16.5 均有基线，1.8.9 有 all-off/HUD/GUI 三态三轮；仍 PARTIAL（原游戏基线缺外部帧采样、四锚点场景/分辨率不同不可直比、原最小 jar 未留存；1.16.5 Round2 抖动 2026-12-27 复测未复现，`evidence/p14-anchor-1.16.5-rerun-2026-12-27/`）；14.2 PASS 2026-12-26；14.3 **FAIL** 上游 Forge 1.8.9 Netty 线程累积，无 Probe 对照已确认；2026-12-27 清理后复测仍 FAIL（RSS +32.71%、线程 57→97/Netty 46），Fabric 26.3 替代锚点亦 FAIL，无 Probe 对照确认上游，需用户决定接受限制或更换锚点/调整计划（`evidence/p14-long-rerun-2026-12-27/`、`evidence/p14-long-26.3-2026-12-27/`）；14.4 PASS 本机范围）。

最小解锁条件：P11.2 确认目标哈希/训练版本/分发授权；P12.3 逐格验收；P13.2/13.3 原生 Windows/macOS；P14 补齐原游戏基线（外部帧采样工具），并由用户决定接受 Forge 1.8.9 上游 Netty 线程限制或更换锚点/调整计划（清理后真机复测已完成 FAIL，26.3 替代锚点亦 FAIL，`evidence/p14-long-rerun-2026-12-27/`、`evidence/p14-long-26.3-2026-12-27/`）；P15 补齐许可证/分发清单、Windows/macOS 候选产物（首次无存档自定义引导可选；旧 `modules.json` 降级链如实披露/非硬性）。

**结论：当前不得报告 `PROJECT_COMPLETE`。**

## 证据索引

- [evidence/p15.1-clean-forge189-2026-12-27/](../../../evidence/p15.1-clean-forge189-2026-12-27/)、[evidence/p15.1-clean-26.3-2026-12-27/](../../../evidence/p15.1-clean-26.3-2026-12-27/)、[evidence/p15.1-clean-1.21.11-1.16.5-2026-12-27/](../../../evidence/p15.1-clean-1.21.11-1.16.5-2026-12-27/)、[evidence/p15.1-config-upgrade-2026-12-27/](../../../evidence/p15.1-config-upgrade-2026-12-27/)
- [P14/report.md](../P14/report.md)、[P14/14.1/environment.md](../P14/14.1/environment.md)、[P14/14.4/report.md](../P14/14.4/report.md)
- [P12/report.md](../P12/report.md)、[P13/report.md](../P13/report.md)、[P11/report.md](../P11/report.md)
- [evidence/hud-align-2026-12-25/](../../../evidence/hud-align-2026-12-25/)、[evidence/overlay-latency-2026-12-25/](../../../evidence/overlay-latency-2026-12-25/)、[evidence/p14-alloff-2026-12-25/](../../../evidence/p14-alloff-2026-12-25/)、[evidence/p14-hud-2026-12-25/](../../../evidence/p14-hud-2026-12-25/)、[evidence/p14-long-2026-12-26/](../../../evidence/p14-long-2026-12-26/)、[evidence/p14-long-control-2026-12-26/](../../../evidence/p14-long-control-2026-12-26/)、[evidence/p14-anchor-26.3-2026-12-26/](../../../evidence/p14-anchor-26.3-2026-12-26/)、[evidence/p14-anchor-1.16.5-2026-12-26/](../../../evidence/p14-anchor-1.16.5-2026-12-26/)、[evidence/fabric-hud-1.21.11-2026-12-26/](../../../evidence/fabric-hud-1.21.11-2026-12-26/)
