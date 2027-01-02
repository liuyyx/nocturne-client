# R5.6 统一库存恢复所有权 真机验证（2027-01-02）

## 结论
- **A. 产物确认：PASS**（Forge 1.8.9 / Fabric 1.21.1 / Fabric 26.3 路径、大小、sha256 与期望完全一致；Forge jar 291 entries、含 `HostInventoryWiring.class`/`ForgeModules.class`/`InventoryRuntime.class`，无测试类/`ModuleHostLoop`/`ProjectileLifecycle`）。
- **B. Forge 1.8.9 产品路径：PASS**（新 jar 进入单人世界、14 项 request/ack（含补发 6 项 HUD）、HUD/ArrayList 截图、Pause→Save and Quit→重进清理/恢复、日志无模块/运行时异常。真机仅无回归 smoke）。
- **C. Forge 1.8.9 `--markers` legacy：PASS**（现场按源列表编译新 probe.jar 启动无异常，进入 Reference 世界/HUD/world fixture，F8 Fixture reset 生效，N 键无异常；**N 视觉切换未确认**）。
- **D. Fabric 1.21.1 产品路径：PASS**（新 jar 进入世界、15 项 request/ack、`nameScale 175 fontHeight 16`、HUD 截图、killAura 真实伤害、Pause→Save and Quit→重进，新 `ModuleHostLoop` `sync/leave/recover` 路径日志正常、无模块异常）。
- **E. Fabric 26.3 基础 smoke：PARTIAL**（进世界升级确认、4 项 request/ack、HUD ArrayList 出现 Name Tags/ESP、无模块异常；**未做离世重进、未做近景实体目击/ESP、未测其余模块**，故只标 PARTIAL）。

> **重要边界（本切片不改的语义与未测项）**
> - 本轮 R5.6 真机仅做**无回归 smoke**：没有在真机注入 `ModuleRuntime` 故障（无法安全注入 FAILED），因此 `HostInventoryWiring.recoverInventoryModules` 的故障恢复分支由离线 `HostWiringTest`（57）等 25 个纯 `-ea` 测试覆盖；真机只确认每 tick 调用路径在正常状态下无异常/无错误日志（日志中无 `module fault`/`tick fault`）。
> - **未验证 multiplayer / inWorld 语义**（本切片未改，本轮仅单人世界）。
> - Forge/Fabric 的 Stealer/InvManager 仅验证启用、ack、runtime idle、离世 enabled=false/重进 enabled=true 及无 fault，**未做实际箱子/背包交互**。
> - 未做性能/帧时/内存对比，未测其它 Fabric/Forge 版本，未测 Forge 产品/legacy 的 N 键视觉切换，未做 26.3 离世重进与实体近景 ESP 目击。
> - **不宣称 PROJECT_COMPLETE**。

## 环境与约束
- 全程仅使用隔离桌面 `mcp-niri_cua_isolated`（`launch/screenshot/click/key/window/desktop`），未使用宿主 `mcp-niri_cua`/宿主桌面/宿主 niri 输入，未触碰用户真实 state 与存档。
- 干净工作区 `/tmp/r56-verify/`；独立 state 目录 `/tmp/r56-verify/{forge,fabric,f26}-state`；存档副本复制自 `/tmp/r55-verify/`（未改 R5.5 证据）。Forge 产品 jar 从指定产物复制到 `/tmp/r56-verify/forge-game/mods/nocturne-probe.jar` 并 `touch` 至 2030 防重建；日志无 `Built probe jar`，确认使用指定新 jar。
- 结束已 `mcp-niri_cua_isolated desktop --action stop`（`{"state":"stopped","keep":false}`），`pgrep -af 'KnotClient|launchwrapper|minecraft|Nocturne'` 无残留进程。
- 请求协议：向 state 写 `runtime=<session UUID>`，按 `1 <session> <key> <id> <value>` 写 `request`，轮询 `ack`（脚本 `/tmp/r56-req.py`，与 R5.5 相同协议）。

