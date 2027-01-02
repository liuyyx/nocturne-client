# R5.5 HostInventoryWiring / ModuleHostLoop / Forge 源列表抽取 真机 Smoke（2027-01-02，P2 修复后新产物重跑）

## 结论
- **A. 产物确认：PASS**（P2 修复后新 Forge 1.8.9 / Fabric 1.21.1 / Fabric 26.3 jar 路径、大小、sha256 与内容均核对一致）
- **B. Forge 1.8.9 产品路径：PASS**（进世界、14 项 request/ack、HUD/ArrayList 截图、killAura 真实伤害日志、leave/rejoin 清理与重新应用、日志无异常；未触发 `Built probe jar`，使用指定新 jar）
- **C. Forge 1.8.9 `--markers` / legacy：PASS**（新 `run.sh` 现场按 59 项源列表编译 probe.jar 并进入世界、HUD/world fixture 正常、F8 Fixture reset 生效、N 键无异常；N 视觉切换未直接目击）
- **D. Fabric 1.21.1 产品路径：PASS**（进世界、15 项 request/ack、`nameScale 175 fontHeight 16`、HUD 齐全、killAura 真实伤害日志、Save and Quit→重进、`ModuleHostLoop`（P2 单参新实现）sync/leave/tick 正常、日志无异常）
- **E. Fabric 26.3 基础 smoke：PARTIAL**（仅基础 smoke：进世界升级确认、4 项 request/ack、HUD ArrayList 出现 Name Tags/ESP、无模块异常；**未做离世重进、未做实体近景/ESP 目击、未测其余模块**，故仅标 PARTIAL）

> **重要边界**：本轮为 R5.5 接线/清单抽取及 P2 审查修复后的 **无回归 smoke**，未做性能测量、帧时/内存对比、故障注入或全版本全场景；Forge/Fabric 的 Stealer/InvManager 仅验证启用/ack/runtime idle/离世清理/重进恢复，**未做实际箱子/背包交互**（桥接逻辑由离线 `HostWiringTest` 39 checks 覆盖）；Forge legacy N 键视觉切换未目击；不宣称 PROJECT_COMPLETE。
> **旧证据处理**：上一轮旧 `evidence/r5.5-wiring-2027-01-02/` 已移至 `/tmp/r55-verify/old-evidence/`，仓库内只保留本轮新证据。
> **源码事实记录**：`forge:1.8.9` 的 `targets.py build-input` 59 项源列表包含 `probe/host/HostInventoryWiring.java` 与 `probe/world/CameraClip.java`，**不包含 `probe/host/ModuleHostLoop.java`**；Forge jar 无 `ModuleHostLoop.class`，`probe/forge189/ForgeModules.java` 仍使用自身 `recoverDue()/tick()` 循环。`ModuleHostLoop.class` 存在于 Fabric 1.21.1 / 26.3 jar 并由 Fabric Host 使用，本轮 P2 修复（删除未用 inventory 字段/单参构造）在 Fabric 路径实测正常。

## 环境与约束
- 全程仅使用隔离桌面 `mcp-niri_cua_isolated`（`desktop keep/stop/status`、`launch`、`screenshot`、`zoom`、`click`、`key`），未使用宿主 `mcp-niri_cua`/宿主桌面/宿主 niri 输入，未触碰用户真实 state 与存档。
- 所有 state/game/save 副本重新置于干净的 `/tmp/r55-verify/`（旧内容已清理，仅保留 `old-evidence/`）；Forge 产品 jar 从指定新产物复制到 `/tmp/r55-verify/forge-game/mods/nocturne-probe.jar` 并保持同 sha（mtime 置 2030 防重建；日志无 `Built probe jar`）。
- 请求协议：向 state 写 `runtime` 为验证会话 UUID，`request` 写 `1 <session> <key> <id> <value>`，读 `ack`（与 R5.4 等价，工具 `/tmp/r55-req.py`）。
- 结束已 `mcp-niri_cua_isolated desktop --action stop`，最终 `{"state":"stopped","keep":false,...}`；`pgrep -af 'KnotClient|launchwrapper|minecraft|Nocturne'` 无残留测试进程。

