# R5.3 模块故障隔离/恢复 真机无回归 Smoke（2027-01-01）

## 结论
- **A. Forge 1.8.9 产品路径：PASS（世界内 + 离世重进/重新进入 smoke；NameTag 文字逐项仍未在本轮截图中直接目击，见 A 节）**
- **A-l. Forge 1.8.9 legacy/fixture 路径：PASS**
- **B. Fabric 1.21.1 产品路径：PASS**（含离世重进；request/ack 走等价 request 文件协议）
- **C. Fabric 26.3 基础 smoke：PARTIAL**（进世界、HUD 可见、无异常；未发设置请求、无近处实体名称标签直接目击）

> **重要边界**：本轮真机只做**无回归 smoke**，产品正常路径没有故障注入入口，**未注入任何模块异常**。
> ModuleRuntime.Recovery（EXPLICIT/NEXT_TICK 策略、`recoverDue()`、InventoryRuntime 显式 inventory 策略、fault 日志去重/自动恢复）的语义由离线确定性测试（ModuleRuntimeTest / ModuleCatalogTest 等）覆盖，**不宣称真机故障恢复 PASS**。

## 环境与约束
- 全程仅使用隔离桌面 `mcp-niri_cua_isolated`（`desktop status/running/stopped`、`launch`、`screenshot`、`click`、`key`、`type`、`xdotool` 均只作用于 `/tmp/niri-cua-*` 隔离 X/Wayland 显示 `:3`/`wayland-1`），未使用宿主 `mcp-niri_cua` 或宿主桌面。
- 未修改产品源码，未 commit/push；所有 state/存档副本位于 `/tmp/r53-verify/`，未触碰用户真实存档/state；R5.2 证据目录只读参考未被覆盖。
- 测试结束已 `desktop --action stop`，最终 `{"state":"stopped"}`；无残留 Minecraft/Forge/Fabric/gui/java 测试进程。
- 被重启中断的 Forge 进程由 `desktop stop` 清理后继续，已有截图/日志保留未删。

## 产物校验
| 产物 | 大小 | sha256 | 期望/核对 |
|---|---|---|---|
| `/tmp/nocturne-r5.3/forge-game/mods/nocturne-probe.jar`（复制到 `/tmp/r53-verify/forge-game/mods/`，mtime 置未来防重建；复校一致） | 450083 B | `3ed77e5dd618b312f0bdd4de5445b02cbc45425becc4c6d80a089a79e1d514d8` | 与期望一致 |
| `/tmp/nocturne-r5.3/fabric/1.21.1-probe.jar` | 310557 B | `7a14218435a5f69bc72e125069d3b26c6eb8f522a27254fd1cb09eb42ee7cb28` | 记录；与缓存 `~/.cache/nocturne-fabric-p00/1.21.1/probe.jar` 一致 |
| `/tmp/nocturne-r5.3/fabric/26.3-probe.jar` | 307245 B | `d8c611ebede9a1e26b9ffc6a219e121bd3e59566ec1e3c27eb02d4b9f6b7ad0b` | 记录 |

记录文件：`jars.sha256`。

## A. Forge 1.8.9 产品路径（PASS）
启动（隔离桌面内）：
```
DISPLAY=:3 XAUTHORITY=$d/Xauthority NOCTURNE_SOFTWARE_GL=1 \
NOCTURNE_STATE=/tmp/r53-verify/forge-state NOCTURNE_GUI_STATE=/tmp/r53-verify/forge-state \
NOCTURNE_GAME_DIR=/tmp/r53-verify/forge-game \
env -u NOCTURNE_FRAMES -u NOCTURNE_FIXTURE -u NOCTURNE_HUD -u NOCTURNE_WORLD -u NOCTURNE_STEALER \
bash probe/forge189/run.sh --product
```
（`forge/launch.json`、`forge/launch-out.json`；无 GUI，等价 request 协议：预置 `runtime=53a3a000-0000-4000-8000-000000000001` 与真实 GUI 同一 wire 字段，`hello=55355678604501` 由客户端写出。）

