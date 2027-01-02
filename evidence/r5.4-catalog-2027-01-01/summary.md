# R5.4 ModuleCatalog 双协议收敛 / 删除 ModuleRuntime.render(RenderContext) 真机无回归 Smoke（2027-01-01~02）

## 结论
- **A. Forge 1.8.9 产品路径：PASS**（进世界 request/ack、HUD/ESP/Names 基础渲染、Pause→Save and Quit→重进同世界、离世清理顺序、重进重新应用、日志无模块异常）
- **A-l. Forge 1.8.9 legacy/fixture（settings==null）：PASS**（HUD/world 正常、F8 Fixture reset 正常、无 NPE/FATAL）
- **B. Fabric 1.21.1 产品路径：PASS**（request/ack、`nameScale 175 fontHeight 16`、HUD 齐全、Save and Quit→重进、重进重新应用、日志无模块异常；环境告警区分见下）
- **C. Fabric 26.3 基础 smoke：PARTIAL**（进世界、HUD 可见、request/ack `names/nameScale/hudArrayList/worldEsp` 全部 active、ArrayList 出现 Name Tags/ESP、无模块异常；未做离世重进、未直接目击 ESP/NameTag 画面、无 `nameScale` 日志行）

> **重要边界**：本轮真机只做 **ModuleCatalog 双协议收敛后无回归 smoke**（Forge/Tick 与 Fabric dispatch 等价路径），**未做性能测量、未做任何故障注入、未覆盖全版本/全场景**，不宣称全版本/全场景 PASS。
> 本轮不改产品源码、不 commit/push、不覆盖 R5.2/R5.3 证据；Fabric 12 个 Host/Probe/Presenter 未改，仍走 `modules.tick()` / `modules.render(partial)`（dispatch=null 由共享 DefaultDispatch 合成 `TICK_ALL`/`RENDER_ALL`）。

## 环境与约束
- 全程仅使用隔离桌面 `mcp-niri_cua_isolated`（`desktop keep/status/stop`、`launch`、`screenshot`、`click`、`key`），未使用宿主 `mcp-niri_cua`/宿主桌面/宿主 niri 截屏输入，未触碰用户真实存档与 state。
- 所有 state/存档副本位于 `/tmp/r54-verify/`；第一轮结束后系统 reboot 清空 `/tmp`（记录 `/tmp/nocturne-r5.4`、`/tmp/r54-verify`），既有 evidence 全部保留；26.3 使用缓存同 sha 产物补齐。
- 测试结束已 `mcp-niri_cua_isolated desktop --action stop`，最终 `{"state":"stopped"}`；`pgrep -af 'KnotClient|launchwrapper|minecraft|Nocturne'` 无残留测试进程。

## 产物校验（`jars.sha256`）
| 产物 | 大小 | sha256 | 备注 |
|---|---|---|---|
| `/tmp/nocturne-r5.4/forge-game/mods/nocturne-probe.jar`（复制到 `/tmp/r54-verify/forge-game/mods/`，mtime 置 2030 防重建；复校一致） | 450526 B | `cc1f48abed227dc30f571ac4d5e2dccf27007907380096dcb4ba8d6506bd7c68` | 与期望一致 |
| `/tmp/nocturne-r5.4/fabric/1.21.1-probe.jar` | 311030 B | `0dca0ccc75759a36e387f4c6534a3991074060ce7bc49f5f504a9d6bd2b62eed` | 自测记录 |
| `/tmp/nocturne-r5.4/fabric/26.3-probe.jar`（重启后 `/tmp` 清理；改用缓存 `/home/liuyyx/.cache/nocturne-fabric-p00/26.3/probe.jar`，sha 与首轮记录完全一致） | 307715 B | `f7555408647a2066d62423f585566bbd9b28ff0deaae5d7617dbde7e18dec05d` | 一致 |