## 产物校验（`jars.sha256`）
| 产物 | 大小 | sha256 | 说明 |
|---|---|---|---|
| `/tmp/nocturne-r5.6/forge-game/mods/nocturne-probe.jar`（并复制到 `/tmp/r56-verify/forge-game/mods/`，复校一致） | 414698 B | `b9b584a1c4158a3a818b289f39aadf42cddabded3106a71afa097d8ff9e7267d` | 与期望一致；291 entries、0 测试类；含 `HostInventoryWiring.class`/`ForgeModules.class`/`InventoryRuntime.class`；无 `ModuleHostLoop.class`/`ProjectileLifecycle.class` |
| `/home/liuyyx/.cache/nocturne-fabric-p00/1.21.1/probe.jar`（复制到 `/tmp/r56-verify/fabric/1.21.1-probe.jar`） | 313135 B | `8e0b53f231bba177dd4b4db73cf1ee739716b768b5844abfaa522b90fe5c1380` | 与期望一致；274 entries、0 测试类；含 `HostInventoryWiring`/`ModuleHostLoop`/`ProjectileLifecycle` |
| `/home/liuyyx/.cache/nocturne-fabric-p00/26.3/probe.jar`（复制到 `/tmp/r56-verify/fabric/26.3-probe.jar`） | 309549 B | `ac0ce9300eb5900fbef881f0e0695f70fe5964582d5651ebe24baa4338bda9d0` | 与期望一致；271 entries、0 测试类；含 `HostInventoryWiring`/`ModuleHostLoop`/`ProjectileLifecycle` |
| legacy 现场编译 `/tmp/tmp.bSUtKlZuBL/mods/probe.jar` | 414698 B | `ef690c300d4061e8748851f3aa0b3fb50e0f938307e7c8be8dcc89637172e620` | `--markers` 现场 javac/jar；291 entries、0 测试类；含 `HostInventoryWiring`/`ForgeModules`；完整列表见 `forge/legacy-jar-contents.txt` |

## B. Forge 1.8.9 产品路径（PASS）
启动命令（`forge/launch.json`，隔离桌面内）：
```
env -u WAYLAND_DISPLAY -u NOCTURNE_FRAMES -u NOCTURNE_FIXTURE -u NOCTURNE_HUD -u NOCTURNE_WORLD -u NOCTURNE_STEALER \
DISPLAY=:3 XAUTHORITY=$d/Xauthority NOCTURNE_SOFTWARE_GL=1 \
NOCTURNE_STATE=/tmp/r56-verify/forge-state NOCTURNE_GUI_STATE=/tmp/r56-verify/forge-state \
NOCTURNE_GAME_DIR=/tmp/r56-verify/forge-game \
bash probe/forge189/run.sh --product > evidence/r5.6-recovery-2027-01-02/forge/client.log 2>&1
```
- 进入世界（Singleplayer → Reference → Play Selected World）：`NocturneTest joined the game`；`world enabled features= scale=100 color=22ffdd`、`hud layout loaded defaults`、`hud keystrokes focused=true`、`hud inventory occupied=2 total=2`；无 `Built probe jar`。截图 `forge/05-modules.png` 可见 HUD/ArrayList（Trajectories、Name Tags、Scaffold、Kill Aura 等）与面板。
- request/ack（session `56a3a000-0000-4000-8000-000000000001`；最终 ack 见 `forge/ack-initial.txt`；记录 `forge/requests-initial.json`、`forge/requests-hud.json`）：
  - `names 1 true`→active；`nameScale 2 120`→active；`worldEsp 3 true`→active；`worldTraj 4 true`→idle（无弹体时 preview 非活动，符合既有行为）；
  - `killAura 11 true`→active；`scaffold 12 true`→active；`stealer 13 true`→idle；`invManager 14 true`→idle；
  - HUD：首次以空值发送 `hudTarget..hudInventory`（5-10）被设置层拒绝（日志 6 条 `IllegalArgumentException: Invalid boolean value`，**为验证脚本参数错误，非产品模块故障**，ack 未更新）；以 `true` 补发 `hudTarget 15`、`hudArrayList 16`、`hudPotions 17`、`hudNotifications 18`、`hudKeystrokes 19`、`hudInventory 20` → 全部 `active`；日志确认 `world feature names=true`、`world feature esp=true`、`world feature traj=true`、`killaura enabled=true/state=active`、`scaffold enabled=true/state=active`、`stealer enabled=true`、`invmanager enabled=true`。