## 产物校验（`jars.sha256`）
| 产物 | 大小 | sha256 | 备注 |
|---|---|---|---|
| `/tmp/nocturne-r5.5/forge-game/mods/nocturne-probe.jar`（复制到 `/tmp/r55-verify/forge-game/mods/`，复校一致） | 414691 B | `a887391c5411ad2f87d10f86bcfc4cf0c554ed1ec6139b12d251592d00ad8c0a` | 与 P2 期望一致；`jar tf` 291 项，0 个 `*Test.class`、无 `ProjectileLifecycle.class`、无 `ModuleHostLoop.class`；含 `nocturne/HostInventoryWiring.class`、`nocturne/world/CameraClip.class` |
| `/home/liuyyx/.cache/nocturne-fabric-p00/1.21.1/probe.jar`（复制到 `/tmp/r55-verify/fabric/1.21.1-probe.jar`） | 312749 B | `8931bcaa81b33cee22740f589ba64a65761fd0814e34aa8a9dc37dbd89cfc2ef` | 与 P2 期望一致；274 项，0 测试类；含 `HostInventoryWiring.class`、`ModuleHostLoop.class`、`ProjectileLifecycle.class`，无 `CameraClip.class` |
| `/home/liuyyx/.cache/nocturne-fabric-p00/26.3/probe.jar` | 309162 B | `66590f3979c2310dae50cf767321919912599669238aadcc7a27d3a79209ecd0` | 与 P2 期望一致；271 项，0 测试类；含 `HostInventoryWiring.class`、`ModuleHostLoop.class`、`ProjectileLifecycle.class` |
| `/tmp/tmp.z7xwJLOxiw/mods/probe.jar`（新 `run.sh --markers` 现场编译产物） | 414691 B | `56347025269711ef81d5db890c4ef7c6398cf48309ad2c6ee2ddbc477193ae3e` | 291 项，0 测试类；含 `HostInventoryWiring.class`、`CameraClip.class`，无 `ProjectileLifecycle`/`ModuleHostLoop`；完整列表见 `forge/legacy-jar-contents.txt` |

## B. Forge 1.8.9 产品路径（PASS）
启动命令（`forge/launch.json`，隔离桌面内）：
```
env -u WAYLAND_DISPLAY -u NOCTURNE_FRAMES -u NOCTURNE_FIXTURE -u NOCTURNE_HUD -u NOCTURNE_WORLD -u NOCTURNE_STEALER \
DISPLAY=:3 XAUTHORITY=$d/Xauthority NOCTURNE_SOFTWARE_GL=1 \
NOCTURNE_STATE=/tmp/r55-verify/forge-state NOCTURNE_GUI_STATE=/tmp/r55-verify/forge-state \
NOCTURNE_GAME_DIR=/tmp/r55-verify/forge-game \
bash probe/forge189/run.sh --product > evidence/r5.5-wiring-2027-01-02/forge/client.log 2>&1
```
- 进入世界（Singleplayer → Reference → Play Selected World）：`NocturneTest joined the game`、`hud product mode target=real-player`、`hud enabled`、`stealer registered`、`invmanager registered`、`world enabled features= scale=100 color=22ffdd`、`hud layout loaded defaults`、`hud keystrokes focused=true`；截图 `forge/05-modules.png` 可见 HUD/ArrayList（Trajectories、Name Tags、Scaffold、Kill Aura 等）与各面板。日志无 `Built probe jar`，确认使用复制的新 R5.5 产品 jar（sha `a887391c...`）。
- request/ack（`forge/requests-initial.json`，session `53a3a000-0000-4000-8000-000000000003`）：
  - `names 1 true`→`active`；`nameScale 2 120`→`active`；`worldEsp 3 true`→`active`；`worldTraj 4 true`→`idle`；`hudTarget 5`、`hudArrayList 6`、`hudPotions 7`、`hudNotifications 8`、`hudKeystrokes 9`、`hudInventory 10`→均 `active`；
  - `killAura 11 true`→`active`；`scaffold 12 true`→`active`；`stealer 13 true`→`idle`；`invManager 14 true`→`idle`；
  - 日志：`world feature names=true`、`world feature esp=true`、`world feature traj=true`、`killaura enabled=true/state=active`、`scaffold enabled=true/state=active`、`stealer enabled=true`、`invmanager enabled=true`；
  - 真实伤害：`killaura damage id=139 health=5.0` → `health=4.0` → `health=3.0`（`client-full.log:141,142,146`）。
  - `worldTraj` 为 `idle` 对应 `WorldOverlay.java:1100-1101` 在 `preview.active()` 为假时上报 `idle`（本次场景无飞行弹体）；功能日志 `traj=true` 已确认。
