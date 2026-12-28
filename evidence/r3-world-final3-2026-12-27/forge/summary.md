# R3 World 最终回归 3（强制重建）— Forge 1.8.9（2026-12-27）

## 结论
- **强制重建产品 jar：PASS** — `/tmp/r3f3/forge/game/mods/nocturne-probe.jar`，**289967 B**，2026-12-27 22:48:46，sha256 `24be496533076fb9f8fd53beefb3d4af336e901b67871eebc92996d3b744300f`；含 `WorldOverlay.class`（58123B，22:48）、`WorldPresenter.class`、`WorldCapabilities$TickDriver.class`、`WorldCapabilities$ScanOrigin.class`。
- **tick 驱动 ore 首帧清理修复：PASS** — 入世前预设 `worldOre=true`，入世仅一行 `world feature ore=true`，**无 `world feature ore=false cleared`**、无重复 `ore=true`；动态放矿/遮挡/还原 marks 1→0→1（10+ tick 重扫生效）。
- **traj 文案去重修复：PASS** — 开启一行 `world feature traj=true`；关闭**仅一条** `world feature traj=false preview cleared`（不再出现 `traj preview cleared (disabled)`）；预览/空槽 cleared 正常。
- **离世/重进：PASS** — 离世 `world left; cleared world features`，ack `not-ready` 无 active；重进同存档恢复 active，`worldOre=false/true` 可工作、marks=1。
- 无 `frames.jsonl`、`FATAL` 0、`world render unavailable` 0；第一轮 Exception 0；第二轮 Exception 1 为脚本末尾 4 连发 request 的 revision 竞态（`Unsupported version or invalid setting`，非产品异常/无 stack）。

## 环境/命令
- 严格仅隔离桌面 `mcp-niri_cua_isolated`（先 stop 清理残留；未提交/未改源码）；`client.sh --overlay`，临时 state `/tmp/r3f3/forge/state`、临时 game `/tmp/r3f3/forge/game`；未设 FRAMES/FIXTURE/WORLD_ALIGN。
- 首轮：菜单阶段写入 `state/request`（`1 <runtime session> worldOre 1 true`）并 `pkill nocturne-gui --overlay` 避免 bridge 竞争，再入世；会话 `1106de6d-c8ee-1b8b-23e4-de0b27675984`。第二轮重启用新会话 `2d875bb4-895a-071e-5147-f71479e700c9`。
- 场景：`/gamemode 1`、`/difficulty 1`、`/fill -460 100 -1340 -448 100 -1320 stone`、清空上方、`/tp NocturneTest -454.5 101 -1333.5 0 5`；`wchord 80 minus shift` 输入 `_` 放置 `/setblock -455 102 -1331 diamond_ore`。

## 关键日志/截图（第一轮，forge-client-first.log / 游戏日志）
- 入世：`world feature names=true`、`world feature esp=true`、`world feature traj=true`、`world feature ore=true`、`ores filter=all marks=0`（`ore=true` 仅 1 行、无 `ore=false cleared`）。
- 动态 ore：放矿 → `ores filter=all marks=1 [-455,102,-1331=diamond]`（`01-ore-on.png`）；覆盖为 stone → `marks=0`；还原 ore → `marks=1`（`02-ore-rescan.png`）；F5 第三人称 `03-ore-thirdperson.png` 正常（帧时序下 marks 仍存在）。
- traj：`worldTraj=false` → 单行 `world feature traj=false preview cleared`（`04-traj-off-initial.png`）；`worldTraj=true`（ack `worldTraj 30 true | active`）→ 单行 `world feature traj=true` + `traj preview kind=SNOWBALL axis=Y ticks=2 x=-456.1723 y=101.0000 z=-1329.9138`（`05-traj-preview.png`）；空槽 → `traj preview cleared (no throwable held)`（`06-traj-empty.png`）；`worldTraj=false`（ack `worldTraj 31 false`）→ **仅 1 行** `world feature traj=false preview cleared`（`07-traj-off.png`）；无 `(disabled)` 文案。
- 说明：第一轮在 traj 测试后隔离桌面自身停止（`/tmp/niri-cua-*` 消失、Xvfb 退出，游戏日志无异常/崩溃、Exception 0），导致后续 ack 超时；随后重新 `desktop keep` 启动第二轮完成离世/重进（未复用不完整结果）。

## 离世/重进（第二轮，forge-client-second.log / game-reenter.log）
- 入世后杀 GUI 串行操作：`worldOre=false`（ack `worldOre 29 false`）→ `worldOre=true`（ack `worldOre 30 true | active`，marks=1）。
- Esc→Save and Quit（`08-pause.png`）→ 日志 `Stopping server`、`world left; cleared world features`（`09-title.png`）；离世后 ack `... worldOre 30 true | not-ready`（无 `active`）。
- 重进同存档 `joined the game`，ack 恢复 `active`；`worldOre=false`（ack 31 false）→ `true`（ack 32 true | active），marks=1 正常（`10-reenter-ore-off.png`、`11-reenter-ore-on.png`）；最终关闭全部（`12-reenter-all-off.png`）。
- 第二轮日志：`FATAL` 0、`world render unavailable` 0、`world tick unavailable` 0、无 `frames.jsonl`；Exception 1 为末尾 4 连发 request 的 revision 竞态（Settings `Unsupported version or invalid setting`），非产品异常。

## 未覆盖
- 第二轮离世/重进为省时未重复 F5/投掷 straj（第一轮/上一轮已覆盖 straj 与 F5；本轮动态 ore 与 traj 文案为主）。
- 隔离桌面第一轮自行停止的根因未定位（非游戏异常；改用 `desktop keep` 后稳定）。
- 未测多矿石/多实体/长时稳定性。

## 证据
`evidence/r3-world-final3-2026-12-27/forge/`：
`summary.md`、`forge-client-first.log`、`forge-client-second.log`、`forge-client.log`、`forge-client2.log`、`game-reenter.log`、`gui.log`、`01-ore-on.png`、`02-ore-rescan.png`、`03-ore-thirdperson.png`、`04-traj-off-initial.png`、`05-traj-preview.png`、`06-traj-empty.png`、`07-traj-off.png`、`08-pause.png`、`09-title.png`、`10-reenter-ore-off.png`、`11-reenter-ore-on.png`、`12-reenter-all-off.png`、`request`、`ack`、`runtime`、`latency.jsonl`、`overlay-key`、`launch.json`、`launch2.json`。
