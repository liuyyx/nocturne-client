# P10 · 与世界同步的显示（本机 Forge 1.8.9 范围 PASS）

范围：Linux Niri/XWayland 1280×800 输出、Forge 1.8.9 离线单人副本、Java 8、原版计分板。纯模型在 `probe/world/`，宿主反射适配与帧内绘制在 `probe/forge189/WorldOverlay.java`。Fabric 1.14.4/1.21.1/26.3/26.4 多步轨迹与矿石回归已真机 PASS（见下）；其余 Fabric 版本未逐版本真机、Windows/macOS 未接线，交 P12；不能把本页当作全线版本通过。

## 构建与复跑

- 宿主构建：`probe/forge189/run.sh --markers` 用 Java 8 编译 `Probe`、`Settings`、`Markers`、`ReferenceProjection`、`FrameLog`、`world/*`、`WorldOverlay` 并生成模组 jar；探针配置 `NOCTURNE_WORLD=1`，模块选择 `NOCTURNE_WORLD_FEATURES=names,esp,traj,ore`（可单独省略），名字颜色 `NOCTURNE_TAG_COLOR`，轨迹预览 `NOCTURNE_TRAJ_KIND/POS/MOTION`，矿物筛选 `NOCTURNE_ORE_FILTER`。
- 纯逻辑检查：`javac -d /tmp/worldtest-check probe/world/*.java && java -ea -cp /tmp/worldtest-check nocturne.world.WorldFeaturesTest` → `WorldFeaturesTest passed: 89 checks`（[world-tests.log](world-tests.log)）；源码/日志摘要见 [world.sha256](world.sha256)。
- 现场键位：`Z` 名字，`X` 可见框，`B` 轨迹，`C` 矿物，`V` 切换矿物筛选。所有截图均为原生游戏窗口 F2/隔离桌面采集，没有静态预览替代。

## 10.1 PASS · NameTags

- 固定、同名、长名、绑定：`P10:Same` 两个盔甲架在 0.5/2.5,4,6.5，各自标签与框绑定；`P10:LongName0123456789` 全名显示；`P10:Fixed` 保持原位（[01-world-all.png](01-world-all.png)、[02-longname.png](02-longname.png)）。标签文本去掉测试前缀 `P10:`；`WorldOverlay.livingName` 在名字开启时取消 `P10:*` 原版名牌，截图只有一套自定义标签。
- 移动：新实体 `P10:MovingX` 从 -2.0 传送到 -0.8（`/tp` 成功日志在 [world-combined.log](world-combined.log)），标签/框随实体移到新位置，旧位置无残留（[15-moving-before.png](15-moving-before.png)、[16-moving-after.png](16-moving-after.png)）。
- 颜色、字号：`NameTagStyle.parseColor` 与 50%–200% 夹紧/字号计算由 89 项测试覆盖（200% 时 `fontHeight=32`、`labelTop=56`）；渲染每帧由 `tagFactor()` 取 `Settings.nameScale`，`NOCTURNE_TAG_COLOR=ff4040` 的红色标签与框现场见 [09-red-scale200.png](09-red-scale200.png)，重进世界后的红色复核见 [12-reentered.png](12-reentered.png)。
- 近远/遮挡：近距 `P10:Near`（-0.5,4,2.5）与远距 `P10:Far`（0.5,4,8.0）场景可见；半遮挡 `P10:PartialX` 中心视线被石柱挡住但边缘可见，标签和框仍按目标绑定显示（[18-partial-occluded.png](18-partial-occluded.png)，[partial-occlusion.log](partial-occlusion.log)）；全遮挡 `P10:HiddenX` 在墙后 0.5,4,10.5 不显示（[17-hidden-partial.png](17-hidden-partial.png)）。
- 退出/重进不残留：返回标题后特征与标签全部清除，再进世界由新世界状态重建（[11-left-world.png](11-left-world.png)、[12-reentered.png](12-reentered.png)；[game5.log](game5.log) 记录 `world left; cleared world features` 与 `world entered; marks reset`）。
- 急转量化：见下方联合 P00，标签/框误差与故障反例全部通过。

## 10.2 PASS · ESP2D