- 真实伤害：本轮未观察到 `killaura damage` 日志行（0 行；场景未进入近战范围），故不声称真实伤害；启用/active 与 HUD 已确认。
- Pause（`forge/06-pause.png`）→ Save and Quit to Title（`forge/07-title-after-quit.png`）：
  - `forge/ack-after-leave.txt`：`... hudInventory 20 true / not-ready ...`；
  - 日志 169-179 行：`world left; cleared world features` → `hud left world: cleared target/inventory` → `world feature names=false` → `killaura enabled=false/world changed` → `scaffold enabled=false/world changed` → `stealer enabled=false` → `invmanager enabled=false`。
- 重新进入同一 Reference 世界（`forge/11-rejoined-inworld.png`）：
  - `forge/ack-after-rejoin.txt` 恢复 `... hudInventory 20 true / active ...`；
  - 日志 196-209 行：`NocturneTest joined the game`、`killaura enabled=true/world changed`、`scaffold enabled=true/world changed`、`stealer enabled=true`、`invmanager enabled=true`、`world feature names=true`、`hud keystrokes focused=true`、`hud inventory occupied=2 total=2`。
- 日志检查（`forge/client-full.log`，209 行）：`module fault` 0、`FATAL` 0、`IllegalStateException` 0、`tick fault` 0、`NullPointerException` 0、`Settings must be used` 0、`Built probe jar` 0；`Exception` 6 均为上述 6 条空值 HUD 请求导致的 `IllegalArgumentException`（参数错误，补发正确值后全部 active，非模块/运行时故障）。
- 新 `recoverInventoryModules` 路径：Forge `ForgeModules.tickStart` 与 helper 每 tick 正常执行，日志无异常/fault；**未真机注入 FAILED**（由离线测试覆盖）。

## C. Forge 1.8.9 `--markers` legacy（PASS）
启动命令（`forge/legacy-launch.json`，不设 `NOCTURNE_STATE/NOCTURNE_GUI_STATE`）：
```
env -u WAYLAND_DISPLAY -u NOCTURNE_STATE -u NOCTURNE_GUI_STATE -u NOCTURNE_FIXTURE -u NOCTURNE_FRAMES -u NOCTURNE_STEALER \
DISPLAY=:3 XAUTHORITY=$d/Xauthority LIBGL_ALWAYS_SOFTWARE=1 NOCTURNE_HUD=1 NOCTURNE_WORLD=1 \
TEST_SAVE=/tmp/r56-verify/legacy-save/Reference PROBE_GUI_SCALE=1 \
bash probe/forge189/run.sh --markers > evidence/r5.6-recovery-2027-01-02/forge/legacy-client.log 2>&1
```
- 现场编译/log：`Test instance: /tmp/tmp.bSUtKlZuBL`，`hud fixture scenario=normal target=A ...`、`world enabled features=names,esp,traj,ore scale=100 color=22ffdd`、`hud layout loaded defaults`、`ores filter=all marks=0`、`hud inventory occupied=2 total=2`；截图 `forge/legacy-02-ingame.png`。
- F8 按住 450ms：日志 `Fixture reset requested`、`Teleported NocturneTest to 0.5, 4.0, 0.5`（`forge/legacy-03-f8-n.png`）。
- N 键：发送 `n` 无异常/无 FATAL；legacy `toggleNames()` 不写日志且未直接目击 NameTag 文本，**N 视觉切换未确认**。
- 日志检查（`forge/legacy-client-full.log`，117 行）：`module fault`/`FATAL`/`IllegalStateException`/`tick fault`/`NullPointerException`/`Exception`/`Settings must be used` 均 0。

