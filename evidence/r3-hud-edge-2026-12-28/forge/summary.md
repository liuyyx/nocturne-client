# Forge 1.8.9 R3 HUD 边界真机验证（2026-12-28）

## 结论
- **Target HUD（准星实体）：未通过/未捕获（FAIL-未验证）** — 场景召唤近距 Pig 成功（`/summon Pig -454.5 101 -1329.5` → 聊天 `Object successfully summoned`，玩家 `(-454.5,101,-1333.5)`，yaw 0 pitch 10，约 4 格；石地面 `y=100` 三格已放置），截图可见 Pig 与 ESP 框/`Pig` 标签（`01-target.png`）。但多次小角度调整视角（xdotool `mousemove_relative`）后准星仍未稳定落在实体上（`02-target-aim.png`、`06-target-aim2.png` 准星在草地/偏移），**未出现 Target HUD 面板**（日志无 target 词条）；移开准星/无目标时界面无 Target/self 面板（`03-target-away.png`），符合旧 Forge 仅 target!=null 时绘制的语义（Fabric 侧同场景可见 Player self，仍为差异）。
- **F9 语言切换：PASS（部分文案）** — F9 → 日志 `[Nocturne] hud language zh`、`hud unicode=true`（`04-f9-lang1.png`：ArrayList 显示中文 `可见矿物/可见框`）；再按 F9 → `hud language en`、`hud unicode=false`（`05-f9-lang2.png` 恢复 `Ore ESP/ESP`）。注：Keybinds 面板标签（Menu/HUD editor/Language）在 zh 截图仍显示英文；未进入编辑器确认命令栏中文（未测）。
- **日志/清理**：`FATAL` 0、`Exception` 0、`world render unavailable` 0；无 `frames.jsonl`。

## 环境
- 严格仅隔离桌面 `mcp-niri_cua_isolated`（先 stop 清理；未提交/未改源码）；clean Forge jar `/tmp/nocturne-r3-hud-final/forge-game/mods/nocturne-probe.jar`（323932B，sha `002b0a12...`，当前提交 `dea434f7` 构建，`hud debug`/`NOCTURNE_HUD_DEBUG` 引用 0；运行 `-u NOCTURNE_HUD_DEBUG`），临时 state/game `/tmp/r3hud-edge/forge`，存档副本 `新的世界`；未设 FRAMES/FIXTURE/WORLD_ALIGN。
- 说明：`/summon` 大写 P 需 Wayland 环境 `wchord 100 p shift`（xdotool 大写输入异常，直接 type 得到小写 `pig` 报 `Unable to summon object`）；准星瞄准与移动由 xdotool 相对移动执行，未能命中实体。
- 游戏/GUI 已关闭、隔离桌面已停止（`state: stopped`），无残留进程。

## 证据
`evidence/r3-hud-edge-2026-12-28/forge/`：
`summary.md`、`forge-client.log`、`game.log`、`hud.conf`、`hud-keybinds.conf`、`ack`、`request`、`runtime`、`launch.json`、`01-target.png`、`02-target-aim.png`、`03-target-away.png`、`04-f9-lang1.png`、`05-f9-lang2.png`、`06-target-aim2.png`。

## 未覆盖
- Target HUD 实体名称/血量/目标信息未实际渲染出（准星未命中，脚本 xdotool 相对瞄准不稳定）；需更精确对准或调试 raycast 命中后复测。
- 编辑器命令栏中文文案未测（F9 时未打开 F7/F8 编辑器）；Keybinds 标签 zh 下仍英文属观察现象。
- 未测目标切换/死亡/距离边界。