- 只画可见目标细框：`WorldOverlay.visibility` 从 9 个采样点做视线检测，`Esp2D.renderable` 只允许 `VISIBLE`；`OCCLUDED`、`UNKNOWN` 不画。全遮挡 `P10:HiddenX` 无框，半遮挡 `P10:PartialX` 有框（[17-hidden-partial.png](17-hidden-partial.png)、[18-partial-occluded.png](18-partial-occluded.png)）。
- 屏幕四边裁剪、完全离屏、零宽、NaN、近镜头整屏拉伸：`Esp2D.clip` 测试拒绝离屏、零宽、非有限、超大跨度与同时覆盖全视口的框（[WorldFeaturesTest.java](../../../probe/world/WorldFeaturesTest.java) 的 `esp()`，89 项检查通过）。
- 镜头背后/离开视野不遗留旧框：每帧从实体列表重算，不缓存上一帧框；`WorldOverlay.render` 中 `bounds == null` 直接跳过；近距地板视角截图见 [10-teleport-floor.png](10-teleport-floor.png)。
- 与标签同时开启的 P00 通过（下方联合结果）；`X` 独立关闭/开启见 [switch-esp-off.png](switch-esp-off.png) 与 [game5.log](game5.log) `world feature esp=false/true`。

## 10.3 PASS（1.8.9 雪球实机；其余为本机模型）

来源支持的 1.8.9 投掷物：`ARROW`、`SNOWBALL`、`EGG`、`ENDER_PEARL`；模型 `Trajectory.Kind` 参数为 arrow drag 0.99/gravity 0.05，雪球/蛋/末影珍珠 drag 0.99/gravity 0.03。纯模型测试同时覆盖 arrow、pearl 与 10 次确定性重复；雪球做真机固定场景对照。

| 场景 | 预览（当前构建） | 10 次游戏记录 | 首次碰撞面 | 落点误差 |
|---|---|---|---|---|
| 空地 | `axis=Y ticks=10 x=0.5000 y=4.0000 z=-2.0366`（[traj-open.log](traj-open.log)） | 10/10 相同 `(0.5000,4.0617,-1.6179)`，ticks=11 | Y（地面） | 0.4232 格 |
| 近墙 | `axis=Z ticks=8 x=-5.5000 y=5.1077 z=9.0000`（[traj-wall-final.log](traj-wall-final.log)） | 10/10 相同 `(-5.5000,5.1766,8.9314)`，ticks=7 | Z（墙 z=9 面） | 0.0972 格 |
| 高低差 | `axis=Y ticks=18 x=0.5000 y=4.0000 z=-3.6985`（[traj-height.log](traj-height.log)） | 10/10 相同 `(0.5000,4.2305,-3.5575)`，ticks=17 | Y（地面） | 0.2702 格 |

- 三次固定场景均为确定性样例，10 次首次碰撞面与末位置完全一致，误差均 ≤ 0.5 格；预览可见 [13-traj-wall-preview.png](13-traj-wall-preview.png)。
- 提前取消 10 轮：`B` 关闭轨迹后同一帧记录 `world feature traj=false preview cleared`；再开 `traj=true` 后于下一预览就绪帧重新计算。 [world-combined.log](world-combined.log) 实际记录 `traj=false preview cleared` 10 次、`world feature traj=true` 10 次、`traj preview` 11 次（初始 1 次 + 10 次重算）；关闭画面见 [switch-traj-off.png](switch-traj-off.png)。`Trajectory.Preview.cancel()` 的 10 轮纯测试断言 `active=false`、`result=null`、`kind=null`（[world-tests.log](world-tests.log)）。

### Fabric 多步轨迹补充（2026-12-27）

