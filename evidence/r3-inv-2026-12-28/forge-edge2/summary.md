# Forge 1.8.9 R3 Stealer 末影箱/中文 locale 重试（2026-12-28）

## 结论
- **末影箱：FAIL（仍未完成真机验证）** — 本轮使用 `options.txt lang:zh_CN`，进入世界前在中文菜单点击位置与英文不同（单人游戏在 y=343、进入选中的世界在 y=702），首次未进入世界；调整坐标进入后玩家在未及时放置平台前传送死亡（聊天 `NocturneTest 从高处摔了下来`），后续 respawn 点击（640,470）未命中死亡界面按钮，所有 `/setblock`/`/replaceitem`/开箱输入被死亡界面拦截，因此末影箱 GUI 未打开、无 `stealer menu open ... title=末影箱`/`take` 日志，`stealerEnderChest` false→true 仅 ack 接受（`stealerEnderChest 47 true`）；未验证 `slot.enderchest.0` 内容物保留/取出/清空/重开 no_eligible。
- **中文 locale：部分（仅主菜单/世界列表确认）** — `options.txt` 写入 `lang:zh_CN` 后游戏成功启动，主菜单显示 `单人游戏/多人游戏/选项/退出游戏`（`00-state.png`），世界列表显示 `选择世界/新的世界/Reference/进入选中的世界`（`00-worldlist.png`），说明 1.8.9 中文资源可用；但未能在世界内完成普通箱/大箱/末影箱标题（`title=箱子/大箱子/末影箱`）取物验证（因上述死亡/输入阻塞）。临时 options 已随测试目录保留在证据中（原 `~/.minecraft` 未改）。
- **日志/清理**：所有 stealer 日志来自 `StealerBindings:info`，无 `StealerOverlay:` 旧路径/双写；`FATAL` 0、`Exception` 0、`world render unavailable` 0；无 `frames.jsonl`；游戏/GUI 已关闭、隔离桌面已停止（`state: stopped`），无残留进程。

## 环境/说明
- 严格仅隔离桌面 `mcp-niri_cua_isolated`（先 stop 清理；未提交/未改源码）；使用此前构建的 Forge 产品 jar（复制到 `/tmp/r3inv-edge2/forge/game/mods/nocturne-probe.jar`，376816B，sha256 `4d53299e02f4ff164fa047c822c91901c3b8dc01e50402a9dde8fb60aa0b3419`，对应 HEAD `17fdf3cb` 重建产物；原 `/tmp/nocturne-r3-inv` 已被清理）；临时 state/game `/tmp/r3inv-edge2/forge`，存档副本 `新的世界`；`options.txt` 仅含 `lang:zh_CN`；无 FRAMES/FIXTURE/STEALER。
- 中文 locale 菜单按钮坐标与英文不同：单人游戏约 `(640,343)`，进入选中世界约 `(480,702)`（英文流程 `(640,400)`/`(400,655)` 不适用）。

## 证据
`evidence/r3-inv-2026-12-28/forge-edge2/`：
`summary.md`、`forge-client-zh.log`、`game.log`、`gui.log`、`options.txt`、`ack`、`request`、`runtime`、`latency.jsonl`、`overlay-key`、`launch-zh.json`、`00-state.png`、`00-worldlist.png`、`00-ingame.png`、`01-normal-chest-zh.png`、`02-large-chest-zh.png`、`03-ender-false-zh.png`、`04-ender-true-zh.png`、`05-ender-empty-zh.png`。

## 未覆盖
- 末影箱 false/true 行为、空末影箱重开、中文普通箱/大箱/末影箱实际取物标题日志。
- 原因明确为测试操作问题（平台未先建好/死亡界面未复活/中文菜单坐标），非产品异常；下次可在 `gamemode 1` creative 旧存档（玩家已在平台）或先用旧英文存档场景完成后仅切语言验证。