## D. Fabric 1.21.1 产品路径（PASS）
启动命令（`fabric/launch.json`）：
```
env -u WAYLAND_DISPLAY -u NOCTURNE_FRAMES -u NOCTURNE_FIXTURE DISPLAY=:3 XAUTHORITY=$d/Xauthority \
NOCTURNE_STATE=/tmp/r56-verify/fabric-state NOCTURNE_GUI_STATE=/tmp/r56-verify/fabric-state \
TEST_SAVE=/tmp/r56-verify/fabric-save PROBE_JAR=/tmp/r56-verify/fabric/1.21.1-probe.jar \
PROBE_QUICKPLAY=1 PROBE_GUI_SCALE=1 bash probe/fabric/run.sh ~/.cache/nocturne-fabric-p00/1.21.1 \
> evidence/r5.6-recovery-2027-01-02/fabric/client.log 2>&1
```
- Quickplay 进入世界：`NocturneTest joined the game`、`nameScale 100 fontHeight 9`、`hud layout loaded defaults`、`killaura/scaffold state=disabled`；截图 `fabric/01-ingame.png`。
- request/ack（`fabric/requests.json`，session `56a3a000-0000-4000-8000-000000000002`）：
  - `names 1 true`→active；`nameScale 2 175`→active；`worldEsp 3 true`→active；`hudTarget 4`、`hudArrayList 5`、`hudKeystrokes 6`、`hudInventory 7`→active；`hudPotions 8`→idle（无药水时既有行为）；`hudNotifications 9`→active；`worldTraj 10`→idle；`worldOre 11`→active；`killAura 12`→active；`scaffold 13`→active；`stealer 14`→idle；`invManager 15`→idle。
  - 日志：`nameScale 175 fontHeight 16`、`world feature ore=true`、`killaura enabled=true/state=active`、`scaffold enabled=true/state=active`、`stealer enabled=true`、`invmanager enabled=true`、`ores filter=all marks=0`；截图 `fabric/02-modules.png` 可见 Target HUD、ArrayList（Name Tags/Scaffold/Kill Aura/Stealer/Inventory Manager/Trajectories/ESP/Ore ESP）、Potions/Inventory/Keystrokes。
- Pause（`fabric/03-pause.png`）→ Save and Quit to Title（`fabric/04-title-after-quit.png`）：
  - `fabric/ack-after-leave.txt`：`... invManager 15 true / not-ready ...`；
  - 日志 267-282 行：`NocturneTest left the game`、`Stopping server` → `killaura world changed/state=idle`、`scaffold world changed/state=idle`（新 `ModuleHostLoop.leave` 路径）。
- 重进同一 Reference 世界（`fabric/08-selected.png` 选择页、`fabric/09-rejoined-inworld.png` 世界内）：
  - `fabric/ack-after-rejoin.txt` 恢复 `... invManager 15 true / idle ...`；
  - 日志 294-306 行：`NocturneTest joined the game`、`nameScale 175 fontHeight 16`、`world feature ore=true`、`killaura state=active`、`scaffold state=active`、`ores filter=all marks=0`（新 `ModuleHostLoop.sync/recover` 路径正常）。
  - 真实伤害：`killaura damage id=1403 health=16.0` → `health=12.0`（日志 310-311 行）。
- 日志检查（`fabric/client-full.log`，311 行）：`module fault` 0、`FATAL` 0、`IllegalStateException` 0、`tick fault` 0、`NullPointerException` 0、`Settings must be used` 0、`world render unavailable` 0；`Exception` 16 均为既有环境告警（2 条资源 `NoSuchFileException` 及堆栈、Narrator `flite` 缺失及其堆栈），无产品异常。