已实测：
- 隔离点击 Title → Singleplayer → Reference → Play Selected World 进入单人世界（日志 `joined the game`、`world feature`/`hud layout loaded defaults`，截图 `08-ingame.png`）。
- **request/ack/runtime 状态**（原始记录 `forge/state/forge-requests.json`、`forge/state/ack-names-1.txt`、`forge/state/request`、`ack`、`runtime`、`hello`）：
  - `names 1 true` → `ack` 首行精确匹配、第二行 `active 55693178426411`；日志 `[Nocturne] world feature names=true`，ArrayList 出现 `Name Tags`。
  - `nameScale` 175/55、`worldEsp`、`hudTarget/hudArrayList/hudKeystrokes/hudPotions/hudNotifications/hudInventory`、`worldTraj`、`worldOre`、`killAura` 均 `ack` 首行匹配 + `active ...`；`scaffold 13 true` → `no-material ...`（预期状态令牌）；`stealer 14 true`、`invManager 15 true` → `idle ...`；`killAura 16 false` → `ack` 第二行仅时间戳（Applied 语义），日志 `killaura enabled=false state=disabled`。
- 模块正常行为（`forge/client.log`）：
  - `killaura state=active`，对真实 Pig（id=253）记录 `target ... distance=2.96`、`attack` 与 `damage id=253 health=9.0`（真实命中）。
  - `scaffold enabled=true` / `state=no_material`、`stealer enabled=true`、`invmanager enabled=true`、`world feature esp=true`、`traj=true`、`ore=true`、`ores filter=all marks=0`。
  - HUD 通知 `active=1..7` 逐步衰减到 `hud notices cleared`；`hud inventory occupied=2 total=5`。
  - 截图 `09-modules-enabled.png` 可见 HUD/ArrayList（Trajectories、Name Tags、Scaffold、Kill Aura）与轨迹预览；`17-pig-names-55.png` 可见中心实体 ESP 方框。
- 日志检查（`forge/client.log`，247 行）：`module fault` 0、`FATAL` 0、`IllegalStateException` 0、`tick fault` 0、`NullPointerException` 0、`Exception` 0、`Settings must be used` 0、`world render unavailable` 0、`names failed` 0。
- 测试输入问题（非产品缺陷）：隔离 XWayland 下 `xdotool`/`mcp type` 对部分字符（大写/`@`/个别数字）会错键，未能稳定完成额外 `/summon`、`/tp` 精确输入；尝试过程仅产生既有环境告警，未出现模块/运行时异常。

### A2. Forge 离世重进 / enter-leave 补充验证（PASS）
补充运行（同 `/tmp/r53-verify/forge-game`、同 `forge-state`、同 sha 的 Forge 产品 jar；日志 `forge/client-rejoin.log`，启动 `forge/launch-rejoin.json`、`forge/launch-rejoin-out.json`，状态 `forge/state-rejoin/`，截图 `forge/rejoin-*.png`）：
- 启动即读取保留的 `request=1 53a3... nameScale 17 55`；进入同一 Reference 世界后日志 `[Nocturne] world enabled features= scale=55 color=22ffdd`，证明既有 nameScale 请求被重新应用（`hello` 更新为 `57335690947984`，`runtime=53a3a000-0000-4000-8000-000000000001` 不变）。
- 进入世界后通过等价 request 协议启用 `names`、`worldEsp`、`worldTraj`、`worldOre`、`hudTarget/ArrayList/Keystrokes/Potions/Notifications/Inventory` 及 `nameScale 18 55`（逐条 `ack` 首行匹配 + `active`，记录 `forge/state-rejoin/requests.json`）；日志 `world feature names=true`/`esp=true`/`traj=true`/`ore=true`、`hud notices cleared`；截图 `rejoin-04-ingame.png` 可见 HUD/ESP/ArrayList。
- Pause → Save and Quit to Title：`ack` 立即变为 `nameScale 18 55\nnot-ready 57469070669071`；日志顺序 `Saving worlds` → `Stopping server` → `world left; cleared world features` → `hud left world: cleared target/inventory` → `world feature names=false` → `killaura/scaffold world changed`（应用状态安全复位）；截图 `rejoin-06-title.png`。
- 重新选择同一 Reference 世界进入：`ack` 恢复 `nameScale 18 55\nactive 57547352828091`；日志 `world feature names=true`、`world entered; marks reset`、`hud keystrokes focused=true`、`hud inventory occupied=2 total=5`、`ores filter=all marks=0`，`hello` 保持本次运行值；截图 `rejoin-10-ingame.png` 可见 HUD（Keybinds/Potions/Inventory/Keystrokes/ArrayList 含 ESP、Ore ESP）与 ESP 线条。
- 日志检查（`forge/client-rejoin.log`，182 行）：`module fault` 0、`FATAL` 0、`IllegalStateException` 0、`tick fault` 0、`NullPointerException` 0、`Exception` 0、`Settings must be used` 0、`world render unavailable` 0、`names failed` 0；`recoverDue` 无异常输出；enter/leave 顺序如上无异常。

