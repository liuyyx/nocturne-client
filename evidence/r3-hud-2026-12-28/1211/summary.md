# R3 Fabric 1.21.1 HUD 快速回归（2026-12-28）

## 结论
- **probe.jar：PASS（当前源码构建产物）** — `~/.cache/nocturne-fabric-p00/1.21.1/probe.jar`，**263904 B**，2026-12-28 21:14:34，sha256 `37edf2d87f833cea0b5c3df69552c5d1fc50430a451627392c87ce201c4e2d95`；当前 `HudPresenter.java` 修改时间 21:13:27，fix2 构建日志 `fabric-build-1.21.1.log` 于 21:14 构建 PASS（本轮尝试现场重建因临时 remapped baseline 目录被清理未重跑，未覆盖缓存 jar）。
- **HUD 渲染：PASS** — 7 项 `hud*` 开启后目标/列表/键位/按键/药水/背包正常渲染；全关后全部消失、world 标签仍显示；重开全部恢复；无异常/无双画。
- **离世清理：PASS** — 日志 `NocturneTest left the game`、`Stopping server`，ack 变 `not-ready`（无 active）。
- 无 `frames.jsonl`、`FATAL` 0、`world render unavailable` 0、`world tick unavailable` 0；Exception 18 为既有离线认证/publickeys、缺失 assets、Narrator 等启动告警。

## 环境/命令
- 严格仅隔离桌面 `mcp-niri_cua_isolated`（先 stop 清理；未提交/未改源码；无 GUI overlay；`desktop keep`）；未设 FRAMES/FIXTURE/WORLD_ALIGN。
- 启动：`NOCTURNE_STATE=/tmp/r3hud/1211/state TEST_SAVE=/tmp/r3hud/1211/save PROBE_JAR=<cache>/probe.jar PROBE_QUICKPLAY=1 bash probe/fabric/run.sh <cache>/1.21.1`；Welcome→Continue 入世；会话 `88888888-9999-aaaa-bbbb-cccccccccccc`（state/request 直接写入 + ack）。
- 场景：`/gamemode survival`、`/fill 5 100 -3 8 100 4 stone`、`/tp @s 6.5 101 -1.5 0 0`、`/summon minecraft:pig 6.5 101 2.5`、`/give stone 16/apple 3`、`/effect give @s speed 60 1`。

## 关键日志/截图
- 7 项 HUD `true`（ack `hudTarget 2 true` … `hudInventory 8 true`）：`01-hud-all.png` 显示 Target self 面板（`Player HP 20/20 ARM...`）、ArrayList（顶部右侧 ESP/Name Tags，部分被原版 toast 遮挡）、Keybinds（Menu RSHIFT）、Potions（`Speed II`）、Inventory（16/3）、Keystrokes（WASD/LMB/RMB/Shift/SPC）；原版 toast 非自定义 HUD 通知。
- 7 项 `false`：`02-hud-all-off.png` 全部 HUD 面板消失，仅 world 标签保留。
- 重新 `true`：`03-hud-restored.png` 全部 HUD 恢复；无构造/运行异常、无双画。
- 离世：Esc→Save and Quit（`04-pause.png`、`05-title.png`）→ ack `hudInventory 22 true | not-ready`，无 active；runtime marker 未写时 status 为空/active 未采样（本轮为 leave 清理验证）。
- `request`/`ack`/`latency.jsonl`/`hello`/`launch.log`/`launch.json` 已保存；无 `frames.jsonl`；游戏关闭、隔离桌面已停止（`state: stopped`），无残留进程。

## 未覆盖
- Fabric 侧 HUD 编辑器/键位（Fabric 未实现，仅 Forge）；自定义 HUD Notifications 提示未主动触发（仅原版 toast）；离世后未重进验证 HUD 恢复；`hudInventory` runtime active 未单独采样（leave 后 `not-ready` 已确认无残留）。
- 未现场重新执行 Fabric `build.sh`（依赖 remapped baseline 临时目录已清理；缓存 jar 为 21:14 当前源码构建，sha 已记录）。

## 证据
`evidence/r3-hud-2026-12-28/1211/`：
`summary.md`、`launch.log`、`launch.json`、`r3hud-fabric-build.log`、`01-hud-all.png`、`02-hud-all-off.png`、`03-hud-restored.png`、`04-pause.png`、`05-title.png`、`request`、`ack`、`runtime`、`latency.jsonl`、`hello`。
