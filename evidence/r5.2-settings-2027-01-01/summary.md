# R5.2 设置同步/应用/生命周期归 Host、Markers 去状态所有权 真机验证（2027-01-01）

结论：
- **A. Forge 1.8.9 产品路径：PASS**
- **A-l. Forge 1.8.9 legacy/fixture 路径：PASS**
- **B. Fabric 1.21.1 产品路径：PASS**（设置变更走等价真实 request 协议；`--overlay` 用真实 Right Shift 按下/松开验证）
- **C. Fabric 26.3 基础 smoke：PARTIAL**（进世界、HUD 正常、无 FATAL/owner/IllegalStateException；无近处实体，名称标签渲染未直接目击）

环境与流程约束：
- 全程仅使用隔离桌面 `mcp-niri_cua_isolated`，未使用宿主桌面/`mcp-niri_cua`；测试前清理了上一代理残留的隔离桌面/Forge 进程；测试后已 `desktop --action stop`，`status=stopped`，无残留 java/gui/Xvfb 进程。
- 未修改产品源码、未 commit/push；使用独立临时 state/game 目录（`/tmp/r52-verify/...`）与 Reference 存档副本，未触碰用户真实存档/state。
- 本 summary 只基于本次新运行写入的 `forge/`、`fabric/`、`fabric26/` 证据；早先旧半成品/计划目录已清理，不纳入提交。

## 产物校验
- Forge 1.8.9：`/tmp/nocturne-r5.2/forge-game/mods/nocturne-probe.jar`（448917 B）
  sha256 `e92ff65b862eadf6a21f6145a8c337b8989fb2e061e2f47605eb8a0eacf64aec`，与期望一致；复制到 `/tmp/r52-verify/forge-game/mods/` 后 sha 一致，mtime 置未来避免重建。
- Fabric 1.21.1：`~/.cache/nocturne-fabric-p00/1.21.1/probe.jar`（308796 B）
  sha256 `27d47c0d6bb4a92ef1824bf7d6cd8022044cee20b7548af96f8c99059de4051e`（记录于 `fabric/jar.sha256`；与旧缓存不同）。
- Fabric 26.3：`~/.cache/nocturne-fabric-p00/26.3/probe.jar`（305477 B）
  sha256 `4a0a2016a474010cbea24e987c94d00e8f569b9c7d7077ffb4dff637ae1d04c1`（记录于 `fabric26/jar.sha256`）。

## A. Forge 1.8.9 产品路径（PASS）
启动：隔离桌面内 `NOCTURNE_SOFTWARE_GL=1 NOCTURNE_STATE=/tmp/r52-verify/forge-state NOCTURNE_GAME_DIR=/tmp/r52-verify/forge-game probe/forge189/run.sh --product`；真实点选 Title → Singleplayer → Reference 进入世界；随后启动同 state 的 `nocturne-gui`。

- 协议文件正常：`hello=45107987346400`；GUI 生成 `runtime=de152bf2-9cf1-f2cf-0bc2-86bebca388a3`、`overlay-key=RSHIFT`；GUI 启动同步 26 项设置（revision 1..26），`ack` 首行与 `request` 一致，末条 `hudInventory 26 true` 第二行 `active ...`；`latency.jsonl` 26 行（GUI 队列发布到首帧，20–83ms）。
- 真实 GUI click 修改 names：点击 Name tags 复选框 → `request` `names 27 false`，`ack` 首行精确匹配、第二行仅时间戳（Applied 语义，names 关闭）；再次点击 → `names 28 true`，`ack` 第二行 `active 45266434083608`；游戏日志 `[Nocturne] world feature names=false/true` 对应出现；`latency.jsonl` 记录 56ms/39ms。
- 真实 GUI click 修改 nameScale：点击滑块 → `nameScale 29 175`，`ack` 首行匹配、第二行 `active 45281527666561`（latency 31ms），`gui.conf` 保存 `nameScale 175`；再点击滑块左端 → `nameScale 30 55`，`ack` `active ...`（latency 10ms）。
- 渲染效果实见：`/summon Pig 0 149 2` 后截图 `17-pig-names-175.png` 中 Pig 上方名称标签明显较大；切到 55 后（鼠标转动视角）`31-pig-55-label.png` 中同一 Pig 名称标签明显变小、ESP 框仍在（`30-pig-55-clear.png`、`31-pig-55-label.png`）。
- 离开/重进：菜单 Save and Quit to Title 后 `ack` 变为 `nameScale 30 55\nnot-ready 45601803963763`（applied 已清、request 保持）；日志 `world left; cleared world features`、`hud left world`、`world feature names=false`。重新进入同一存档后 `ack` 回到 `active 45631911586428`，日志 `world entered; marks reset`、`world feature names=true`、HUD inventory bound/occupied=2 total=5，NameTag/HUD 正常；仅单个 `Nocturne settings` 线程（`threads.txt`，Linux comm 截断显示 `Nocturne settin`=1，总线程 98），无并发 ack/双 worker 异常。
- 日志检查（`forge/client.log`）：`FATAL` 0、`IllegalStateException` 0、`Settings must be used on its owner thread` 0、`tick fault` 0、`module fault` 0、`NullPointerException` 0、`Exception` 0、`world render unavailable` 0、`names failed` 0；无 `frames.jsonl`。