未覆盖/限制：
- NameTag 文本标签未在本轮任何截图中直接确认（仅有 `world feature names=true` 日志、`nameScale` ack/`scale=55` 日志、ArrayList `Name Tags` 与 ESP 方框）；R5.2 已对同渲染路径做过 175/55 视觉验证，R5.3 未改渲染语义。
- nameScale 在 Forge 侧无独立日志（不像 Fabric 打印 `nameScale 175 fontHeight 16`），由 ack 与 `world enabled features= scale=55` 确认生效。

## A-l. Forge 1.8.9 legacy/fixture（PASS）
启动：不设置 `NOCTURNE_STATE/NOCTURNE_GUI_STATE`，`NOCTURNE_HUD=1 NOCTURNE_WORLD=1`，独立 `/tmp/r53-verify/legacy-game` 与 Reference 副本（脚本 `/tmp/r53-verify/legacy-run.sh`，日志 `forge/legacy-client.log`）。
- 进入世界：`[Nocturne] hud enabled`/`world overlay registered` 在产品模式之前，日志 `hud inventory bound`、`world enabled features=names,esp,traj,ore scale=100 color=22ffdd`、`hud layout loaded defaults`、`hud keystrokes focused=true`（截图 `legacy-05-ingame.png`）。
- F8 归位：按住 F8 ~450ms → `[Nocturne] Fixture reset requested`、`Teleported NocturneTest to 0.5, 4.0, 0.5`（截图 `legacy-06-f8.png`）。
- 日志检查（`legacy-client.log`，120 行）：`FATAL` 0、`Exception` 0、`NullPointerException` 0、`IllegalStateException` 0、`Settings must be used` 0、`tick fault` 0、`module fault` 0、`names failed` 0；legacy 路径未实例化 Settings。
- 操作过程中进入过 Realms 连接提示（隔离环境离线，`Couldn't connect to realms`），已关闭并按 R5.2 方式点选进入单人世界，不影响结果。

## B. Fabric 1.21.1 产品路径（PASS）
启动：隔离桌面内 `NOCTURNE_STATE=/tmp/r53-verify/fabric-state TEST_SAVE=/tmp/r53-verify/fabric-save/Reference PROBE_JAR=/tmp/nocturne-r5.3/fabric/1.21.1-probe.jar PROBE_QUICKPLAY=1 PROBE_GUI_SCALE=1 bash probe/fabric/run.sh ~/.cache/nocturne-fabric-p00/1.21.1`（`fabric/launch.json`；等价 request 协议 `runtime=53a3a000-0000-4000-8000-000000000002`，`hello=56758726846136`）。
- 进入世界：`NocturneTest joined the game`、`nameScale 100 fontHeight 9`、`hud layout loaded defaults`（截图 `02-modules-enabled.png` 可见 HUD ArrayList、Target HUD、Inventory、Keystrokes）。
- request/ack（`fabric/requests.json`）：`names 1 true`→`active`、`nameScale 2 175`→`active`、`worldEsp`、`hudTarget/ArrayList/Keystrokes/Potions/Notifications/Inventory`、`worldTraj`、`worldOre`、`killAura`、`scaffold`（`no-material`）、`stealer`（`idle`）、`invManager`（`idle`）全部 `ack` 首行精确匹配且第二行状态令牌符合预期。
- 日志：`nameScale 175 fontHeight 16`、各模块 `enabled=true`；`killaura state=active` 且重进后出现真实 `killaura damage id=183 health=8.0/6.0`；HUD 通知逐级衰减到 `hud notices cleared`。
- 离世重进：Pause → Save and Quit to Title（`ack` 变为 `invManager 15 true\nnot-ready ...`，日志保存完成），重新选 New World 进入：`ack` 恢复 `idle ...`，日志 `joined the game`、`nameScale 100 fontHeight 9` 后重新应用 `nameScale 175 fontHeight 16`、`world feature ore=true`、`killaura state=active`、`scaffold state=no_material`；截图 `07-ingame-rejoined.png` 可见 HUD（ArrayList: Inventory Manager/Cheat Stealer/Trajectories/Name Tags/Scaffold/Kill Aura、Target HUD、Keystrokes）。
- 日志检查（`fabric/client.log`，304 行）：`module fault` 0、`FATAL` 0、`IllegalStateException` 0、`tick fault` 0、`NullPointerException` 0、`Settings must be used` 0、`world render unavailable` 0、`names failed` 0。`Exception` 相关行 10 条均为既有离线/资源环境告警（缺资源对象图标 `NoSuchFileException`、`Narrator` flite 缺失、离线 Realms/auth），与 R5.2 一致。
- 未覆盖：未启动 `--overlay` GUI，未验证焦点/Right Shift 显示隐藏；未在近处生成实体直接目击名称标签文字（`nameScale 175 fontHeight 16` 日志与模块状态已确认）。