- Pause（`forge/06-pause.png`）→ Save and Quit to Title（`forge/07-title-after-quit.png`）：
  - `forge/ack-after-leave.txt`：`... invManager 14 true / not-ready ...`；
  - `client-full.log` 165-175 行：`world left; cleared world features` → `hud left world: cleared target/inventory` → `world feature names=false` → `killaura enabled=false/world changed/state=disabled` → `scaffold enabled=false/world changed/state=disabled` → `stealer enabled=false` → `invmanager enabled=false`。
- 重新点选同一 Reference 世界（`forge/11-rejoined-inworld.png`）：
  - `forge/ack-after-rejoin.txt` 恢复 `... invManager 14 true / idle ...`；
  - `client-full.log` 194-205 行：`killaura enabled=true/world changed/state=active`、`scaffold enabled=true/world changed/state=active`、`stealer enabled=true`、`invmanager enabled=true`、`world feature names=true`、`world entered; marks reset`、`hud keystrokes focused=true`、`hud inventory occupied=2 total=2`。
- 日志检查（`forge/client-full.log`，205 行）：`module fault` 0、`FATAL` 0、`IllegalStateException` 0、`tick fault` 0、`NullPointerException` 0、`Exception` 0、`Settings must be used` 0、`Built probe jar` 0；仅有既有 Forge 启动提示。

## C. Forge 1.8.9 `--markers` / legacy（PASS）
启动命令（`forge/legacy-launch.json`，不设 `NOCTURNE_STATE/NOCTURNE_GUI_STATE`，隔离桌面内）：
```
env -u WAYLAND_DISPLAY -u NOCTURNE_STATE -u NOCTURNE_GUI_STATE -u NOCTURNE_FIXTURE -u NOCTURNE_FRAMES -u NOCTURNE_STEALER \
DISPLAY=:3 XAUTHORITY=$d/Xauthority LIBGL_ALWAYS_SOFTWARE=1 NOCTURNE_HUD=1 NOCTURNE_WORLD=1 \
TEST_SAVE=/tmp/r55-verify/legacy-save/Reference PROBE_GUI_SCALE=1 \
bash probe/forge189/run.sh --markers > evidence/r5.5-wiring-2027-01-02/forge/legacy-client.log 2>&1
```
- 新 `run.sh --markers` 分支按 `targets.py build-input forge:1.8.9` 59 项源列表现场 javac/jar：日志 `Test instance: /tmp/tmp.z7xwJLOxiw`，产物 `/tmp/tmp.z7xwJLOxiw/mods/probe.jar` 414691 B / 291 项 / 0 测试类 / sha `56347025269711ef81d5db890c4ef7c6398cf48309ad2c6ee2ddbc477193ae3e`（见上表与 `forge/legacy-jar-contents.txt`）。
- 进入世界（Reference 副本）：`hud fixture scenario=normal target=A ...`、`world enabled features=names,esp,traj,ore scale=100 color=22ffdd`、`hud layout loaded defaults`、`ores filter=all marks=0`、`hud inventory occupied=2 total=2`；截图 `forge/legacy-02-ingame.png`。
- F8 按住 450ms：日志 `[Nocturne] Fixture reset requested`、`Teleported NocturneTest to 0.5, 4.0, 0.5`（截图 `forge/legacy-03-f8-n.png`）。
- N 键：进入世界后发送 `n`；日志无异常/无 FATAL；legacy 路径 `toggleNames()` 不写日志，且未直接目击 NameTag 文本，**N 视觉切换未确认**（按通过只记录“按下无异常、未破坏 legacy 运行”）；产品模式 N 键不动作未测（按任务可跳过）。
- 日志检查（`forge/legacy-client.log`，122 行）：`module fault` 0、`FATAL` 0、`IllegalStateException` 0、`tick fault` 0、`NullPointerException` 0、`Exception` 0、`Settings must be used` 0。

