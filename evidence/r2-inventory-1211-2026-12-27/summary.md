# R2 共享物品栏运行时真机验证 — Fabric 1.21.1（2026-12-27）

## 结论
- **B1 构建/启动：PASS**（当前缓存 jar 含 `InventoryRuntime`）
- **B2 Stealer：部分 PASS / 发现差异** — diamond_sword 完整 PASS；apple 不满足 Stealer 资格（`close reason=no_eligible`、未 take），与 Forge 1.8.9 可取 apple 不一致
- **B3 InvManager：PASS**（plan moves=3 clicks=7，热键栏不变，HUD 快照正确）
- **B4 NameTags/HUD/关闭：部分 PASS** — names 开关、Pig `Entity` 标签、nameScale=100、300 被拒、HUD inventory 快照、InvManager 关闭 disabled；**Save and Quit→重进未执行（时间盒跳过）**

## 环境/命令
- 严格仅隔离桌面：先 `desktop stop` 清理残留；`mcp-niri_cua_isolated launch` 启动（DISPLAY=:3，`/tmp/niri-cua-ln7q1ag8`）；仅隔离桌面输入/截图；未提交 git；未改源码。
- 1.21.1 缓存 jar：`~/.cache/nocturne-fabric-p00/1.21.1/probe.jar`，245937 B，2026-12-27 19:12，sha256 `174a5c738d4e7ddbae9afcb751f565ae5e90d350a2eb535763a66f51004750b2`；`unzip -l` 确认含 `nocturne/InventoryRuntime.class`、`InventoryBindings.class`、`InventoryCapabilities*.class`、`HudPresenter.class`。
- 启动命令：`NOCTURNE_STATE=/tmp/r2-inv-1211/state TEST_SAVE=/tmp/r2-inv-1211/save PROBE_JAR=<cache>/probe.jar PROBE_QUICKPLAY=1 bash probe/fabric/run.sh <cache>/1.21.1`（`env -u WAYLAND_DISPLAY DISPLAY=:3 XAUTHORITY=...`）；无 GUI 进程（不使用 `nocturne-gui`），HUD 由游戏内 `HudPresenter` 渲染（默认 `hudInventory` 开启）。
- 首次启动卡在 Welcome 界面并等待离线认证超时约 2 分钟；点击 `Continue` 后 quickplay 进入 Reference 世界。
- state 协议：先写初始 `request`（`1 88888888-9999-aaaa-bbbb-cccccccccccc names 1 true`）产生 ack；会话 UUID `88888888-9999-aaaa-bbbb-cccccccccccc`。无 GUI 时手工写 `state/runtime` 该会话 UUID 以模拟 bridge marker，之后 ack 第 2 行输出模块 token（`idle`/`active`）。
- 场景：`/fill 5 100 -3 8 100 4 stone`（y=100 平台）、`/tp @s 6.5 101 -1.5 0 10`，箱子 `(6,102,0)`。

## B2 Stealer
- **apple**：`/setblock 6 102 0 chest`、`/item replace block 6 102 0 container.0 apple 1`、`/clear @s`、`stealer=true`（ack `stealer 2 true`），右键开箱日志：
  - `stealer menu open rows=3 title=Chest chestCount=1 invCount=0`
  - `stealer chest slot=0 item=minecraft.apple count=1`
  - `stealer close reason=no_eligible chestCount=1 invCount=0`
  - `stealer chest-after slot=0 item=minecraft.apple count=1`
  - 无 `take`；箱子/背包不变（`02-stealer-after.png`）。**与 Forge 1.8.9 取 apple 行为不一致（见偏差）。**
- **diamond_sword**：`/item replace block 6 102 0 container.0 diamond_sword 1`、`/clear @s` 后重开箱子：
  - `stealer menu open rows=3 title=Chest chestCount=1 invCount=0`
  - `stealer chest slot=0 item=minecraft.diamond_sword count=1`
  - `stealer take slot=0 item=minecraft.diamond_sword name=minecraft.diamond_sword count=1 window=2`
  - `stealer close reason=no_eligible chestCount=0 invCount=1`
  - 截图 `03-stealer-sword.png`：箱子空、HUD inventory 显示 diamond_sword、界面关闭；无异常/FATAL。
- runtime：`stealer=true` 后 ack 第 2 行仅回显时间戳（未写 runtime marker 时 status 为空）；写 marker 后未单独采样 stealer token（`idle`/`active` 采样见下）。

