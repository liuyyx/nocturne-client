# R1 共享 NameTagPresenter 真机验证 — Fabric 1.21.1（2026-12-27）

## 结论：PASS（核心 NameTag 路径；部分边界未覆盖）
- 当前 1.21.1 R1 `probe.jar`（198424B，16:04:03，sha256 `0327202a0c4546b3…`）+ 1.21.1 缓存 + `reference-1.21.1` 副本 + 临时 state；未启动 GUI（无 GUI 运行），`names=true`、`worldEsp=false`、`nameScale=100` 由 state/request 预置。
- 可见 Pig 显示单个自定义青色标签（未命名 Pig 显示 `Entity`，无旧 WorldPresenter 双画、无 vanilla 名牌重叠）；`nameScale=200` 标签明显放大（日志 `nameScale 200 fontHeight 18`）、`50` 明显缩小（`nameScale 50 fontHeight 5`）、恢复 `100`（`nameScale 100 fontHeight 9`）；`01-names-100.png`、`02-names-200.png`、`03-names-50.png`、`04-names-restored-100.png`。
- 相机转向后标签跟随（`07-camera-turn.png`）；`names=false` 后自定义标签消失（`05-names-off.png`，toast `Name Tags disabled`），`names=true` 后恢复（`06-names-on.png`，toast `Name Tags enabled x2`）；最终 ack `names 7 true`、第二行 `active`，runtime `88888888-9999-aaaa-bbbb-cccccccccccc`。
- **无 GUI 运行**：本轮全程未启动 `nocturne-gui`，标签正常渲染、随相机更新，state/request 的 nameScale/names 修改立即生效，无 hang。

## 环境/状态
- 严格仅隔离桌面 `mcp-niri_cua_isolated`；先停止残留；不提交 git；未设 FRAMES/FIXTURE。
- 1.21.1 `run.sh` + `TEST_SAVE=/tmp/r1-nametag-1211/save` + `PROBE_QUICKPLAY=1`；进入世界后建 y=100/101 平台与 Pig（`/summon minecraft:pig 6.5 102 1.5`）；未设 GUI。
- 日志 `nameScale 200 fontHeight 18`、`nameScale 50 fontHeight 5`、`nameScale 100 fontHeight 9`；`FATAL` 0、`world tick unavailable` 0、`world render unavailable` 0；Exception 18/ERROR 3 为离线认证/资源等既有告警；无 `frames.jsonl`。
- `request`/`ack`/`runtime`/`latency.jsonl`/`launch.log` 已保存；游戏已关闭、隔离桌面已停止。

## 未覆盖/说明
- 1.21.1 退出世界再重进同存档未执行（时间优先给核心 NameTag 路径；Forge 侧已覆盖离世重进）；未测 GUI 进程 kill 路径（本轮从启动即无 GUI，已验证无 GUI 独立渲染/请求生效）。
- 未用自定义命名实体验证 vanilla 名牌取消分支；未命名 Pig 显示 `Entity`（实际日志/截图），未显示 `Pig`。
- 未测 `nameScale` 非法值（1.21.1 侧）；仅 Pig 单样本。

## 证据
`evidence/r1-nametag-1211-2026-12-27/`：
`summary.md`、`launch.log`、`01-names-100.png`、`02-names-200.png`、`03-names-50.png`、`04-names-restored-100.png`、`05-names-off.png`、`06-names-on.png`、`07-camera-turn.png`、`request`、`ack`、`runtime`、`latency.jsonl`。
