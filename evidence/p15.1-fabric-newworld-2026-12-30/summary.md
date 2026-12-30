# P12.3/P15.1 Fabric 原生新建世界真机 - 1.21.1（2026-12-30）

## 结论:PASS
- 空 saves/临时 state 首次启动正常；通过原生 UI Singleplayer → Create New World（默认）→ Create 成功创建并进入世界，无崩溃/卡死；HUD 基础渲染正常，`[Nocturne]` 日志/ack/runtime 正常；`Save and Quit to Title` 保存正常，退出游戏后重启同一存档可正常重进。

## 环境/构建
- 严格仅隔离桌面 `mcp-niri_cua_isolated`；清理残留；不提交；无 FRAMES/FIXTURE/GUI。
- `/tmp/nocturne-r4-fix/fabric/1.21.1/probe.jar` → `/tmp/p15-newworld/probe.jar`，**296250 B**，sha256 `c7f236d5a9499b151000fd3e65283f8d89313fa8857f26d97b39ffecd0635eb9`（核实匹配）。
- **空 saves**：`probe/fabric/run.sh ~/.cache/nocturne-fabric-p00/1.21.1`（不设 `TEST_SAVE`/`PROBE_QUICKPLAY`/`FRAMES`/`FIXTURE`），脚本创建全新临时实例 `/tmp/tmp.UEUJjkOrfT`（初始无任何存档；`saves/` 由游戏新建）；临时 state `/tmp/p15-newworld/state`（无预置配置，仅有 runtime UUID 与初始 `names=false` 请求）。
- 首次启动后游戏自写 `options.txt` 并请求 ack（初始 `not-ready`），`launch.log` 含 `Test instance: /tmp/tmp.UEUJjkOrfT` 与 `[Nocturne]` 加载日志。

## 1. 原生新建世界
- 启动 24s 后截图：Welcome/Continue（`00-main-menu.png`）→ 点击 Continue 进入主菜单（`01-main-menu.png`，English 默认语言、Minecraft 1.21.1）。
- 点击 Singleplayer（无存档直接进入 Create New World 屏幕，`02-select-world.png`，默认 world name/settings）→ 点击 Create New World (405,737) → 生成/加载约 22s → 成功进入世界（`03-new-world.png`）。
- 进入日志（`launch.log` 21:04:30）：
  - `NocturneTest[local:E:81155dab] logged in ... at (-62.5, 66.0, 8.5)`
  - `[Nocturne] killaura world changed`、`[Nocturne] scaffold world changed`、`[Nocturne] nameScale 100 fontHeight 9`
  - ack：`names 1 false` / 第二行 `4979667217827`（世界已就绪）；runtime UUID `6ab2c3d4-1111-2222-3333-444455556666`。
- 画面（`03-new-world.png`）：自然地形正常生成，HUD `Player / Menu / Inventory / Keystrokes` 与快捷栏正常，无崩溃/卡死/黑屏；无旧双路径异常/FATAL/render unavailable/frames。

## 2. names/worldEsp 基础渲染与退出
- 请求 `names=true`、`worldEsp=true`：toast `Name Tags enabled` / `ESP enabled`；ack `worldEsp 3 true` + `active 4995116183364`；`04-names-on.png` 显示自然实体有 `Entity` 标签 + 青色 ESP 框（中央单个实体为单个标签/框；左侧 HUD 覆盖区域可见邻近多个自然实体标签重叠，未逐一枚举实体数量）；当前 jar 日志仅输出 `nameScale 100 fontHeight 9`（无旧 `world feature names=true` 行）。随后请求 `names=false`、`worldEsp=false`。
- 退出：按 Escape → Game Menu（`05-pause.png`）→ 点击 `Save and Quit to Title` (640,570)：
  - 日志 `ThreadedAnvilChunkStorage (DIM1): All chunks are saved` / `ThreadedAnvilChunkStorage: All dimensions are saved`（21:05:21）
  - `[Nocturne] killaura world changed`、`[Nocturne] scaffold world changed`（离世清理）
  - `06-title-after-quit.png` 回到标题；点击 Quit Game (819,655) 后进程正常退出（pgrep 无残留）。
- 存档目录：`/tmp/tmp.UEUJjkOrfT/saves/New World/`（`level.dat` 2269B，`DIM1/DIM-1/region/playerdata/stats/...` 已生成；`world-level.dat` 已复制到证据）。

## 3. 同存档重启重进
- 用同一 `--gameDir /tmp/tmp.UEUJjkOrfT` 重启 KnotClient（与 `run.sh` 相同的 classpath/assets/state 启动参数，仅固定 gameDir 以保留同一存档；不设 quickplay），启动至主菜单（`07-relaunch-main.png`）→ Singleplayer → `Select World` 显示 `New World`（2026/12/30 21:05、Survival Mode、Version 1.21.1，`08-relaunch-world-list.png`）→ 选中并点击 `Play Selected World` (405,657)。
- 重进日志（`relaunch.log` 21:06:31）：`logged in ... at (-62.5, 66.0, 8.5)`；`[Nocturne] nameScale 100 fontHeight 9`、`killaura world changed`、`scaffold world changed`；ack `worldEsp 5 false` / 世界 token `5092331018578`；`09-relaunch-world.png` 显示同一地形与 HUD 正常（names/worldEsp 保持 false，无旧标签/旧状态）。
- 再次 Escape → Save and Quit to Title（`10-title-after-quit2.png`）：`All chunks are saved` / `All dimensions are saved`（21:06:42），随后停止桌面/进程。

## 状态/异常/清理/未覆盖
- `launch.log`：`FATAL` 0、`Exception` 18、`world render unavailable` 0、无 `frames.jsonl`；`relaunch.log`：FATAL 0、Exception 16（均为离线 auth/缺 assets 等环境告警）、render unavailable 0、无 frames；无产品异常/崩溃/卡死。
- `request`/`ack`/`runtime`/`latency.jsonl`/`launch.json`/`relaunch.json`/`launch.log`/`relaunch.log`/`world-level.dat` 已保存；游戏进程与隔离桌面已停止，无残留；未提交。
- 未覆盖：仅默认新建世界设置（未测试自定义种子/游戏模式/难度/更多世界选项）；重进时 names/worldEsp 保持关闭，未在重进后再次开启验证标签/框（已在首次进入验证）；自然实体数量未逐一枚举，左侧 HUD 重叠标签未做逐实体双画排除（单实体无重复已有 R1 证据）；重启用固定 gameDir 的自定义启动命令（因 run.sh 使用 mktemp 临时目录），存档/参数与 run.sh 一致；存档位于 /tmp 临时目录（未提交/未持久化）。

## 证据
`evidence/p15.1-fabric-newworld-2026-12-30/`：
`summary.md`、`launch.log`、`relaunch.log`、`launch.json`、`relaunch.json`、`request`、`ack`、`runtime`、`latency.jsonl`、`world-level.dat`、`00-main-menu.png`（Welcome）、`01-main-menu.png`、`02-select-world.png`（Create New World 默认）、`03-new-world.png`、`04-names-on.png`、`05-pause.png`、`06-title-after-quit.png`、`07-relaunch-main.png`、`08-relaunch-world-list.png`、`09-relaunch-world.png`、`10-title-after-quit2.png`。
