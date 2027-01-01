# P15.1 Fabric 1.21.1 自定义世界设置与重进后功能验证（2027-01-01，HEAD c6e4539b）

## 结论:PASS
- 空 saves/state 下原生 UI 创建自定义世界成功：**Superflat + seed 12345**；进入平坦草地世界（y=-60，有 Slime）。
- 首次进入后通过 GUI overlay 开启 Name tags/worldEsp 生效（Slime 显示单个 `Entity` 标签+ESP 框，HUD 正常）。
- Save and Quit 保存正常；同一存档重启重进成功（同坐标/世界），再次通过 GUI 开启 Name tags/worldEsp 生效、HUD 正常；无 FATAL/render unavailable/frames。

## 环境/构建/启动
- 严格仅隔离桌面 `mcp-niri_cua_isolated`；清理残留；不提交/推送；无 FRAMES/FIXTURE。
- 仓库 HEAD `c6e4539b`（工作树干净）；用 `probe/fabric/build.sh` 从当前源码构建最新 jar 到临时缓存 `/tmp/p12-bow-fabric-cache/1.21.1/probe.jar`（**301663 B**，sha256 `b7507292a672f9a4b0146cd002aeb6f65554983e70611e715dc002cb4a5ed7c6`；未改原 cache/仓库源码）→ `/tmp/p15c-1211/work/mods/probe.jar`，并复制 `fabric-api.jar`。
- 固定临时 gameDir `/tmp/p15c-1211/work`（**空 saves**，`saves/` 由游戏创建）+ 临时 state `/tmp/p15c-1211/state`；无 quickplay/预置存档/配置；Java 21 KnotClient（`--gameDir /tmp/p15c-1211/work --assetsDir ~/.cache/nocturne-fabric-p00/1.21.1/assets --assetIndex 17 --width 960 --height 600`），日志 `launch.log`/`relaunch.log`。
- 外置 GUI：`gui/target/debug/nocturne-gui --overlay`，按隔离桌面环境启动（`DISPLAY=:3`+`XAUTHORITY=<isolated>/Xauthority`+`WAYLAND_DISPLAY=wayland-1`+`XDG_RUNTIME_DIR=<isolated>/run`+`NOCTURNE_STATE/NOCTURNE_GUI_STATE=/tmp/p15c-1211/state`）；`gui.log` 仅 MESA DRI3 环境警告。

## 1. 原生 UI 创建自定义世界
- 启动 24s 后 Welcome/Continue `(640,735)` → 主菜单 Singleplayer `(640,400)` → Create New World（`01-create-world.png`）→ 点 World 标签 `(640,80)`（`02-world-tab.png`）。
- 点 World Type `(400,177)` 一次选择 **Superflat**；点 Seed 输入框 `(640,303)` 输入 `12345`；`04-seed-entered.png` 显示 **World Type: Superflat / Seed: 12345**。
- 点 Create New World `(400,736)` → 生成/加载约 22s → 进入世界（`05-superflat-world.png`）：平坦草地、视野内多只 Slime、HUD 正常。
- 日志（`launch.log` 09:05:47–48）：`logged in ... at (9.5, -60.0, -1.5)`；`[Nocturne] killaura world changed`、`[Nocturne] scaffold world changed`、`[Nocturne] nameScale 100 fontHeight 9`。

## 2. 首次进入 GUI 开启 Name tags/worldEsp
- 启动 overlay GUI，xdotool 物理 `Shift_R` → `hold=open`（GUI 稳定显示，`06-gui-open.png` Visuals 页 Name tags 已勾选；切 MODULES 页 `07-modules-tab.png` 见 World: Visible boxes / Trajectories 勾选）。
- 真实点击（desk-input）：Modules 页 `Visible boxes`（worldEsp）(1227,119) 关→开；Visuals 页 `Name tags` (503,120) 关→开；`08-gui-enabled.png` 两项均勾选；request/ack 末条 `names 30 true`（ak `... names 30 true | active ...`）；`gui.conf`：`names true`、`worldEsp true`、HUD 7 项 true。
- 松开 Shift_R 回游戏（`09-game-names-esp.png`）：视野多只 Slime 显示青色 `Entity` 标签 + 青色 ESP 框；toast `Name Tags enabled x2`；ArrayList `ESP/Ore ESP` 及 HUD 正常。
- 异常：`FATAL` 0、`Exception` 18（离线 auth/缺 assets 环境告警）、`world render unavailable` 0、无 `frames.jsonl`。

## 3. 保存退出 + 重启同一存档重进 + 再开功能
- 停止 GUI 后按 Esc → 暂停菜单（`10-pause.png`）→ 点击 Save and Quit to Title `(640,570)`：
  - 日志 `ThreadedAnvilChunkStorage (DIM1)/(DIM-1): All chunks are saved`、`ThreadedAnvilChunkStorage: All dimensions are saved`（09:07:11）；`10b-title-after-quit.png` 回到标题；存档生成 `/tmp/p15c-1211/work/saves/New World`。
- 停止游戏后使用同一 gameDir/state **重启**：Singleplayer 世界列表（`11-relaunch-world-list.png`）→ 选 `New World` → Play Selected World → 重进成功（`11b-rejoin-world.png`）：09:07:48 `logged in ... at (9.5, -60.0, -1.5)`（同 Superflat 世界/坐标）；日志 `nameScale 100 fontHeight 9`、`killaura/scaffold world changed`；ack `names 30 true`。
- 重启后重新启动 overlay GUI（新会话 `13554fe4-5e71-ec25-c9a1-453bf7818ddb`），物理 Shift_R 打开，再次点击 Visible boxes 与 Name tags 关→开；request/ack `names 30 true`；`gui.conf` 确认 `names true`、`worldEsp true`；`12-gui-rejoin.png` 复选框勾选；松开后 `13-rejoin-names-esp.png`：Slime 重新显示 `Entity` 标签 + ESP 框、toast `Name Tags enabled x2`、HUD 正常。
- 异常：`relaunch.log` `FATAL` 0、`Exception` 16（离线环境告警）、`world render unavailable` 0、无 `frames.jsonl`；无 confirm-mismatch/write_rejected/fault。

## 清理/未覆盖
- `launch.log`/`relaunch.log`/`launch.json`/`relaunch.json`/`gui.log`/`gui.conf`/`request`/`ack`/`runtime`/`latency.jsonl`/`overlay-key`/`hold` 及 `01`–`13` 截图已保存；游戏/GUI/隔离桌面已停止，无残留；未提交/推送。
- 未覆盖：未用 `/seed` 命令二次校验种子（仅 UI 显示 Superflat + 12345 与平坦 y=-60 世界实测）；未测 Large Biomes/其他世界类型；仅 Fabric 1.21.1；GUI 操作以关→开重复点击确认 ack/生效（非单次开启）；未测更多世界设置（难度/作弊/结构等）。

## 证据
`evidence/p15.1-fabric-customworld-2027-01-01/`：
`summary.md`、`launch.log`、`relaunch.log`、`launch.json`、`relaunch.json`、`gui.log`、`gui.conf`、`request`、`ack`、`runtime`、`latency.jsonl`、`overlay-key`、`hold`、`01-create-world.png`、`02-world-tab.png`、`03-world-type-click.png`、`04-seed-entered.png`、`05-superflat-world.png`、`06-gui-open.png`、`07-modules-tab.png`、`08-gui-enabled.png`、`09-game-names-esp.png`、`10-pause.png`、`10b-title-after-quit.png`、`11-relaunch-world-list.png`、`11b-rejoin-world.png`、`12-gui-rejoin.png`、`13-rejoin-names-esp.png`。