## C. Fabric 26.3 基础 smoke（PARTIAL）
启动：`PROBE_JAR=/tmp/nocturne-r5.3/fabric/26.3-probe.jar`、`TEST_SAVE=/tmp/r53-verify/f26-save/Reference`、`PROBE_QUICKPLAY=1`、`NOCTURNE_STATE=/tmp/r53-verify/f26-state`、Java 25（`fabric26/launch.json`）。
- 旧版存档升级：在隔离桌面点击 “I Know What I'm Doing!” → “Yes” 加入世界（修改仅发生在临时副本 `f26-save`）；日志 `NocturneTest joined the game`、`killaura world changed`/`scaffold world changed`（`fabric26/client.log` 290 行）。
- 截图 `04-ingame.png` 可见 HUD（Target HUD/Inventory/Keystrokes 等）。
- 日志：`module fault` 0、`FATAL` 0、`IllegalStateException` 0、`tick fault` 0、`NullPointerException` 0、`Settings must be used` 0、`world render unavailable` 0；`Exception` 相关 16 条为既有环境告警（缺资源对象、离线 auth/Realms 401、Narrator、icon 等，与 R5.2 同类）。
- 未覆盖：未发设置请求、无 `nameScale`/HUD layout 日志、未在近处生成实体，名称标签渲染未直接目击；仅基础进世界/HUD/无异常 smoke。

## 未覆盖总表（不扩大 PASS）
1. 产品正常路径无故障注入入口；未做真机模块异常注入/恢复验证（由离线 ModuleRuntimeTest/ModuleCatalogTest 覆盖）。
2. Forge 1.8.9 离世重进已补测 PASS；NameTag 文字逐项视觉未在本轮直接覆盖（依赖 R5.2 同渲染路径证据 + 本轮 names=true/scale=55 状态确认）；Fabric 1.21.1 overlay 焦点/Right Shift 未覆盖。
3. Fabric 26.3 仅基础 smoke；未测设置、名称标签、离世重进。
4. 未测物理真机高 DPI、多客户端并发、host 崩溃恢复。
5. 截图受隔离 XWayland 输入工具错键影响，部分尝试命令无效（仅为测试输入问题，非产品故障）。

## 证据清单
- 根：`summary.md`、`jars.sha256`。
- `forge/`：`client.log`、`client-rejoin.log`、`legacy-client.log`、`launch.json`、`launch-out.json`、`launch-rejoin.json`、`launch-rejoin-out.json`、`state/{request,ack,runtime,hello,game.log,forge-requests.json,ack-names-1.txt}`、`state-rejoin/{request,ack,runtime,hello,game.log,requests.json}`；截图 `02-worldlist.png`…`20-pig-summon2.png`、`legacy-01-title.png`…`legacy-06-f8.png`、`rejoin-01-title.png`…`rejoin-10-ingame.png`。
- `fabric/`：`client.log`、`launch.json`、`requests.json`、`state/*`；截图 `02-modules-enabled.png`、`03-pause.png`、`04-title.png`、`05c-worldlist.png`、`07-ingame-rejoined.png` 等。
- `fabric26/`：`client.log`、`launch.json`、`state/*`；截图 `01-state.png`、`02-state.png`、`03-confirm.png`、`04-ingame.png`。
- 隔离桌面最终：`stopped`；无残留游戏/GUI/java 测试进程。