- Fabric 26.3（`evidence/phase1-263-traj-fix-2026-12-27/`）：MISS 过滤修复后雪球 `ticks=5`、`ticks=0` 0 次、终点框、cleared；worldOre 遮挡回归 marks 4→3→4；KillAura/HUD names 回归 PASS。
- Fabric 1.21.1（`evidence/phase1-1211-traj-fix-2026-12-27/`）：雪球 `ticks=5`、`ticks=0` 0 次、终点框、cleared；worldOre marks 1→0→1；无异常。
- Fabric 26.3 弓+箭（`evidence/phase1-263-fullinv-bow-2026-12-27/`）：持弓 `kind=ARROW ticks=2`、`ticks=0` 0 次、终点框、cleared；未拉弓/未实际发射/不消耗箭。
- Fabric 26.4（`evidence/phase1-264-traj-fix-2026-12-27/`）：雪球 `ticks=5`、`ticks=0` 0 次、终点框、cleared；worldOre 遮挡 marks 4→3→4；KillAura 4 次真实伤害；未测弓箭/GUI。
- Fabric 1.14.4（`evidence/phase1-1144-traj-fix-2026-12-27/`）：MISS 修复后雪球 `ticks=5`、`ticks=0` 0 次、终点框、cleared；worldOre marks 1→0→1；HUD names ack；无 `frames.jsonl`/无产品异常；未启动 GUI/未测 KillAura。
- MISS 修复已真机覆盖 1.14.4/1.21.1/26.3/26.4（1.21.2 复用 1.21.1、26.4 复用 26.3 bindings）。
- 未覆盖：其余 Fabric 版本未逐版本真机、1.14.4 本次未测 KillAura/GUI、26.4 未测弓箭/GUI、拉弓/发射消耗箭。

## 10.4 PASS · 可见矿物

- 1.8.9 矿物目录：煤、铁、金、钻石、红石（含点燃变种 block id 74）、青金石、绿宝石、下界石英，共 8 项；`OreCatalog.ore(54)` 箱子、`173` 煤炭块、`41` 金块返回 null，容器/非矿物不进入验收（[OreCatalog.java](../../../probe/world/OreCatalog.java)、`WorldFeaturesTest.ores()`）。
- 现场场景：裸露煤/铁/金/钻石矿在 [01-world-all.png](01-world-all.png) 中分别标出；左侧箱子不标。盖住矿石后标记 4→3，移开覆盖恢复 4，删除矿石 4→3，重新放置 3→4（[game3.log](game3.log) `ores filter=all marks=...`，截图 [05-ore-covered.png](05-ore-covered.png)、[06-ore-uncovered.png](06-ore-uncovered.png)、[07-ore-removed.png](07-ore-removed.png)、[08-ore-reloaded.png](08-ore-reloaded.png)）。
- 筛选切换：`V` 依次 diamond→coal→none→gold→all，日志 marks 分别 1（钻石）→1（煤）→0→1（金）→4（全部）（[game5.log](game5.log)，截图 [filters/](filters/) 及 [switch-ore-off.png](switch-ore-off.png)）。
- 完全封闭/不可见：`VisibleOres` 同时要求六面至少一面非不透明且射线首个命中块就是该矿石；`game3.log` 封闭后 `marks=0`；纯测试覆盖封闭铁矿即使筛选包含也不标、视线被挡全部清除、空筛选/null 视图清除旧标记、删除/重载（[world-tests.log](world-tests.log) 89 checks）。退出世界清除与重进重建见 [11-left-world.png](11-left-world.png)、[12-reentered.png](12-reentered.png)。

## 独立开关、联合运行、P00 与计分板

- 四项独立开关：`game5.log` 实际记录 `names=false/true`、`esp=false/true`、`ore=false cleared/true`、`traj=false preview cleared/true`；对应 [switch-names-off.png](switch-names-off.png)、[switch-esp-off.png](switch-esp-off.png)、[switch-ore-off.png](switch-ore-off.png)、[switch-traj-off.png](switch-traj-off.png)。
- 联合运行：`NOCTURNE_WORLD=1` 日志 `world enabled features=names,esp,traj,ore`；全开场景 [01-world-all.png](01-world-all.png)、[14-combined-scoreboard.png](14-combined-scoreboard.png) 与原版 sidebar/聊天/快捷栏同屏，三类原版元素均未被覆盖或改动。
- 重跑 P00（全开世界叠加）：`probe/score_frame_log.py` 结果 [p00-combined-normal.json](p00-combined-normal.json)：
  - 4792 帧，可见 4711 帧，运动可见 1223 帧；`camera_frame_mismatch=0`、`cross_world_id_errors=0`、`occluded_false_positives=0`；
  - `p95_1080=0.6211px`，`max_1080=0.6937px`，`motion_p95_1080=0.6638px`，`angular_speed_max=1071.5`，`pass=true`。
  - 故障反例：`previous-camera` 与 `offset-8` 均 `pass=false`（[p00-combined-previous-camera.json](p00-combined-previous-camera.json)、[p00-combined-offset-8.json](p00-combined-offset-8.json)）。
  - 急转：`turns.py` 结果 `left=73, right=71, pass=true`（[p00-combined-turns.json](p00-combined-turns.json)，[p00-combined-scored.jsonl](p00-combined-scored.jsonl)）。
  - 说明：P00 采集前先做计分板输入；既有 `Probe` 的 `N` 键监听会被聊天中的字母 `n` 触发，切走标签开关，因此计分取计分板输入完成后的 4792 帧段（同一进程、同一世界叠加全开），不是跳过评测。计分板现场截图与原始启动日志见 [14-combined-scoreboard.png](14-combined-scoreboard.png)、[p00-combined-launch.log](p00-combined-launch.log)。