## A-l. Forge 1.8.9 legacy/fixture 路径（PASS）
- 启动：不设置 `NOCTURNE_STATE`（`env -u NOCTURNE_STATE -u NOCTURNE_GUI_STATE`），`NOCTURNE_HUD=1 NOCTURNE_WORLD=1`，独立 `/tmp/r52-verify/legacy-game` 与 Reference 副本。
- 进入世界：日志 `hud enabled`、`world overlay registered`、`world enabled features=names,esp,traj,ore scale=100 color=22ffdd`；截图 `44-legacy-f8.png` 可见 legacy HUD fixture 面板与 world markers。
- F8 归位：按住 F8 约 400ms（短按 15ms 未跨 tick 捕获）后日志 `[Nocturne] Fixture reset requested`、`Teleported NocturneTest to 0.5, 4.0, 0.5`。
- `legacy-client.log` 统计：`FATAL` 0、`Exception` 0、`NullPointerException` 0、`IllegalStateException` 0、`Settings must be used` 0、`tick fault` 0、`module fault` 0、`names failed` 0；legacy 路径未实例化 Settings（日志无 Settings 相关异常）。

## B. Fabric 1.21.1 产品路径（PASS）
- 启动：隔离桌面内 `probe/fabric/run.sh ~/.cache/nocturne-fabric-p00/1.21.1`，`PROBE_JAR` 指向上表 probe.jar、`TEST_SAVE` 副本、`PROBE_QUICKPLAY=1`、独立 `NOCTURNE_STATE=/tmp/r52-verify/fabric-state`。自动进入 Reference（New World）单人世界，日志 `joined the game`，`nameScale 100 fontHeight 9`、`hud layout loaded defaults`。
- 同 state 启动 `nocturne-gui --overlay`：生成 `runtime=809b1dd4-ff27-db7f-f7c4-5ce54a477c4b`、`overlay-key=RSHIFT`、`hello=45743098133582`；同步 26 项 revision 1..26，`ack` 末条 `hudInventory 26 true\nactive ...`；`latency.jsonl` 26 行（5–15ms 量级）。
- 等价真实 request 协议修改（同 runtime session、递增 revision）：
  - `names 27 false` → `ack` 首行精确匹配、第二行时间戳（Applied），latency 12ms；
  - `names 28 true` → `ack` 第二行 `active 45785412519749`，latency 5ms；
  - `nameScale 29 175` → `ack` 第二行 `active 45786217856024`，latency 7ms；日志 `[Nocturne] nameScale 175 fontHeight 16`（此前默认 100/fontHeight 9），确认渲染字号状态变化。
- `--overlay` 真实按键焦点：游戏中按住 `Shift_R` → `hold` 写为 `open 45806406461971`，窗口列表出现 id=3 `Nocturne · Controls` 且聚焦，游戏取消聚焦（截图 `03-overlay-held.png`）；松开后 `hold` 写为 `closed 45808456188487`，窗口列表只剩 Minecraft 且重新聚焦（截图 `04-overlay-released.png`）。保持/松开焦点正常。
- 离开/重进：Save and Quit to Title 后 `ack` 为 `nameScale 29 175\nnot-ready 45839318310160`（applied 清空），日志 `Stop server`/保存完成；重新选择 Reference 进入后 `ack` 回到 `active 45868376749010`，日志重新应用 `nameScale 175 fontHeight 16`，HUD notices/ore 正常；`threads.txt` 仅 1 个 `Nocturne settings` 线程（comm 截断，总线程 78）。
- 日志检查（`fabric/client.log`）：`FATAL` 0、`IllegalStateException` 0、`Settings must be used on its owner thread` 0、`tick fault` 0、`module fault` 0、`NullPointerException` 0、`world render unavailable` 0。`Exception` 16 条均为既有离线/资源环境告警（缺资源对象、离线 auth 401、Narrator flite 缺失、icon 设置失败），非本改动异常。

