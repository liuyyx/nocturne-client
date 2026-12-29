# R4 Fabric 1.16.5 共享路径真机验证（2026-12-29）

## 结论：PASS（核心 R1/R2 共享路径；未覆盖项见下）
- **构建/共享桥接**：使用 `~/.cache/nocturne-fabric-p00/1.16.5/probe.jar` 复制到 `/tmp/r4-1165/probe.jar`（**262514 B**，2026-12-29 19:06:52，sha256 `af088fe89e59024e1c6cb00a489d2b672a22db2cae36c14cd7a567b7a6a2d6ff`）；`probe/fabric/1.16.5/Host.java` 直接连接共享 `WorldPresenter`/`NameTagPresenter`/`StealerPresenter`/`InvManagerPresenter`/`InventoryRuntime`/`HudPresenter`（无旧 World/Stealer Overlay 类参与）；日志仅见统一 `[Nocturne]` 输出，无旧 names/StealerOverlay 双份日志。无 `NOCTURNE_FRAMES`/FIXTURE；临时 state `/tmp/r4-1165/state`，存档为 1.8.9 `新的世界` 副本经 1.16.5 升级（`00-upgrade.png` 确认）。
- **NameTag（R1）：PASS** — `names=true,nameScale=100`：Villager/Pig 各显示单个青色 `Entity` 标签，无旧层双画（`01-names-100.png`）；`names=false`：toast `Name Tags disabled`、所有标签消失（`02-names-off.png`）；`names=true` + `nameScale=150`：日志 `nameScale 150 fontHeight 14`，标签明显放大（`03-names-150.png`）；F5 第三人称标签随相机正常（`04-thirdperson.png`）；恢复 `nameScale 100`（`nameScale 100 fontHeight 9`、`05`）。离世重进后 names 标签按设置恢复（`11-rejoin.png` 可见青色标签）。
- **Stealer（R2）：PASS** — 普通箱（`Chest`）放 diamond_sword：`stealer enabled=true`、`menu open rows=3 title=Chest chestCount=1 invCount=2`、`chest slot=0 item=diamond_sword count=1`、`take slot=0 item=diamond_sword name=diamond_sword count=1 window=1`、`close reason=no_eligible chestCount=0 invCount=3`；背包 2→3（含此前 2 件），HUD 更新（`06-stealer-sword.png`）；ack `stealer 22 true | idle`；关闭 `stealer=false` 正常。
- **InvManager（R2）：PASS** — 创造模式先测无处理（Host 只处理生存 `InventoryScreen`；切生存后生效）；主背包 `[dirt10,diamond5,dirt10,stone3]` + hotbar dirt×5：
  - `invmanager menu open invCount=33`、before slot0 dirt5 / slot9 dirt10 / slot10 diamond5 / slot11 dirt10 / slot12 stone3
  - `invmanager plan moves=3 clicks=7 invCount=33`、move 1/3 `slots=11,9`、2/3 `slots=12,10,12`、3/3 `slots=12,11`
  - `sorted moves=3 clicks=7 invCount=33`、`clean invCount=33`、after slot0 dirt5（hotbar 不变）、slot9 dirt20、slot10 stone3、slot11 diamond5（`07-invmanager-sorted.png` 背包 20/3/5 + hotbar dirt5，HUD inventory `5 | 20 3 5`）
  - 背包打开时 `invManager=false` → `enabled=false`、`stop reason=disabled`（`08-invmanager-disabled.png`）；ack `invManager 31 true | active` → `32 false`。
- **HUD inventory 快照**：`07` 显示确认快照 `[5 | 20 3 5]`，离世重进后 `11-rejoin.png` 仍为该快照；HUD 其余组件（Target self `Player HP 20/20`、Keybinds、Potions、ArrayList、Keystrokes）均正常（Host `HudPresenter` 共享）。
- **离世/重进清理：PASS** — Esc→Save and Quit 日志 `NocturneTest left the game`/`Stopping server`，ack `not-ready`（无 active）；重进 `joined the game`（升级加载约 15s），日志仅 `killaura/scaffold world changed`，无 target/plan 残留、无后续 stealer/invmanager 写入；HUD/names 恢复（`11-rejoin.png`）。
- **异常**：无 confirm-mismatch/write_rejected/fault/产品栈；`FATAL` 0、`Exception` 1 为 `Realms Notification Availability checker` 离线授权失败（既有非产品异常，`launch.log`）；`world render unavailable` 0；无 `frames.jsonl`。

## 环境/运行说明
- 严格仅隔离桌面 `mcp-niri_cua_isolated`（先 stop 清理；未提交/未改源码）；手动启动 1.16.5：`/usr/lib/jvm/java-8-openjdk/bin/java -Xmx2G -cp "$(< cache/classpath)" net.fabricmc.loader.impl.launch.knot.KnotClient … --width 960 --height 600`（`run.sh` 位于证据）；原因：当前 `probe/fabric/run.sh` 期望 `cache/fabric-api.jar`，但 1.16.5 缓存为 `mods/*.jar`（未修改仓库脚本）；工作目录 `/tmp/r4-1165/work`（复制 cache/mods + probe.jar + saves/Reference）；`options.txt lang:en_us`；标题菜单/世界列表/升级确认用隔离桌面点击；state/request 串行 + 手写 runtime marker 采样 ack。
- 输入：`wl-copy` + ctrl+v 聊天正常；1.16.5 `/replaceitem` 无 1.8 的 metadata 参数（正确语法 `… minecraft:dirt 5`）；创造模式背包不受 InvManager 处理（切 survival 后正常）。
- 游戏已关闭、隔离桌面已停止（`state: stopped`），无残留进程。

## 证据
`evidence/r4-anchors-2026-12-29/1165/`：
`summary.md`、`launch.log`、`run.sh`、`launch.json`、`request`、`ack`、`runtime`、`latency.jsonl`、`hello`、`00-title.png`、`00-worldlist.png`、`00-upgrade.png`、`00-ingame.png`、`00-scene.png`、`01-names-100.png`、`02-names-off.png`、`03-names-150.png`、`04-thirdperson.png`、`05-names-100-restored.png`、`06-stealer-sword.png`、`07-invmanager-sorted.png`、`08-invmanager-disabled.png`、`09-pause.png`、`10-rejoin-prompt.png`、`11-rejoin.png`。

## 未覆盖
- 未测 `stealer=false` 开箱不取物（前轮 Forge/1.16.5 已覆）；未测大箱/末影箱/中文标题 locale；未测 nameScale 50/200 与第三人称 F5 之外相机角度。
- 未测 InvManager 创造背包（确认不处理）、手动冲突、`screen_closed` 停止路径（本轮在打开时禁用 `reason=disabled`）；未做多人 guard。
- 1.16.5 `probe/fabric/run.sh` 与缓存 `mods/*.jar` 不匹配（测试用等价手动启动；未改仓库脚本）。