## D. Fabric 1.21.1 产品路径（PASS）
启动命令（`fabric/launch.json`）：
```
env -u WAYLAND_DISPLAY -u NOCTURNE_FRAMES -u NOCTURNE_FIXTURE DISPLAY=:3 XAUTHORITY=$d/Xauthority \
NOCTURNE_STATE=/tmp/r55-verify/fabric-state NOCTURNE_GUI_STATE=/tmp/r55-verify/fabric-state \
TEST_SAVE=/tmp/r55-verify/fabric-save/Reference PROBE_JAR=/tmp/r55-verify/fabric/1.21.1-probe.jar \
PROBE_QUICKPLAY=1 PROBE_GUI_SCALE=1 bash probe/fabric/run.sh ~/.cache/nocturne-fabric-p00/1.21.1 \
> evidence/r5.5-wiring-2027-01-02/fabric/client.log 2>&1
```
- Quickplay 进入世界：`NocturneTest joined the game`、`nameScale 100 fontHeight 9`、`hud layout loaded defaults`、`killaura/scaffold state=disabled`；截图 `fabric/01-ingame.png`。
- request/ack（`fabric/requests.json`，session `53a3a000-0000-4000-8000-000000000004`）：
  - `names 1 true`→`active`；`nameScale 2 175`→`active`；`worldEsp 3 true`→`active`；`hudTarget 4`、`hudArrayList 5`、`hudKeystrokes 6`、`hudInventory 7`→均 `active`；`hudPotions 8`→`idle`；`hudNotifications 9`→`active`；`worldTraj 10`→`idle`；`worldOre 11`→`active`；`killAura 12`→`active`；`scaffold 13`→`active`；`stealer 14`→`idle`；`invManager 15`→`idle`。
  - 日志：`nameScale 175 fontHeight 16`、`killaura enabled=true/state=active`、`scaffold enabled=true/state=active`、`stealer enabled=true`、`invmanager enabled=true`、`world feature ore=true`、`ores filter=all marks=0`；截图 `fabric/02-modules.png` 可见 Target HUD、ArrayList（Name Tags/Scaffold/Kill Aura/Stealer/Inventory Manager/Trajectories/ESP/Ore ESP）、Potions/Inventory/Keystrokes，无初始化或 runtime token 错误。
- Pause → Save and Quit to Title（`fabric/03-pause.png`、`fabric/04-title-after-quit.png`）：
  - `fabric/ack-after-leave.txt` 变为 `... invManager 15 true / not-ready ...`；
  - 日志 301-317 行：`NocturneTest left the game`、`Stopping server`/区块保存 → `killaura world changed/state=idle`、`scaffold world changed/state=idle`（P2 新 `ModuleHostLoop.leave` 生效）。
- 重新点选同一 Reference 世界（`fabric/09-rejoined-inworld.png`；`05-worldlist.png`/`08-selected.png` 为中间世界列表页）：
  - `fabric/ack-after-rejoin.txt` 恢复 `... invManager 15 true / idle ...`；
  - 日志 328-344 行：`NocturneTest joined the game`、`killaura world changed` → `state=paused:screen` → `world feature ore=true` → `killaura state=active`、`scaffold state=active`、`ores filter=all marks=0`；P2 新 `ModuleHostLoop.sync`/重进正常；
  - 真实伤害：`killaura damage id=1485 health=8.0 → 6.0 → 4.0 → 2.0`（`client-full.log:340-343`），以及 `killaura damage id=1392 health=2.0`（第 344 行）。
- 日志检查（`fabric/client-full.log`，344 行，世界内干净快照）：`module fault` 0、`FATAL` 0、`IllegalStateException` 0、`tick fault` 0、`NullPointerException` 0、`Settings must be used` 0、`world render unavailable` 0。`Exception` 18 次均为既有环境告警：2 条资源 `NoSuchFileException`、Narrator `flite` 缺失及其堆栈；无产品异常。

