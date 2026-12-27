# Fabric Host Right Shift overlay-key 复测 2（2026-12-27）

## 结论
**FAIL（26.3 / 1.14.4 / 1.21.11 均 FAIL）** — `transferred` 修复已消除上一轮的 100ms 高频抖动，hold 每次只 `open` 一次且 GUI 能正常显示约 0.5s；但 **GUI 接管焦点后 Minecraft 单人游戏自动暂停**（`Saving and pausing game...` 增加、帧计数冻结），暂停界面/自动暂停随后使焦点返回游戏，Host 因 `focused && transferred` 关闭 hold、GUI 隐藏。仍**需 Forge 式焦点/暂停处理**（覆盖层打开期间阻止单人失焦自动暂停，或保持游戏窗口焦点/不触发暂停）。

## 环境
- 当前重建 probe.jar：26.3 196299B sha256 `ae2a32c52698c2cc…`；1.14.4 193437B `f9705184f9e0fdf6…`；1.21.11 194661B `6daed3606e631cb7…`。
- 独占隔离桌面 XWayland `:3`；各版本临时 state + 隐藏启动 `nocturne-gui --overlay`；进入世界后游戏 focused，通过 xdotool `keydown/keyup Shift_R` 注入物理 Right Shift；`gui.log` 三版均 0 字节。

## 26.3（两次 RSHIFT）
- Trial 1（`263-sequence.json`）：`open 116005394650745`（5138.178）→ GUI 显示/focused（5138.319，`263-rshift-held-1.png` 可见完整 Nocturne 覆盖界面）→ `Saving and pausing game` 1→2（5138.792）→ `closed 116006087623039`（5138.879）→ GUI 隐藏、游戏 focused（5138.918）；hold 期间 `263-frames.jsonl` 行数保持 2539 不增长（暂停后 2606 为暂停菜单帧）。
- Trial 2（关闭暂停菜单后）：`open 116009366864413`（5142.147）→ GUI 显示（5142.188）→ `Saving and pausing game` 2→3（5142.709）→ `closed 116009969238375`（5142.779）→ GUI 隐藏；hold 期间帧计数保持 2739（暂停后 2806）。
- 结论：无高频抖动，但每次按住约 0.5s 后因游戏自动暂停而关闭，GUI 不能保持，游戏世界停止渲染；FAIL。
- 日志：`world tick unavailable` 0、`world render unavailable` 0、`product trajectory read failed` 0、FATAL 0；Exception 33/ERROR 9 为既有离线/资源/OpenAL 告警。

## 1.14.4（GLFW `field_1704` 路径）
- `open 116077171793931`（5209.935）→ GUI 显示/focused（5210.079，`1144-rshift-held.png` 可见完整覆盖界面）→ `Saving and pausing game` 1→2（5210.562）→ `closed 116077813434042`（5210.601）→ GUI 隐藏、游戏 focused（5210.689）；hold 保持约 0.67s 后关闭，无重开/抖动。
- 游戏自动暂停；FAIL。日志无产品异常/`world tick unavailable`/`world render unavailable`/`product trajectory read failed`/FATAL；ERROR 1850 为降级存档 chunk `missing level data`/资源告警。

## 1.21.11（`method_22683().method_4490()` 路径）
- `open 116137953320693`（5270.713）→ GUI 显示/focused（5270.855，`12111-rshift-held.png` 可见完整覆盖界面）→ `Saving and pausing game` 0→1（5271.387）→ `closed 116138650842398`（5271.432）→ GUI 隐藏、游戏 focused（5271.508）；hold 保持约 0.72s 后关闭，无重开/抖动。
- 游戏自动暂停；FAIL。日志无产品异常/`world tick unavailable`/`world render unavailable`/`product trajectory read failed`/FATAL；Exception 27/ERROR 5 为既有离线/资源告警。

## 未覆盖/限制
- 默认 RSHIFT 未通过，按任务条件未执行 26.3 `Shift+Q` 改键验证；三版 `overlay-key` 保持默认 `RSHIFT`。
- 已关闭游戏/GUI 并停止隔离桌面。

## 证据
`evidence/fabric-overlay-key-2-2026-12-27/`：
`summary.md`、`263-sequence.json`、`1144-sequence.json`、`12111-sequence.json`、`263-rshift-held-1.png`、`1144-rshift-held.png`、`12111-rshift-held.png`、`263-launch.log`、`1144-launch.log`、`12111-launch.log`、`263-frames.jsonl`、`263/1144/12111` 的 `overlay-key/hold/request/ack/runtime/gui.log` 副本。