## E. Fabric 26.3 基础 smoke（PARTIAL）
启动命令（`fabric26/launch.json`）：同 Fabric，`NOCTURNE_STATE=/tmp/r56-verify/f26-state`、`TEST_SAVE=/tmp/r56-verify/f26-save/Reference`、`PROBE_JAR=/tmp/r56-verify/fabric/26.3-probe.jar`、`PROBE_QUICKPLAY=1 PROBE_GUI_SCALE=1`，日志 `fabric26/client.log`。
- 已完成：升级确认 `Create a backup before upgrading this world?`（`fabric26/01-status.png`）→ `I Know What I'm Doing!` → `Upgrade done for world "Reference"` → `Upgrade Completed / Yes` → 进入世界（`fabric26/02-ingame.png`；`System chat: NocturneTest joined the game`、`killaura/scaffold state=disabled`）。
- 已完成 request/ack（`fabric26/requests.json`，session `56a3a000-0000-4000-8000-000000000003`）：`names 1 true`→active、`nameScale 2 175`→active、`hudArrayList 3 true`→active、`worldEsp 4 true`→active；`fabric26/06-modules.png` 中 ArrayList 出现 `Name Tags`、`ESP`，HUD 面板正常无错位。
- 日志检查（`fabric26/client-full.log`，293 行）：`module fault` 0、`FATAL` 0、`IllegalStateException` 0、`tick fault` 0、`NullPointerException` 0、`Settings must be used` 0；`Exception` 31 为既有离线/资源环境告警（资源 `NoSuchFileException`、离线 auth 401、Narrator flite、Realms SignedJWT），无产品异常；无 `nameScale ... fontHeight ...` 日志行（沿用 R5.4/R5.5 现状，ack active + ArrayList 生效）。
- **PARTIAL 原因**：仅进世界 + 4 项 request/ack + HUD 基础 smoke；未做离世/重进、未到近处实体目击 ESP/NameTag、未测其余模块与 Stealer/InvManager 交互。

## 未覆盖总表（不扩大 PASS）
1. 未在真机注入 `ModuleRuntime` FAILED，`HostInventoryWiring.recoverInventoryModules` 故障恢复分支由离线测试覆盖；真机仅确认正常路径无异常。
2. 未验证 multiplayer / inWorld 语义（本切片未改）。
3. Forge/Fabric 的 Stealer/InvManager 未做实际箱子/背包交互；仅启用、ack、runtime idle、离世清理、重进恢复与无 fault。
4. Forge 产品本轮未观察到 killAura 真实伤害日志（0 行）；Fabric 1.21.1 有真实伤害（16→12）。
5. Forge legacy N 键视觉切换未确认（仅按下的无异常）；产品模式 N 键不动作未测。
6. 26.3 未做离世重进/实体近景/其余模块请求；未观察到 `nameScale` 日志行。
7. Forge 产品/legacy 截图未直接目击 NameTag 文本；nameScale 通过 ack（Forge 无独立 nameScale 日志）与 HUD 确认。
8. 未做性能/帧时/内存对比；其余版本未测。

## 证据清单
- 根：`summary.md`、`jars.sha256`。
- `forge/`：`launch.json`、`legacy-launch.json`、`client.log`/`client-full.log`/`game.log`、`legacy-client.log`/`legacy-client-full.log`、`legacy-jar-contents.txt`、`requests-initial.json`、`requests-hud.json`、`ack-initial.txt`、`ack-after-leave.txt`、`ack-after-rejoin.txt`；截图 `01-worldlist.png`、`05-modules.png`、`06-pause.png`、`07-title-after-quit.png`、`11-rejoined-inworld.png`、`legacy-00-menu.png`、`legacy-01-worldlist.png`、`legacy-02-ingame.png`、`legacy-03-f8-n.png`。
- `fabric/`：`launch.json`、`client.log`/`client-full.log`、`requests.json`、`ack-initial.txt`、`ack-after-leave.txt`、`ack-after-rejoin.txt`；截图 `01-ingame.png`、`02-modules.png`、`03-pause.png`、`04-title-after-quit.png`、`08-selected.png`、`09-rejoined-inworld.png`。
- `fabric26/`：`launch.json`、`client.log`/`client-full.log`、`requests.json`、`ack.txt`；截图 `01-status.png`、`02-ingame.png`、`06-modules.png`。
- 隔离桌面最终 `stopped`；无残留游戏/测试进程。