## E. Fabric 26.3 基础 smoke（PARTIAL）
启动命令（`fabric26/launch.json`）：同 Fabric，`TEST_SAVE=/tmp/r55-verify/f26-save/Reference`、`PROBE_JAR=/home/liuyyx/.cache/nocturne-fabric-p00/26.3/probe.jar`（sha `66590f39...`）、`PROBE_QUICKPLAY=1 PROBE_GUI_SCALE=1`，日志 `fabric26/client.log`。
- 已完成：旧存档升级确认 `Create a backup before upgrading this world?`（`02-zoom.png`）→ `I Know What I'm Doing!` → `Upgrading World Completed / Yes`（`03-upgrade-done.png`、`04-zoom.png`）→ `Upgrade done for world "Reference"` → 进入世界（`05-ingame.png`）；`System chat: NocturneTest joined the game`、`killaura/scaffold world changed/state=disabled`。
- 已完成 request/ack（`fabric26/requests.json`，session `53a3a000-0000-4000-8000-000000000005`）：`names 1 true`→`active`、`nameScale 2 175`→`active`、`hudArrayList 3 true`→`active`、`worldEsp 4 true`→`active`；`fabric26/06-modules.png` 中 ArrayList 出现 `Name Tags`、`ESP`，HUD 无错位。
- 日志检查（`fabric26/client-full.log`，263 行）：`module fault` 0、`FATAL` 0、`tick fault` 0、`NullPointerException` 0、`IllegalStateException` 0；`Exception` 31 次为既有离线/资源环境告警（资源 `NoSuchFileException`、离线 auth 401、Narrator flite、Realms SignedJWT），另有既有 `Failed to fetch mob spawner entity` 告警；无 `nameScale ... fontHeight ...` 日志行（沿用 R5.4 现状，ack active + ArrayList 生效）。
- **标 PARTIAL 原因**：只做进世界 + 4 项 request/ack + HUD 基础 smoke；未做离世/重进、未到近处实体直接目击 ESP/NameTag、未发其余模块请求、未做 Stealer/InvManager 交互。

## 未覆盖总表（不扩大 PASS）
1. 未做性能测量/帧时/内存对比；未做任何故障注入/恢复（HUD guard / Stealer / InvManager reset 故障分支由离线 `HostWiringTest` 覆盖）。
2. 真机仅覆盖：Forge 1.8.9 产品 + `--markers` legacy、Fabric 1.21.1 产品（均含一次离世重进）、Fabric 26.3 基础 smoke；其余 Fabric 版本与 Forge 其它版本未测。
3. Forge/Fabric 的 Stealer/InvManager **未做实际箱子/背包交互**；仅启用、ack、runtime idle、离世 enabled=false/重进 enabled=true 及无 fault。
4. Forge legacy N 键视觉切换未直接目击（仅按键无异常）；产品模式 N 键不动作未测试。
5. Forge 产品截图未直接目击 NameTag 文本；nameScale 通过 ack 与日志确认（Forge 侧无单独 `nameScale` 日志行）；世界内实体 ESP 未做近景确认。
6. 26.3 未做离世重进/实体近景/其余模块请求；未观察到 `nameScale` 日志行。
7. `ModuleHostLoop` 仅存在于 Fabric jar 与 Fabric Host；Forge 源列表/产物不含该类，Forge 使用自身 `ForgeModules` 循环（见上“源码事实记录”）。
8. 旧证据已归档到 `/tmp/r55-verify/old-evidence/r5.5-wiring-2027-01-02/`，不在仓库中。

## 证据清单
- 根：`summary.md`、`jars.sha256`。
- `forge/`：`launch.json`、`legacy-launch.json`、`client.log`/`client-full.log`、`legacy-client.log`、`legacy-jar-contents.txt`、`requests-initial.json`、`ack-initial.txt`、`ack-after-leave.txt`、`ack-after-rejoin.txt`；截图 `00-title.png`、`01-worldlist.png`、`03-selected*.png`、`04-ingame.png`、`05-modules.png`、`06-pause.png`、`07-title-after-quit.png`、`08-worldlist-rejoin.png`、`10-selected-rejoin.png`、`11-rejoined-inworld.png`、`legacy-00-menu.png`、`legacy-01-worldlist.png`、`legacy-02-ingame.png`、`legacy-03-f8-n.png`（`08/09/10` 等为中间世界列表/选择页，实际重进世界截图见 `11-rejoined-inworld.png`）。
- `fabric/`：`launch.json`、`client.log`/`client-full.log`、`requests.json`、`ack-initial.txt`、`ack-after-leave.txt`、`ack-after-rejoin.txt`；截图 `01-ingame.png`、`02-modules.png`、`03-pause.png`、`04-title-after-quit.png`、`05-worldlist.png`、`08-selected.png`、`09-rejoined-inworld.png`（`06/07` 为中间世界列表页）。
- `fabric26/`：`launch.json`、`client.log`/`client-full.log`、`requests.json`、`ack.txt`；截图 `01-status.png`、`02-zoom.png`、`03-upgrade-done.png`、`04-zoom.png`、`05-ingame.png`、`06-modules.png`。
- 隔离桌面最终 `stopped`；无残留游戏/测试进程。