## B3 InvManager（PASS）
- `/clear @s`；`/item replace entity @s container.0 dirt 5`、`container.9 dirt 10`、`container.10 diamond 5`、`container.11 dirt 10`、`container.12 stone 3`；`invManagerDelay=50`、`invManager=true`；按 E 打开生存背包。
- 日志（19:34:19）：
  - `invmanager menu open invCount=33`
  - `before slot=0 dirt:0 count=5 / slot=9 dirt:0 count=10 / slot=10 diamond:0 count=5 / slot=11 dirt:0 count=10 / slot=12 stone:0 count=3`
  - `invmanager plan moves=3 clicks=7 invCount=33`
  - `move index=1/3 clicks=2 slots=11,9`、`move index=2/3 clicks=3 slots=12,10,12`、`move index=3/3 clicks=2 slots=12,11`
  - `sorted moves=3 clicks=7 invCount=33`、`clean invCount=33`
  - `after slot=0 dirt:0 count=5`（热键栏不变）、`slot=9 dirt:0 count=20`、`slot=10 stone:0 count=3`、`slot=11 diamond:0 count=5`
- 截图 `04-inv-before.png` / `05-inv-after.png`：HUD inventory 由 `[5 | 10,5,10,3]` 更新为确认快照 `[5 | 20,3,5]`，与背包界面排序一致，热键栏 dirt×5 不变。
- 关闭：`invmanager stop reason=screen_closed moves=3`；`invManager=false` → `invmanager enabled=false`；随后开背包检查阶段 ack 第 2 行 `idle`（`invManager 10 true`），禁用后无后续计划/写入；最终 ack `invManager 12 false`（raw+req 连发导致 revision 轻微重复，最终值 false）。

## B4 NameTags / 窗口 / 退出重进
- `names=true`、`nameScale=100`：`/summon minecraft:pig 6.5 101 2.5`（首次 `No entity was found` 因 save 内无 Pig，随后召唤成功），`/tp @s 6.5 101 -1.5 0 0`；截图 `06-names-100.png` 见 Pig 及青色自定义标签 `Entity`（未命名实体显示 Entity，无旧双画/vanilla 名牌重叠）。
- `nameScale=300`：日志 `[Nocturne settings/STDERR] IllegalArgumentException: nameScale out of range`，保持 100（`07-names-300-rejected.png`）。
- `names=false`：toast `Name Tags disabled`、标签消失（`08-names-off.png`）；`names=true` 恢复（`09-names-on.png`）；ack `names 17 true` + `active`，runtime 同会话。
- **未执行 Save and Quit→同存档重进**：未验证离世重进后的 names/nameScale、HUD、Stealer/InvManager 旧计划/旧物品残留（时间盒）；该场景在 Forge 1.8.9 R1 已有离世重进证据，Fabric 1.21.1 本轮未覆盖。
- 无 `frames.jsonl`；`FATAL` 0、`world tick unavailable` 0、`world render unavailable` 0；Exception 23 为离线认证 `publickeys` 超时、缺失 assets、Narrator flite、以及预期 `nameScale out of range`；无其他产品异常。

## 未覆盖/偏差
- **apple 资格差异**：Forge 1.8.9 Stealer 取走 apple，Fabric 1.21.1 对 apple 返回 `no_eligible`、不取；diamond_sword 两侧均 PASS。需确认共享 Stealer 模型是否应把 apple 视为可偷物品（或 Forge 1.8.9 旧实现差异）。
- 未测 B4 退出重进/离世重进；未测 A→B 双窗切换与计划中手动改槽；未测 Stealer `idle→active` token 逐项变化（仅日志+握手；修正 runtime marker 后采样到 InvManager `idle`、names `active`）。
- 无 GUI overlay，HUD 为游戏内渲染；未测 GUI 进程与 HUD 交互。
- 未测 nameScale 50/200/150（Fabric 侧仅 100 与 300 拒绝）；单 Pig 样本。

## 证据
`evidence/r2-inventory-1211-2026-12-27/`：
`summary.md`、`launch.log`、`01-stealer-before.png`、`02-stealer-after.png`、`03-stealer-sword.png`、`04-inv-before.png`、`05-inv-after.png`、`06-names-100.png`、`07-names-300-rejected.png`、`08-names-off.png`、`09-names-on.png`、`request`、`ack`、`runtime`、`latency.jsonl`、`hello`。