## C. Fabric 26.3 基础 smoke（PARTIAL）
- 使用 `probe/fabric/run.sh ~/.cache/nocturne-fabric-p00/26.3`，Java 25，独立 `NOCTURNE_STATE=/tmp/r52-verify/f26-state`，复制 Reference 存档；因存档版本较旧，在隔离桌面内点击 “I Know What I'm Doing!” 升级副本并点击 “Yes” 加入世界（修改仅发生在临时副本）。
- 进入世界后日志 `NocturneTest joined the game`，`killaura/scaffold world changed`；截图 `05-world.png`/`06-world-settled.png` 可见 Nocturne HUD 面板（Nocturne HUD 列表、Inventory、Keystrokes、Target 等）。
- 日志：`FATAL` 0、`IllegalStateException` 0、`Settings must be used` 0、`NullPointerException` 0、`tick fault` 0、`module fault` 0；存在既有环境 Exception（缺资源对象、离线 auth/Realms 401、Narrator、icon）。
- 未覆盖/限制：未启动 26.3 GUI、未发送设置请求、未在近处生成实体，因此**名称标签渲染未直接确认**；`world feature/nameScale` 日志在该分支未输出。仅列为基础启动/进世界/HUD smoke PARTIAL。

## 未覆盖 / 说明（不扩大 PASS）
- Forge 的 names/nameScale 用真实 GUI click 验证；Fabric 1.21.1 的 names/nameScale 用同 runtime session 的等价 request 文件协议验证（未在 Fabric GUI 内真实点击修改值；Fabric overlay 真实按键显示/隐藏已验）。
- Fabric 26.3 仅做基础 smoke（见 C），未做设置同步/离开重进/overlay/名称标签逐项验证。
- 未测物理真机鼠标高 DPI、多客户端并发、host 崩溃恢复；未验证 Fabric 1.21.1 legacy（无 state）路径（任务未要求）。
- 已知测试输入现象（非产品缺陷）：Forge 聊天 xdotool/wl-copy 在 XWayland 下对特殊字符/大写偶发输入异常，最终通过 mcp clipboard 精确粘贴完成 `/summon`、F8 需按住跨 tick；Fabric 截图缩放尺寸随质量变化影响点击坐标换算，均已按新截图换算处理。

## 证据清单
- Forge：`forge/client.log`（产品）、`forge/legacy-client.log`（legacy）、`forge/launch.json`、`forge/launch-legacy.json`、`forge/gui-launch.json`、`forge/threads.txt`、`forge/jar-expected.sha256`、`forge/gui.log`、`forge/state/*`（s1–s6 request/ack/runtime/hello、gui-final.conf、final-request/ack、latency.jsonl），截图 `04-title.png`、`06-worldlist.png`、`08-ingame.png`、`10-gui.png`、`11-gui-names-off.png`、`17-pig-names-175.png`、`31-pig-55-label.png`、`32-pause.png`、`33-title-after-quit.png`、`36-rejoin-ingame.png`、`41-legacy-title.png`、`43-legacy-ingame.png`、`44-legacy-f8.png`、`45-legacy-f8-hold.png` 等。
- Fabric 1.21.1：`fabric/client.log`、`fabric/launch.json`、`fabric/gui-launch.json`、`fabric/gui.log`、`fabric/threads.txt`、`fabric/jar.sha256`、`fabric/state/*`（names-27/28、nameScale-29、after-leave/after-rejoin、hold-after-release），截图 `01-launch.png`、`02-names-175.png`、`03-overlay-held.png`、`04-overlay-released.png`、`05-pause.png`、`06-title.png`、`07-worldlist.png`、`08-rejoin.png`。
- Fabric 26.3：`fabric26/client.log`、`fabric26/launch.json`、`fabric26/jar.sha256`、截图 `01-launch.png`、`02-ingame.png`、`03-world.png`、`04-ingame.png`、`05-world.png`、`06-world-settled.png`。
- 隔离桌面最终状态：`stopped`；无残留测试进程。
