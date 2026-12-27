# Fabric Host OverlayFocusGuard 复测 3（2026-12-27）

## 结论
**PASS（26.3 / 1.14.4 / 1.21.11 默认 RSHIFT 全 PASS）** — `OverlayFocusGuard`（覆盖打开时 `pauseOnFocusLoss=false` + 释放鼠标，关闭恢复/重新 grab）修复生效：按住 Right Shift 期间 hold 保持 `open` 不抖动、GUI 显示并保持、游戏不暂停（`Saving and pausing game` 不增加、帧计数继续增长）；松开后 `hold=closed`、GUI 隐藏、焦点返回游戏、正常渲染。26.3 `Shift+Q` Host hold 检查通过（有短暂重开，见备注）。

## 环境
- 重建 probe.jar：26.3 198418B sha256 `f768a7e94502ba90…`；1.14.4 195505B `38b7a4fd3c16abd0…`；1.21.11 196744B `6338c203a2e31d8c…`。
- 独占隔离桌面 XWayland `:3`；各版临时 state + 隐藏 `nocturne-gui --overlay`；进入世界后游戏 focused；物理 Right Shift 由 xdotool keydown/keyup 注入；三版 `gui.log` 均 0 字节。

## 26.3（2 次 RSHIFT + Shift+Q）
- Trial 1（`263-sequence.json`）：`open 116562639970867`（5695.429）→ GUI 显示/focused（5695.475，`263-rshift-held-1.png` 可见完整覆盖界面）→ 保持 open 至松开（5697.4）；**pauses 0**；帧计数 1784→1917（**+133**）。松开：overlay 隐藏、游戏重聚焦、`closed 116564788566192`（5697.55）；后续帧 1917→1983 继续增长。
- Trial 2：`open 116565779556769`（5698.558）→ GUI 显示→保持至松开；**pauses 0**；帧 1917→2049（**+132**）；松开 `closed 116567917746766`（5700.712），焦点恢复。
- **Shift+Q Host hold**：写 `state/overlay-key=Shift+Q`；单按 RSHIFT hold 保持 closed（不写 open）；`Shift_L+Q` 写 open（期间因 GUI 仍以 RSHIFT 做视觉 guard/短暂焦点转移，出现一次 `closed→open` 重开，随后保持 open）；松开 Q 写 closed；重新打开后松开 Shift 写 closed；恢复 `overlay-key=RSHIFT` 后 RSHIFT 再打开/关闭正常（`263-rshift-restored.png`）。GUI 对 Shift+Q 的视觉显示未要求（仍仅响应 RSHIFT）。
- 日志：`Saving and pausing game` 0、`world tick unavailable` 0、`world render unavailable` 0、`product trajectory read failed` 0、FATAL 0；Exception 33/ERROR 9 为既有离线/资源/OpenAL 告警。

## 1.14.4（GLFW `field_1704` 路径）
- `open 116692816850248`（5825.581）→ GUI 显示/focused（5825.722，`1144-rshift-held.png` 可见完整覆盖界面）→ 保持 open 至松开（5827.595，约 2.0s）；`Saving and pausing game` 保持 1（入世既有，测试期间 **delta 0**，不暂停）；松开 `closed 116694971310487`（5827.777）、GUI 隐藏、游戏重聚焦。
- 帧计数：1.14.4 FrameLog 有 64KB 缓冲，测试瞬间文件未刷新（保持 700 行）；静置后刷新至 1667 行、最终 2269 行，证明游戏持续渲染。`1144-frames.jsonl`。
- 日志无产品异常/`world tick unavailable`/`world render unavailable`/`product trajectory read failed`/FATAL；ERROR 1850 为降级存档 chunk/资源告警。

## 1.21.11（`method_22683().method_4490()` 路径）
- `open 116762099482177`（5894.875）→ GUI 显示/focused（5894.96，`12111-rshift-held.png` 可见完整覆盖界面）→ 保持 open 至松开（5896.884，约 2.0s）；**pauses 0**；帧 395→529（**+134**）；松开 `closed 116764259016693`（5897.063）、GUI 隐藏、游戏重聚焦。
- 日志无产品异常/`world tick unavailable`/`world render unavailable`/`product trajectory read failed`/FATAL；Exception 25/ERROR 5 为既有离线/资源告警。

## 未覆盖/备注
- 26.3 `Shift+Q` 仅验证 Host hold；GUI 内部仍以 RSHIFT 为视觉 guard，直接写 `overlay-key` 文件后 `Shift_L+Q` 出现一次短暂 `closed→open`，未做 GUI 视觉对 Shift+Q 的完整验收。
- 1.14.4 帧计数因 FrameLog 缓冲非实时，以静置刷新后的 700→1667→2269 行确认持续渲染。
- 已关闭游戏/GUI 并停止隔离桌面。

## 证据
`evidence/fabric-overlay-key-3-2026-12-27/`：
`summary.md`、`263-sequence.json`、`1144-sequence.json`、`12111-sequence.json`、`263-rshift-held-1.png`、`263-rshift-held-2.png`、`263-shiftq-held.png`、`263-rshift-restored.png`、`1144-rshift-held.png`、`12111-rshift-held.png`、`263-launch.log`、`1144-launch.log`、`12111-launch.log`、`263-frames.jsonl`、`1144-frames.jsonl`、`12111-frames.jsonl`、`263/1144/12111` 的 `overlay-key/hold/request/ack/runtime/gui.log` 副本。
