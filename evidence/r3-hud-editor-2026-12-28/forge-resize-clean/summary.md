# HUD 编辑器缩放假 FAIL — clean jar 真机补测（Forge 1.8.9，2026-12-28）

## 结论：PASS（clean jar）
- **clean jar**：`/tmp/nocturne-r3-hud-final/forge-game/mods/nocturne-probe.jar`，**323932 B**，2026-12-28 22:03，sha256 `002b0a12134b316d78e116528f0c958063fc648746d305ba748eb31b608ec3c7`；`strings` 检索 `hud debug`/`NOCTURNE_HUD_DEBUG` 计数 0；运行环境显式 `-u NOCTURNE_HUD_DEBUG`。
- **缩放 PASS**：`inventory_hud` 由 `52 136 140 64 1 7` → **`52 136 152 76 1 7`**（Δw+12、Δh+12，snap 4；`hud.conf` 实测）。
- **F8 编辑器**：启动日志 `hud editor key=F8 code=66`（来自证据 `hud-keybinds.conf`）、F8 打开 `hud editor open`；先点选 `inventory_hud` 内部 `(300,520)`。
- **拖动坐标**（xdotool，窗口内容原点/偏移同前；已验证补偿坐标）：`(559,587)` down（hold 0.4s）→ `(585,605)`（0.35s）→ `(599,619)`（0.35s）→ up；Ctrl+S 后 `hud saved /tmp/r3hud/forge/state/hud.conf`，F8 关闭 `hud editor saved`。
- **保存/离世重进**：Esc→Save and Quit 日志 `hud left world: cleared target/inventory`、`world left; cleared world features`，ack `not-ready`（无 active）；重进同存档 `hud.conf` 保持 `inventory_hud 52 136 152 76 1 7`（`03-rejoin.png`）。
- **日志**：无任意 `hud debug` 行（clean jar 0），`FATAL` 0、`Exception` 0、`world render unavailable` 0；无 `frames.jsonl`。

## 环境/清理
- 严格仅隔离桌面 `mcp-niri_cua_isolated`（先 stop 清理；未提交/未改源码）；临时 state `/tmp/r3hud/forge/state`（复制证据 `hud.conf` inventory 52 136 140 64 与 `hud-keybinds.conf` editor=F8，测试后删除临时 hud 配置）、存档副本 `/tmp/r3hud/forge/game`；未设 FRAMES/FIXTURE/WORLD_ALIGN。
- 游戏/GUI 已关闭、隔离桌面已停止（`state: stopped`），无残留进程。

## 证据
`evidence/r3-hud-editor-2026-12-28/forge-resize-clean/`：
`summary.md`、`forge-client.log`、`game.log`、`hud.conf`（保存后 `item inventory_hud 52 136 152 76 1 7`）、`hud-keybinds.conf`、`ack`、`request`、`runtime`、`launch-clean.json`、`01-before-resize.png`、`02-after-resize.png`、`03-rejoin.png`。

## 未覆盖
- 未测 `[`/`]` 层序与多组件缩放（前轮/调试轮已覆盖层序与坐标换算；本轮按审查要求仅补 clean jar 缩放与持久化）。
