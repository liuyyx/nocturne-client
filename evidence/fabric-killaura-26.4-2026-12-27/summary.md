# Fabric 26.4 KillAura 真机验证（2026-12-27）

## 配置
- 当前 `probe.jar`（100492B，含 26.4 `Host`/`HudOverlay`/`WorldOverlay`/`KillAuraOverlay`）。
- 26.4 缓存（Java 25、assets 36）+ `/tmp/p14-263/save`（26.3 P00 存档升级副本，经 `TEST_SAVE` 复制）+ `PROBE_QUICKPLAY=1` + 临时 state `/tmp/p14-ka264/state`；写 `state/runtime` 为 session UUID（`807d2110-f964-43bc-80f2-fd90ee188f65`），请求关闭 HUD/names/worldEsp/worldTraj/worldOre/scaffold/stealer/invManager，置 `killAuraEsp=true`、`killAuraRange=4`、`killAuraCps=12`、三类目标 true、`killAura=true`。
- 启动流程：Welcome→Continue → 升级确认 `I Know What I'm Doing!` → `Yes` 入世 `(0.5,4,0.5)`；用 `/gamemode creative` 在 `y=99` 铺石平台、tp `(0.5,100,0.5)`、切回 survival、清空上方并 `/summon minecraft:zombie 0.5 100 2.5`（命令发送去掉多余 BackSpace，避免 26.4 截断）。
- 另做一次重测（state `/tmp/p14-ka264b/state`，session `85a05611-6e5d-4099-9315-79e039005044`）用于捕获 ESP 帧：首次 3.2s 截图恰好落在目标被击退清空/重选的间隙，未入镜粉色框。

## 结果（PASS）
- `state/ack` 第二行 `active 74790888738005`（首测）/ `active 74929245279905`（重测）；日志：
  - `killaura state=active`（打开聊天/界面时 `paused:screen` 后恢复 `active`）
  - 僵尸：`target id=712 category=MONSTER health=20.0 distance=2.2072250734522956 candidates=1 esp=CIRCLE`
  - `attack id=712 before=20.0 after=20.0`
  - `damage id=712 health=19.06 → 18.06 → 17.06 → 16.088799 → 15.717599 → 14.717599 → 13.777599`
  - 多次 `attack`；`target cleared id=712`（击退间隙后重选再清空）；重测 `id=704` 被攻击至 `health=0.24` 后 `target cleared`
- `01-killaura.png`：燃烧僵尸近战画面；`01b-killaura-esp.png`（重测第 2 帧）僵尸周围可见粉色 ESP 框（左右竖边像素位于 x=202/244）；`02-killaura-disabled.png`：`killAura=false` 后 `enabled=false`、`state=disabled`，粉色框消失。
- FrameLog 11426 条（首测，协议 1，viewport `[416,248]`），重测另有 `frames-recheck.jsonl`；日志 544 行；无 `world tick unavailable`/`world render unavailable`/产品异常栈；告警为离线认证 401、Realms、Narrator、OpenAL、缺失可选资源/图标与 26.3 存档升级的 `forge.*` 资源位置告警。

## 未覆盖
- 玩家目标与动物目标（本次 MONSTER）；`killAuraEsp=false`；遮挡目标；CPS 精确测量；多目标切换；26.4 原生新建世界（使用 26.3 升级存档）。

## 证据
`evidence/fabric-killaura-26.4-2026-12-27/`：`summary.md`、`01-killaura.png`、`01b-killaura-esp.png`、`02-killaura-disabled.png`、`02b-killaura-disabled.png`、`killaura-log.txt`、`frames.jsonl`、`launch.log`、`frames-recheck.jsonl`、`launch-recheck.log`。