## A. Forge 1.8.9 产品路径（PASS）
启动（隔离桌面内，`forge/launch.json`）：
```
DISPLAY=:3 XAUTHORITY=$d/Xauthority NOCTURNE_SOFTWARE_GL=1 \
NOCTURNE_STATE=/tmp/r54-verify/forge-state NOCTURNE_GUI_STATE=/tmp/r54-verify/forge-state \
NOCTURNE_GAME_DIR=/tmp/r54-verify/forge-game \
env -u NOCTURNE_FRAMES -u NOCTURNE_FIXTURE -u NOCTURNE_HUD -u NOCTURNE_WORLD -u NOCTURNE_STEALER \
bash probe/forge189/run.sh --product > evidence/r5.4-catalog-2027-01-01/forge/client.log 2>&1
```
等价 request 协议（`runtime=53a3a000-0000-4000-8000-000000000001`，`request` 文件写 `1 <runtime> <key> <id> <value>`，读 `ack`）；`forge/requests-initial.json` 逐条记录：
- 隔离点击 Title → Singleplayer → Reference（内部名“新的世界”）→ Play Selected World 进入世界，日志 `joined the game`、`world enabled features= scale=100 color=22ffdd`、`world feature names=true`，截图 `forge/01-ingame-modules.png`（HUD ArrayList 含 Trajectories/Name Tags/Scaffold/Kill Aura，实体 ESP 框/圈、轨迹预览、HUD 面板）。
- request/ack：`names 1 true`→`active`；`nameScale 2 55`→`active`；`worldEsp 3 true`→`active`；`worldTraj 4 true`→`active`；`hudTarget 5`、`hudArrayList 6`、`hudPotions 7`、`hudNotifications 8`、`hudKeystrokes 9`、`hudInventory 10`→`active`；`killAura 11 true`→`active`（随后日志 `target ... distance=3.18`、`damage id=905 health=19.08→12.08`）；`scaffold 12 true`→`no-material`（日志 `state=no_material`）；`stealer 13 true`→`idle`；`invManager 14 true`→`idle`（日志 `enabled=true`）。
- Pause（`02-pause.png`）→ Save and Quit to Title（`03-title-after-quit.png`）：`forge/ack-after-leave.txt` 立即变为 `... invManager 14 true / not-ready 65178370786578`；日志顺序（`forge/client.log` 175-185 行）：`world left; cleared world features` → `hud left world: cleared target/inventory` → `world feature names=false` → `killaura enabled=false / world changed / state=disabled` → `scaffold enabled=false / world changed / state=disabled` → `stealer enabled=false` → `invmanager enabled=false`（覆盖 Forge leaveWorld 迁移清理）。
- 重新点选同一 Reference 世界进入（`04-rejoined.png`）：`forge/ack-after-rejoin.txt` 恢复 `... invManager 14 true / idle 65214385763617`；日志 202-216 行：`killaura enabled=true/world changed/state=active`、`scaffold enabled=true/world changed/state=no_material`、`stealer enabled=true`、`invmanager enabled=true`、`world feature names=true`、`world entered; marks reset`、`hud keystrokes focused=true`、`hud inventory occupied=2 total=5`、`killaura target id=4664 ...`；截图可见 HUD/ArrayList（Name Tags、Trajectories、Kill Aura、Scaffold）与实体 ESP。
- 日志检查（`forge/client.log`，216 行）：`module fault` 0、`FATAL` 0、`IllegalStateException` 0、`tick fault` 0、`NullPointerException` 0、`Exception` 0；仅 Forge 启动既有提示（`FML appears to be missing any signature data`、SplashProgress crash report 提示），非产品异常。
- 备注：同进程重进不会再次打印 `world enabled features=`（`worldLogged` 仅首次），nameScale 无单独日志；通过 ack、settings 持久标志（names/killaura 等同时恢复）及 HUD/ESP 截图确认。

## A-l. Forge 1.8.9 legacy/fixture（PASS）
启动：不设 `NOCTURNE_STATE/NOCTURNE_GUI_STATE`，`LIBGL_ALWAYS_SOFTWARE=1 NOCTURNE_HUD=1 NOCTURNE_WORLD=1`，独立 `/tmp/r54-verify/legacy-game`（Reference 副本）与 `/tmp/r54-verify/legacy-run.sh`，命令见 `forge/legacy-launch.json`，日志 `forge/legacy-client.log`。
- 进入世界：`[Nocturne] hud fixture scenario=normal target=A ...`、`world enabled features=names,esp,traj,ore scale=100 color=22ffdd`、`hud inventory occupied=2 total=5`、`hud layout loaded defaults`、`ores filter=all marks=0`；截图 `forge/legacy-01-ingame-v2.png`（`legacy-01-ingame.png` 为进入前世界列表，保留）。
- F8 按住 ~450ms：日志 `[Nocturne] Fixture reset requested`、`Teleported NocturneTest to 0.5, 4.0, 0.5`；截图 `forge/legacy-02-f8.png`。
- 日志检查（`forge/legacy-client.log`）：`module fault` 0、`FATAL` 0、`Exception` 0、`NullPointerException` 0、`IllegalStateException` 0、`tick fault` 0、`names failed` 0。

