# Forge 1.8.9 R3 Scaffold 共享迁移真机验证汇总（2026-12-28）

## 最终结论：PASS（限定范围）
- 最终 jar：`/tmp/nocturne-r3-scaffold4/forge-game/mods/nocturne-probe.jar`，**341175 B**，sha256 `b0d4bffc0e7651328c19be48180d28bb2aad917f2cbffd71ed15cbccb2905185`；最终代码与 `forge-fix3/` 运行 jar 一致。
- 共享产品路径 PASS：Forge 1.8.9 `settings != null` 由 `ScaffoldOverlay` 委托共享 `ScaffoldPresenter`，`ScaffoldBindings` 实现能力；日志来自 `ScaffoldBindings:info/slot`，无旧 `ScaffoldOverlay:place` 双写。
- 黑名单最终修复：`ScaffoldBindings.slot()` 优先使用 Forge `Block.field_149771_c`（`RegistryNamespaced`）经 `func_177774_c(Object)` 取得 `ResourceLocation`（如 `minecraft:glass_pane`）生成 canonical blockName；registry 不可用时回退 `normalizeBlockName`（剥离 `.name`/`tile.`/`minecraft:`，camelCase→snake_case，1.8.9 别名）。`NOCTURNE_SCAFFOLD_DEBUG` 仅在非空时输出 `[Nocturne] scaffold slot debug index=<i> raw=<raw> norm=<normalized> block=<class>`，默认静默。
- `forge-fix3/` 真机 PASS：
  - slot0=`glass_pane` → debug `raw=tile.thinGlass norm=glass_pane block=net.minecraft.block.BlockPane`（registry 归一）；跳过 slot0，选择 slot1=`stone`：`scaffold place x=-1 y=100 z=0 slot=1 before=5 after=4 ok=true placed=1`，`/testforblock` 为 stone。
  - 仅 glass_pane 时 `state=no_material`、runtime `no-material`、无 `scaffold place`，目标保持 air。
  - 关闭 `scaffold=false` → `enabled=false`/`state=disabled`，热键栏选中恢复到 slot3；无旧路径双写、`FATAL`/`Exception`/`frames.jsonl` 均 0。

## 轮次与失败历史
1. `forge/`（初测 jar 338194B/sha `e1515c68…`）：共享路径/启用/放置（yaw90/yaw180 stone）/暂停/离世重进/槽位恢复 PASS；黑名单 FAIL（slot0=`glass_pane` 被选中并放置，发现 `tile.glassPane`/`.name` 名称归一缺陷）。
2. `forge-fix/`（jar 339864B/sha `e5d5d323…`）：新增归一化+别名，仍 FAIL（`glass_pane` 仍被选中，仅黑名单物未进入 `no_material`）。
3. `forge-fix2/`（jar 339920B/sha `2932faf9…`）：剥离 `.name` 后仍 FAIL（现场实际 raw=`tile.thinGlass`，未命中 `glass_pane`）。
4. `forge-fix3/`（jar 341175B/sha `b0d4bffc…`）：改用 registry ID 优先，PASS（跳过 `glass_pane`、仅黑名单物 `no_material`、关闭恢复槽位、无旧路径/异常/frames）。

## 离线验证（最新源码，日志 `/tmp/nocturne-r3-scaffold4/`）
- `ScaffoldBindingsTest` 71 checks、`ScaffoldTest` 37 checks、`ScaffoldPresenterTest` 109 checks PASS。
- Forge 产品 Java 8 构建 341175B/sha `b0d4bffc0e7651328c19be48180d28bb2aad917f2cbffd71ed15cbccb2905185`；Forge probe_only 代表 1.10/1.9/1.21.9 core 编译 PASS；13 个 Fabric ready 构建 PASS；`targets.py validate --all` 103、`targets_test.py` 13、`bash -n`、`git diff --check` PASS。
- `ScaffoldBindingsTest` 覆盖 registry 回退用的 `.name`/camelCase/别名/未知名/前缀/默认黑名单映射；`ScaffoldPresenterTest` 覆盖配置/启用/黑名单/四向/延迟/槽位恢复/暂停/离世/世界切换/非单人/日志 runtime 去重。

## 证据路径
- `evidence/r3-scaffold-2026-12-28/forge/`：初测 PASS 范围 + 黑名单 FAIL 现场。
- `evidence/r3-scaffold-2026-12-28/forge-fix/`：第一修复轮 FAIL。
- `evidence/r3-scaffold-2026-12-28/forge-fix2/`：`.name` 修复轮 FAIL。
- `evidence/r3-scaffold-2026-12-28/forge-fix3/`：registry ID 最终修复 PASS（含 debug 日志 `NOCTURNE_SCAFFOLD_DEBUG=1`）。

## 未覆盖项
- yaw0/yaw270 方向放置未真机；四向仅覆盖 yaw90/yaw180（前序 `forge/`）。
- 其他黑名单项（`iron_bars`/`chest`/`tnt` 等）及除 `glass_pane` 单项外的 `no_material` 组合未逐项真机。
- 毫秒级 `scaffoldDelay` 未精确测量（仅秒级/下限确认）；`scaffoldDelay` 随机延迟未测。
- legacy `settings==null` 旧 `ScaffoldOverlay` 路径未真机回归；GUI 设置路径未使用（采用 state/request 串行），GUI 设置修改未测。
- 本汇总不改变 P12.3 非 PASS、P15.2 PARTIAL、P14.3 FAIL 结论；不得报告 `PROJECT_COMPLETE`。
