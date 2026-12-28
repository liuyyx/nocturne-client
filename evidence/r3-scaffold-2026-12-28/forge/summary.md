# Forge 1.8.9 R3 Scaffold 共享迁移真机验证（2026-12-28）

## 结论
- **共享路径/产品模式：PASS** — 所有 scaffold 日志均来自 `nocturne.ScaffoldBindings:info`（共享 `ScaffoldPresenter` 产品路径），无旧反射路径 `ScaffoldOverlay:place` 日志、无重复双放。`settings != null`：进入世界后杀 GUI 并用 `state/request` 串行设置（ack `scaffold 35 true | active`、`scaffoldDelay 34 6`、`scaffold 38 false`）。
- **四向放置（yaw90/yaw180）：PASS（实测 2 向 + 黑名单/首放）** — yaw90：`scaffold place x=-5 y=100 z=0 slot=0 before=5 after=4 ok=true placed=1`，`/testforblock -5 100 0 stone` → `Successfully found the block`；yaw180：`scaffold place x=-4 y=100 z=-1 slot=0 before=4 after=3 ok=true placed=2`，`/testforblock -4 100 -1 stone` → `Successfully found the block`。日志顺序：`enabled=true` → `state=active` → `place`；无重复；聊天/暂停时 `state=paused:screen` ↔ `active` 属暂停清理逻辑。
- **黑名单 glass_pane：FAIL（发现缺陷）** — 干净清空背包后 `/give glass_pane 5`（slot0）+ `/give stone 5`（slot1），`scaffold=true` 时共享路径选择了 slot0 玻璃板：`scaffold place x=-1 y=100 z=0 slot=0 before=5 after=4 ok=true placed=1`；`/testforblock -1 100 0 stone` → `The block at -1,100,0 is Glass Pane (expected: Stone)`。即默认黑名单 `glass_pane`（`probe/movement/Scaffold.java`）未被 Forge `ScaffoldBindings` 跳过（日志 `slot=0`、`blockItem` 为真），疑 `blockName` 取 `Block.getUnlocalizedName()` 的名称规范化不匹配；需修复绑定层归一化/映射（本轮未改码）。
- **Slot 恢复 / 关闭：PASS** — 初始选中 hotbar slot 3（index 2），scaffold 放置时自动切到 slot0；`scaffold=false` 日志 `enabled=false` → `state=disabled`，截图 `05-disabled-slot.png` 显示高亮恢复到第 3 格（index 2），快捷栏计数 stone 3/5 正常。
- **scaffoldDelay=6：部分验证** — ack 接受 `scaffoldDelay 34 6`；两次 stone 放置日志时间 `22:56:25` / `22:56:29`（4s 间隔，中间含聊天 tp `/testforblock` 与 1.5s 等待；日志仅秒级精度，只能确认不违反 ≥300ms 下限，毫秒级无法精确测）。
- **离开/重进：PASS** — Esc→Save and Quit 日志 `world left; cleared world features`、`scaffold world changed`，ack 变 `not-ready`（无 active）；重进同存档无新 `scaffold place`、无残留 runtime，日志仅 `scaffold world changed`。
- **无异常**：`FATAL` 0、`Exception` 0、`world render unavailable` 0；无 `frames.jsonl`。

## 环境
- 严格仅隔离桌面 `mcp-niri_cua_isolated`（先 stop 清理；未提交/未改源码）；Forge jar `/tmp/nocturne-r3-scaffold/forge-game/mods/nocturne-probe.jar`，**338194 B**，2026-12-28 22:49:46，sha256 `e1515c68fa0c3e46f9b1c54d3f81a6faca9af2b6c0cf3c9d426c2f85f1ad348e`；含 `ScaffoldBindings.class`、`ScaffoldPresenter.class`、`ScaffoldCapabilities*.class`；临时 state/game `/tmp/r3scaffold/forge`，存档副本 `新的世界`；无 FRAMES/FIXTURE/WORLD_ALIGN。
- 场景：`/gamemode 0`、`/difficulty 0`、玩家 `(0.5,101,0.5)`、yaw90（后切 180）；平台 setblock `(0,100,0)/(1,100,0)/(0,100,1)/(1,100,1)` stone（先 tp 后等 chunk 加载再 setblock，否则报 outside world）；第二组 `(-4,100,0)/(-3,100,0)/(-4,100,1)/(-3,100,1)` stone，玩家 `(-3.5,101,0.5)`。
- 交互注意：1.8.9 `setblock` 需目标区块已加载；`/give glass_pane` 的下划线用 `wchord 80 minus shift`（Wayland env）；`/summon` 大写字母同理。死亡一次后重生重建场景（旧 `01-scene-before.png` 已覆盖为重建后 `01-scene.png`）。

## 证据
`evidence/r3-scaffold-2026-12-28/forge/`：
`summary.md`、`forge-client.log`、`game.log`、`gui.log`、`ack`、`request`、`runtime`、`latency.jsonl`、`overlay-key`、`launch.json`、`01-scene.png`、`02-blacklist-place.png`、`03-yaw90.png`、`04-yaw180.png`、`05-disabled-slot.png`、`06-pause.png`、`07-title.png`、`08-rejoin.png`。

## 未覆盖
- 黑名单未通过（glass_pane 未跳过）；仅测了 glass_pane，未测其他黑名单项。
- 四向仅实测 yaw90/yaw180（yaw0/yaw270 未测）；未测 no_material、随机延迟、视角旋转/自动切换选中槽以外的行为。
- `scaffoldDelay` 无法毫秒级精确测量（日志秒级 + 聊天 tp 延迟）；未测 scaffoldDelay=0/10 边界。
- 工作台 GUI 选择设置未用（采用 state/request 串行）；`paused:screen` 每次聊天开屏触发属预期清理路径。