## B. Fabric 1.21.1 产品路径（PASS）
启动（隔离桌面内，`fabric/launch.json`）：
```
NOCTURNE_STATE=/tmp/r54-verify/fabric-state NOCTURNE_GUI_STATE=/tmp/r54-verify/fabric-state \
TEST_SAVE=/tmp/r54-verify/fabric-save/Reference PROBE_JAR=/tmp/nocturne-r5.4/fabric/1.21.1-probe.jar \
PROBE_QUICKPLAY=1 PROBE_GUI_SCALE=1 bash probe/fabric/run.sh ~/.cache/nocturne-fabric-p00/1.21.1 \
> evidence/r5.4-catalog-2027-01-01/fabric/client.log 2>&1
```
- Quickplay 进入世界：`NocturneTest joined the game`、`nameScale 100 fontHeight 9`、`hud layout loaded defaults`、`killaura/scaffold state=disabled`。
- request/ack（`fabric/requests.json`，`runtime=53a3a000-0000-4000-8000-000000000002`）：`names`→active、`nameScale 2 175`→active、`worldEsp`→active、`hudTarget/hudArrayList/hudKeystrokes/hudInventory`→active、`hudPotions/hudNotifications/worldTraj`→idle、`worldOre`→active、`killAura`→active、`scaffold`→no-material、`stealer`→idle、`invManager`→idle；15 条 ack 首行均精确回显。
- 渲染/HUD：日志 `nameScale 175 fontHeight 16`、`killaura state=active`、`scaffold state=no_material`、`world feature ore=true`、`ores filter=all marks=0`、`stealer/invmanager enabled=true`；截图 `fabric/01-modules-enabled.png` 可见 Target HUD、ArrayList（Name Tags/Scaffold/Kill Aura/Stealer/Inventory Manager/Trajectories/Ore ESP）、Potions、Inventory、Keystrokes，布局正常无错位/缺失（RENDER_ALL 默认 Invocation 的 width/height/partial 路径正常）。
- Pause（`02-pause.png`）→ Save and Quit（`03-title.png`，`04-worldlist.png`）：`fabric/ack-after-leave.txt` 变为 `... invManager 15 true / not-ready 65444131008001`；日志 `killaura/scaffold state=paused:screen` → 保存/停服 → `killaura/scaffold world changed/state=idle`。
- 重新点选同一参考世界（`fabric/05-rejoined-inworld.png`）：`fabric/ack-after-rejoin.txt` 恢复 `... invManager 15 true / idle 65501646724505`；日志 284-297 行：`joined the game`、`world feature ore=true`、`killaura state=active`、`scaffold state=no_material`、`ores filter=all marks=0`、`killaura damage id=240 health=8.0/6.0/4.0`；截图 HUD 全部重新应用。
- 日志检查（`fabric/client-full.log`，294 行世界内干净快照）：`module fault` 0、`FATAL` 0、`IllegalStateException` 0、`tick fault` 0、`NullPointerException` 0、`Settings must be used` 0、`world render unavailable` 0。既有环境告警与 R5.3 同类：2 条资源对象 `NoSuchFileException`、`Narrator` flite 缺失。
- 说明：重启中断后 `fabric/client.log` 又被追加了 23:31:19 起的 `Audio device was lost` / `java.lang.IllegalStateException: Failed to open OpenAL device`（SoundSystem 初始化，重复约 10 次/行区间），发生在桌面/音频设备拆除时、与 Nocturne 模块无关；世界内证据以 `client-full.log`（294 行）为准。

