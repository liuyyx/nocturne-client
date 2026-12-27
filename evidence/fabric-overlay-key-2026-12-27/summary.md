# Fabric Host Right Shift overlay-key 真机验证（2026-12-27）

## 结论
**FAIL（26.3 / 1.14.4 / 1.21.11 均 FAIL）** — 新增 `OverlayController` 能检测物理 Right Shift 并写入 `state/hold` 打开 GUI，但 GUI 接管焦点后游戏窗口失去焦点，Host 的 `focused` 条件立即判定不满足并关闭覆盖层；游戏继续渲染且未暂停，但覆盖层无法保持打开：
- **26.3（SDL）**：按住期间出现 `open/closed` 高频抖动（约 100ms 周期），GUI 闪烁；松开后 closed。
- **1.14.4 / 1.21.11（GLFW）**：每次按住仅 `open→closed` 一次（43–76ms），GUI 闪现后隐藏，不重开。
需补 **Forge 式焦点转移**（覆盖层聚焦时保持打开，不因游戏失焦立即关闭；并避免 26.3 失焦后重聚焦导致的重开抖动）。

## 26.3（当前 probe.jar 196253B，sha256 `f7884e5b03404beb…`）
- 临时 state `/tmp/fabric-overlay-263/state`，GUI `nocturne-gui --overlay` 隐藏启动，进入世界后游戏 focused，`overlay-key=RSHIFT`。
- **默认 RSHIFT 按住 1.5s**（X11 `:3` xdotool keydown Shift_R）hold 序列（`263-sequence.json`）：
  `closed` → `open 115556271455142`（overlay 显示，GUI focused）→ `closed 115556432321344`（约 165ms）→ 游戏重聚焦 → `open 115556484757365` → `closed 115556575272353` → 重复约 8 轮；松开 `Shift_R` 后 `closed 115565875703561`、overlay 隐藏、游戏重聚焦。
- 游戏继续渲染：`263-frames.jsonl` 行数 1465→2736 持续增长；`Saving and pausing game` 0；无暂停界面；`263-rshift-held.png` 显示游戏 HUD 正常渲染（Shift 键高亮、Name tags 正常）。
- **Shift+Q 探索（默认失败后，仅作记录）**：写 `state/overlay-key=Shift+Q` 后单按 RSHIFT 不打开（hold 保持 closed，frames +67）；按 Shift_L+Q 时 Host hold 仍 `open/closed` 抖动且 GUI overlay 未显示（GUI 内部仍以 RSHIFT 为 shift guard，直接改文件未同步 GUI store）；松开 Q 或 Shift 后 closed。随后已恢复 `overlay-key=RSHIFT` 并复测仍抖动。
- 日志：`world tick unavailable` 0、`world render unavailable` 0、`product trajectory read failed` 0、FATAL 0；Exception 33/ERROR 9 为离线认证/Realms/缺失可选资源/Narrator/OpenAL 既有告警；`gui.log` 0 字节。

## 1.14.4（GLFW `field_1704` 路径）
- 缓存 1.14.4 `probe.jar` 193392B（sha256 `422bf82ddaa5e161…`）；state `/tmp/fabric-overlay-1144/state`，进入世界 focused。
- 按住 Right Shift：hold `open 115639974312006`（772.753）→ overlay 显示（772.833）→ `closed 115640130189504`（772.909，约 76ms）→ 游戏重聚焦、不再重开；松开后保持 closed。
- 游戏未新增暂停：测试前 `Saving and pausing game` 1 次（入世后既有焦点事件），测试期间无新增；`1144-rshift-held.png` 显示游戏 HUD 正常渲染（教程 toast 仍可见，无暂停界面）。
- 日志无产品异常/`world tick unavailable`/`world render unavailable`/`product trajectory read failed`/FATAL；1850 条 ERROR 均为降级存档 chunk `missing level data` 与缺失声音/资源告警。

## 1.21.11（`method_22683().method_4490()` 路径）
- 缓存 1.21.11 `probe.jar` 194616B（sha256 `3924348f6fd64c15…`）；state `/tmp/fabric-overlay-12111/state`，进入世界 focused。
- 按住 Right Shift：hold `open 115708296815663`（841.059）→ overlay 显示（841.145）→ `closed 115708403706534`（841.188，约 43ms）→ 游戏重聚焦、不再重开；松开后保持 closed。
- 游戏未暂停（`Saving and pausing game` 0）；`12111-rshift-held.png` 显示游戏 HUD 正常渲染、无暂停界面。
- 日志无产品异常/`world tick unavailable`/`world render unavailable`/`product trajectory read failed`/FATAL；Exception 25/ERROR 5 为离线/资源既有告警。

## 未覆盖/限制
- 默认 RSHIFT 未稳定通过，故未完成 c 项 Shift+Q 完整验收；仅记录上述探索现象。
- 三版 `gui.log` 均 0 字节，无 panic；已关闭游戏/GUI 并停止隔离桌面。

## 证据
`evidence/fabric-overlay-key-2026-12-27/`：
`summary.md`、`263-sequence.json`、`1144-sequence.json`、`12111-sequence.json`、`263-rshift-held.png`、`263-shiftq-held.png`、`263-rshift-restored.png`、`1144-rshift-held.png`、`12111-rshift-held.png`、`263-launch.log`、`1144-launch.log`、`12111-launch.log`、`263-frames.jsonl`、`263/1144/12111` 的 `overlay-key/hold/request/ack/runtime/gui.log` 副本。
