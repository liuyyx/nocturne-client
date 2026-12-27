# R1 共享 NameTagPresenter 真机验证 — Forge 1.8.9（2026-12-27）

## 结论：PASS（核心 NameTag 路径；部分边界未覆盖）
- 共享 NameTagPresenter 生效：日志 `[Nocturne] world feature names=true`；state/request 方式设置 `names=true`、`nameScale=100`、`worldEsp=false`。
- 可见 Pig（自建 y=100/101 平台，约 2 格前方）显示单个自定义青色 `Pig` 标签，无 vanilla 黑底名牌重叠/双重标签；`nameScale=200` 标签明显放大、`50` 明显缩小、恢复 `100` 正常（`01-names-100.png`、`02-names-200.png`、`03-names-50.png`、`04-names-restored-100.png`）。
- 相机转向后标签位置跟随（`07-camera-turn.png`）；非法 `nameScale=300` 被拒（`Settings ... nameScale out of range`），保持前一有效值；恢复 100 成功。
- `names=false` -> 日志 `world feature names=false`、自定义标签消失（`05-names-off.png`）；`names=true` -> 日志 `world feature names=true`、标签恢复（`06-names-on.png`）。
- **无 GUI 独立运行**：`pkill -f 'nocturne-gui --overlay'` 后请求 `nameScale=150` 立即生效（`08-gui-killed-150.png`），相机转向仍跟随（`09-gui-killed-turn.png`）；无 hang/异常。
- **离世重进**：Esc Save and Quit 离世日志 `world feature names=false`，重进同存档日志 `world feature names=true`、`world entered; marks reset`；标签按保存的 `nameScale=150` 重新生效、无旧标签残留（`10-reenter.png`）。

## 环境/状态
- 严格仅隔离桌面 `mcp-niri_cua_isolated`；先停止残留；不提交 git。
- 当前 HEAD `4b669897`；当前源码 `client.sh --overlay`（`NOCTURNE_SOFTWARE_GL=1`；`gui.log` 0 字节，后已 kill GUI）；临时 game `/tmp/r1-nametag-forge/game`（1.8.9 存档副本 `Reference`）；临时 state `/tmp/r1-nametag-forge/state`；未设 FRAMES/FIXTURE。
- 最终 `ack`：`1 d0281037-23c6-2911-e707-640060e2d882 nameScale 49 150`；`runtime` 同会话；`request`/`ack`/`runtime`/`gui.log`/`overlay-key`/`hold`/`game.log` 已保存。
- 无 `frames.jsonl`；`FATAL` 0、`world tick unavailable` 0、`world render unavailable` 0；Exception 1 为非法 `nameScale=300` 测试的预期拒绝日志；无其他产品异常。
- 游戏/GUI 已关闭、隔离桌面已停止。

## 未覆盖/说明
- 未用自定义命名实体（CustomName）验证 vanilla 名牌取消分支；本轮为未命名 Pig（vanilla 本身不显示名牌，截图仅单个自定义标签），`livingName` 取消逻辑仅由源码/日志间接确认。
- `names=false` 时 ack 第二行 runtime 未逐项打印确认 null（日志明确 `names=false` 且截图无标签）；未测 `nameScale` 其他非法值/边界 50/200 以外。
- 仅 Pig 单样本；未测其他生物/多实体遮挡。

## 证据
`evidence/r1-nametag-forge-2026-12-27/`：
`summary.md`、`forge-client.log`、`game.log`、`01-names-100.png`、`02-names-200.png`、`03-names-50.png`、`04-names-restored-100.png`、`05-names-off.png`、`06-names-on.png`、`07-camera-turn.png`、`08-gui-killed-150.png`、`09-gui-killed-turn.png`、`10-reenter.png`、`request`、`ack`、`runtime`、`gui.log`、`overlay-key`。