## C. Fabric 26.3 基础 smoke（PARTIAL）
启动（`fabric26/launch.json`）：沿用 R5.3 方式，`TEST_SAVE=/tmp/r54-verify/f26-save/Reference`（1.8.9 fixture 存档副本）、`PROBE_JAR=/home/liuyyx/.cache/nocturne-fabric-p00/26.3/probe.jar`（sha 与 `/tmp/nocturne-r5.4/fabric/26.3-probe.jar` 一致）、`PROBE_QUICKPLAY=1`、`PROBE_GUI_SCALE=1`、Java 25，日志 `fabric26/client.log`。
- 旧版存档升级：确认 “I Know What I'm Doing!”（`01-status.png`）→ “Upgrading World Completed / Yes”（`02-ingame.png`）→ 进入世界。
- 进入世界：`System chat: NocturneTest joined the game`、`killaura/scaffold world changed/state=disabled`；截图 `fabric26/03-ingame.png` 可见 Target HUD（NocturneTest HP 20/20）、Potions（No effects）、Inventory、Keystrokes。
- request/ack（`fabric26/requests.json`）：`names 1 true`→active、`nameScale 2 175`→active、`hudArrayList 3 true`→active、`worldEsp 4 true`→active；`fabric26/ack.txt` 记录最后 ack；截图 `fabric26/04-modules-enabled.png` 中 ArrayList 出现 `Name Tags`、`ESP`，HUD 无错位。
- 日志检查（`fabric26/client.log`，265 行）：`module fault` 0、`FATAL` 0、`tick fault` 0、`NullPointerException` 0、`IllegalStateException` 0；`Exception` 为既有离线/资源环境告警（资源对象 `NoSuchFileException`、离线 auth 401 `InvalidCredentialsException`、`Narrator` flite、Realms SignedJWT）；另有 `Failed to fetch mob spawner entity` 既有维度环境告警。26.3 路径未观察到 `nameScale ... fontHeight ...` 日志行（ack active + ArrayList 已反映生效）。
- 未覆盖（PARTIAL 原因）：未做 leave/rejoin、未在近处实体直接目击 ESP/NameTag 画面、未发其余模块请求。

## 未覆盖总表（不扩大 PASS）
1. 未做性能测量/帧时/内存对比；未做任何模块故障注入/恢复（由离线 `ModuleCatalogTest` / `ModuleRuntimeTest` 覆盖）。
2. 真机仅覆盖：Forge 1.8.9 产品 + legacy/fixture、Fabric 1.21.1 产品（均含一次离世重进）、Fabric 26.3 基础 smoke；其余 Fabric 版本、Forge 其它版本未测。
3. Forge 产品截图未直接目击 NameTag 文本（pig ESP 框/圈与 `names=true`、nameScale ack 已确认）；Fabric overlay GUI/焦点/Right Shift 未覆盖。
4. 26.3 未做离世重进、无 `nameScale` 日志、无实体近景。
5. 第一轮后系统重启清空 `/tmp`；26.3 使用缓存同 sha 产物补齐；`fabric/client.log` 末尾 OpenAL 异常为环境音频拆除噪声。

## 证据清单
- 根：`summary.md`、`jars.sha256`。
- `forge/`：`launch.json`、`legacy-launch.json`、`client.log`/`client-full.log`、`legacy-client.log`、`game-initial.log`、`game-after-leave.log`、`game-after-rejoin.log`、`requests-initial.json`、`ack-initial.txt`、`ack-after-leave.txt`、`ack-after-rejoin.txt`、`hello-initial.txt`、`hello-after-rejoin.txt`；截图 `01-ingame-modules.png`、`02-pause.png`、`03-title-after-quit.png`、`04-rejoined.png`、`legacy-01-ingame-v2.png`、`legacy-02-f8.png`（`legacy-01-ingame.png` 为列表页）。
- `fabric/`：`launch.json`、`client.log`（含重启后环境音频日志）、`client-full.log`（世界内快照 294 行）、`requests.json`、`ack-initial.txt`、`ack-after-leave.txt`、`ack-after-rejoin.txt`、`hello-initial.txt`；截图 `01-modules-enabled.png`、`02-pause.png`、`03-title.png`、`04-worldlist.png`、`05-rejoined-inworld.png`。
- `fabric26/`：`launch.json`、`client.log`/`client-full.log`/`client-full-post-audio-loss.log`、`request.txt`、`requests.json`、`ack.txt`、`hello.txt`；截图 `01-status.png`、`02-ingame.png`、`03-ingame.png`、`04-modules-enabled.png`。
- 隔离桌面最终 `stopped`；无残留游戏/测试进程。