### R3 共享 WorldPresenter 双宿主回归（2026-12-27）

- Forge 1.8.9（`evidence/r3-world-final3-2026-12-27/forge/summary.md`）：强制重建产品 jar `289967 B` / sha256 `24be496533076fb9f8fd53beefb3d4af336e901b67871eebc92996d3b744300f`，含 `WorldOverlay`/`WorldPresenter`/`WorldCapabilities$TickDriver`/`ScanOrigin`；入世预设 `worldOre=true` 仅输出单行 `world feature ore=true`，无重复清理；动态放矿/遮挡/还原 marks `1→0→1`；轨迹关闭仅一条 `world feature traj=false preview cleared`；离世 `world left; cleared world features`、重进恢复 active 且 `worldOre=false/true` 可工作、marks=1；paused/title 截图齐全；无 `frames.jsonl`/FATAL/`world render unavailable`；第二轮末尾脚本 4 连发 request 的 revision 竞态（`Unsupported version or invalid setting`）非产品异常。
- Fabric 1.21.1（`evidence/r3-world-final3-2026-12-27/1211/summary.md`）：强制重建 `probe.jar 259710 B` / sha256 `15f60b12d26ad5b78aacdec7e4eb562d7549535c0a7be0b94432477752e8b846`；`worldOre` smoke `ores filter=all marks=1 [5,102,0=diamond]`、`ore=false cleared` 单行；`traj preview kind=SNOWBALL axis=y ticks=32` 与 `worldTraj=false` 仅一条旧 Fabric 文案 `traj preview cleared (disabled)`；names ack `names 6 true | active`；无 `frames.jsonl`/FATAL/`world render unavailable`/`world tick unavailable`；启动 Exception 18 为既有离线认证/publickeys/assets/Narrator 告警。
- 覆盖边界：Fabric 侧未实际投掷雪球/straj、未测 names/ESP 截图；Forge 第二轮为省时未重复 F5/straj；两者未测多矿石/多实体/长时稳定；隔离桌面第一轮自行停止根因未定位（改用 `desktop keep` 后稳定）。`WorldPresenterTest` 与离线构建结果见 `/tmp/nocturne-r3-finalize/`（临时日志非永久证据）。

## 版本差异与未覆盖（交 P12）

| 版本 | 本轮状态 | 已知/待核对差异 |
|---|---|---|
| Forge 1.8.9 | PASS（本机全部现场） | 8 种矿物，含红石点燃变种；投掷物 4 类模型 |
| Fabric 1.16.5 | NOT WIRED / UNKNOWN | 无 `WorldOverlay` 适配；`OreCatalog.supportNote("1.16.5")` 返回 `UNKNOWN`；1.16 起下界金矿/远古残骸等需在版本表核对 |
| Fabric 1.21.11 | NOT WIRED / UNKNOWN | 同上；铜矿、深板岩矿变种（1.17 起）与新版宿主投影/世界渲染事件需补接入 |
| Fabric 26.3 | NOT WIRED / UNKNOWN | 同上；版本映射与投掷物/矿物数据需按该版本数据确认，不能沿用 1.8.9 数字 id |

- 其余未覆盖：Windows/macOS、其他分辨率/平台；轨迹仅雪球做真机固定场景，arrow/egg/ender pearl 仅有纯模型支持与测试（真实游戏落点交 P12）；半遮挡截图中的单石柱为测试布置，真实复杂遮挡/可见性 UNKNOWN 场景由 `Esp2D.renderability` 拒绝显示。
- 本机未接入最终发布模组，仅探针 `probe/forge189/`；P12 做全版本最终接入与联调。
