# Fabric 26.4 Scaffold 真机验证（2026-12-27）

## 配置
- 当前 `probe.jar`（110035B，含 26.4 `Host`/`HudOverlay`/`WorldOverlay`/`KillAuraOverlay`/`ScaffoldOverlay`）。
- 26.4 缓存（Java 25、assets 36）+ `/tmp/p14-263/save` 升级副本（经 `TEST_SAVE` 复制为 Reference）+ `PROBE_QUICKPLAY=1` + 临时 state `/tmp/p14-sc264/state`；写 `state/runtime` 为 session UUID（`65dbb8e5-ddda-4699-95f1-d58ce65f9756`），请求关闭 HUD/names/worldEsp/worldTraj/worldOre/killAura/stealer/invManager，置 `scaffoldDelay=1`、`scaffold=true`。
- 启动流程：Welcome→Continue（窗口 960×600 时 Continue 在 y≈0.943；后续窗口缩放）→ 升级确认 `I Know What I'm Doing!`（x≈0.69,y≈0.61）→「Upgrading World Completed」`Yes`（x≈0.31,y≈0.61）→ 入世 `(0.5,4,0.5)`。
- 场景：`/gamemode creative` 在 `y=99` 铺石平台（`/fill -3 99 -3 3 99 6 minecraft:stone`，70 格）、`/tp @s 0.5 100 0.5 0 0`、`/gamemode survival`、清空上方 `(-4..4,100..105,-4..8)`，并清空脚前目标 `(0,99,1)`（聊天 `Changed the block at 0, 99, 1`）；`/give @s minecraft:stone 16` 选中槽 1。

## 结果：FAIL（放置未发生）
- **无材料 PASS**：`scaffold enabled=true`、`scaffold state=no_material`，`ack` 第二行 `no-material 75284869451036`。
- **active/ack PASS**：`/give @s minecraft:stone 16` 后 `scaffold state=active`，`ack` 第二行 `active 75320694820633`。
- **放置 FAIL（第一处偏差）**：从 01:00:49 到 01:01:03（14s，期间仅短暂聊天 `paused:screen`）日志始终无 `scaffold place ...` 行；未出现 `placed_stone`（`/execute if block 0 99 1 minecraft:stone run say placed_stone` 无输出）；之后再次 `/setblock 0 99 1 minecraft:air` 返回 `Could not set the block`（目标格仍为空气）；`01-scaffold-placed.png`/`02-scaffold-place2-slot0.png`/`03-scaffold-disabled-slot-restored.png` 中快捷栏槽 0 石头计数始终为 16（未消耗），未切槽、槽位恢复逻辑未触发（选中空槽 2 保持）。
- **关闭 PASS**：`scaffold=false` 后日志 `scaffold enabled=false`、`scaffold state=disabled`。
- FrameLog 1354 条正常；日志 524 行；无 `world tick unavailable`/`world render unavailable`/产品异常栈；告警为离线认证 401、Realms、Narrator、OpenAL、缺失可选资源/图标与 26.3 存档升级的 `forge.*` 资源位置告警。

## 可能原因线索（待排查）
- `ScaffoldOverlay.tick` 进入 `state=active` 后 `candidate = targetAir && supportSolid ? ... : null`；若 `targetAir` 或 `supportSolid` 为 false，`Scaffold.step` 返回 `NONE`，无 place 日志且不切槽。现场玩家 `(0.5,100,0.5)`、yaw 0（quarter 0 → `dz=+1` → 目标 `(0,99,1)`，支撑 `(0,99,0)`）；服务端平台与清空均成功，但客户端可能未判定目标为空气/支撑为实体（或 26.4 `BlockState.isAir()`/坐标读取差异），需在 `ScaffoldOverlay` 增加 targetAir/supportSolid 调试输出或核对 jar 内类与源码是否一致。

## 未覆盖
- 槽位切换/恢复（因未放置）；`scaffoldDelay` 节奏与随机延迟；四象限朝向；耗尽材料转换；黑名单；失焦分支；26.4 原生新建世界。

## 证据
`evidence/fabric-scaffold-26.4-2026-12-27/`：`summary.md`、`01-scaffold-placed.png`、`02-scaffold-place2-slot0.png`、`03-scaffold-disabled-slot-restored.png`、`frames.jsonl`、`launch.log`。
