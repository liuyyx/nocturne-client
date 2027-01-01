# Forge 1.8.9 R5.1 真机 Smoke（2027-01-01）

## 结论：PASS（基础启动/模块启用/HUD/事件路径无任何 fault/异常；交互覆盖有限，见未覆盖）
- 当前工作树 Forge 产品 jar 校验通过（448514 B，sha256 `9cda7ff2e5f46c78ddb7b44cb5d605bcee7d51e156c3a9603335278ec368d4a7`），临时 state/gameDir + Reference 存档副本，严格仅隔离桌面；无 FRAMES/FIXTURE/STEALER 等 legacy 环境变量。
- 启用 names/worldEsp/hudTarget/hudArrayList/hudKeystrokes/hudInventory/killAura/scaffold/stealer/invManager 全部 ack 生效；产品持续 tick/runs ~30s，HUD/ESP/模块状态正常刷新，**无 `module fault`/`tick fault`/`ClassCastException`/`IllegalStateException`/`module runtime must be used`/`SERVER_TICK`/FATAL/Exception，无 `frames.jsonl`**。

## 环境/构建/启动
- 严格仅隔离桌面 `mcp-niri_cua_isolated`；先清理残留；未提交/推送；未改源码。
- Jar：`/tmp/r5-forge-game/mods/nocturne-probe.jar` 存在且 **448514 B**，sha256 `9cda7ff2e5f46c78ddb7b44cb5d605bcee7d51e156c3a9603335278ec368d4a7`；复制到临时 `/tmp/r5-smoke-game/mods/nocturne-probe.jar`（mtime 置未来防重建，sha 复校一致）。
- 临时 gameDir `/tmp/r5-smoke-game`（从 `/tmp/p12-bow-forge/game` 复制含 `Reference` 存档副本）；临时 state `/tmp/r5-smoke-state`（从既有 Forge state 复制 uid/ack/hello/runtime）。
- 启动：`NOCTURNE_SOFTWARE_GL=1 NOCTURNE_GAME_DIR=/tmp/r5-smoke-game NOCTURNE_STATE=/tmp/r5-smoke-state probe/forge189/run.sh --product`，未设 FRAMES/FIXTURE/STEALER；`forge-client.log`、`launch.json`。

## 启用模块与实测日志（`forge-client.log`）
- 进入世界（12:33:31）：
  - `[Nocturne] world feature traj=true`
  - `[Nocturne] hud inventory bound`、`hud inventory occupied=0 total=0` → `occupied=2 total=5`
  - `[Nocturne] hud layout loaded defaults`
  - `[Nocturne] hud keystrokes focused=true`
  - `killaura world changed`/`killaura state=disabled`；`scaffold world changed`/`scaffold state=disabled`
- State request 逐条 ack 成功（12:33:52–55）：`names=true`、`worldEsp=true`、`hudTarget=true`、`hudArrayList=true`、`hudKeystrokes=true`、`hudInventory=true`、`killAura=true`、`scaffold=true`、`stealer=true`、`invManager=true`；state `ack` 最终为 `invManager 19 true` + `idle`。
- 模块日志：
  - `[Nocturne] world feature names=true`（ForgeNameTagAdapter）
  - `[Nocturne] world feature esp=true`
  - `killaura enabled=true`；`killaura state=paused:screen`（当时原版 Game Menu 打开）→ 关闭菜单后 `killaura state=active`（12:34:03）
  - `scaffold enabled=true`；`scaffold state=paused:screen` → 关闭菜单后 `scaffold state=no_material`
  - `stealer enabled=true`
  - `invmanager enabled=true`
- HUD/通知：
  - `hud notices active=1..6`，`pending=0/1`，依次衰减到 `active=0`、`hud notices cleared`（12:33:52–59），说明 HUD 通知与各模块启用事件正常运作。
  - `hud keystrokes focused=true/false` 随界面切换正常刷新。
- 截图：
  - `01-enabled-hud-names.png`：Game Menu 背景中可见 HUD（ArrayList：`Trajectories`、`Name Tags`、`Scaffold`、`Kill Aura`；Keybinds `Menu RSHIFT / HUD editor F7 / Language F9`；Notifications `Kill Aura enabled` 等；Inventory 网格、Keystrokes、Potion 面板）；说明 RenderGameOverlay/HUD 正常。
  - `04-final.png`（返回游戏后）：HUD 正常渲染 ArrayList/Keybinds/Keystrokes/Potions/Notifications/Inventory；ArrayList 含 `Trajectories/Name Tags/Scaffold/Kill Aura`；画面中心实体显示青色 ESP 框（`crop-center.png` 墙/准星周边可见青框，中心区青色像素 64）；`world feature names=true` 已生效。
- 操作：点击左键空挥（无目标）、切换 Game Menu/返回世界、打开/关闭背包（E）；期间产品持续运行无异常。
- 日志检查（Python 精确计数）：`FATAL` 0、`Exception` 0、`module fault` 0、`tick fault` 0、`ClassCastException` 0、`IllegalStateException` 0、`module runtime must be used` 0、`SERVER_TICK` 0、`world render unavailable` 0、`world tick unavailable` 0；`frames.jsonl` 不存在。

## 未覆盖/说明（重要）
- 本轮脚本在进入世界后误先发送一次 `Escape`，打开了原版 Game Menu，导致随后的聊天场景命令（平台/Pig/箱子/物品 give）未执行（`chat: []`）；因此：
  - **Stealer 未实际开箱**（仅 `stealer enabled=true` 无 fault；无 `stealer menu open/take/close`）；
  - **InvManager 未实际打开背包触发 plan/move**（仅 `invmanager enabled=true` 无 fault；无 `invmanager menu open/plan`）；
  - `hudTarget=true` 已请求/acked，但截图中未观察到 Target HUD 面板（可见 HUD 6 组件：ArrayList/Keybinds/Keystrokes/Potions/Notifications/Inventory）；
  - Name tags `world feature names=true` 与 ArrayList `Name Tags` 已启用，中心实体可见 ESP 青框，但小实体名牌文字在 04 截图/crop 中未清晰辨认（无自建 Pig 场景）。
- 事件阶段（ClientTick START/END、RenderWorldLastEvent、RenderOverlay、RenderLiving、HUD render）未做逐事件打点日志；仅由产品持续运行 30s、模块状态/通知/HUD/ESP 渲染与零异常间接验证，属未直接覆盖。
- KillAura 已到 `state=active`，但无近距离敌对目标，未触发攻击/伤害日志；Scaffold 为 `no_material`（未执行放置）；无 `module fault`。
- 证据：`evidence/r5.1-forge-smoke-2027-01-01/` 下 `summary.md`、`forge-client.log`、`launch.json`、`request`、`ack`、`runtime`、`hello`、`latency.jsonl`、`01-enabled-hud-names.png`、`02-stealer.png`、`03-invmanager.png`、`04-final.png`、`crop-center.png`。
- 游戏/隔离桌面已停止，无残留；未提交/推送。
