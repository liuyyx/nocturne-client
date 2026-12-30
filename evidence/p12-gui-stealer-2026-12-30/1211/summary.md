# P12.3 GUI 修改 Stealer 真机 - Fabric 1.21.1（2026-12-30）

## 结论:PASS（独立 GUI 窗口真实点击；--overlay RSHIFT 复测 PASS）
- 独立 `nocturne-gui` 窗口真实鼠标点击 Modules → Chest stealer 开启/关闭，request/ack 与 `gui.conf` 生效；开启后开箱取走 diamond_sword；关闭后放 apple 开箱不再取物。
- **早期 --overlay 记录已更新**：早期 `--overlay` 焦点抖动为 mcp 输入方式差异（复测确认为测试启动/输入环境差异，GUI 未在隔离桌面正确显示，非产品焦点抖动）；xdotool 物理 `Shift_R` 复测 PASS，见 `1211-overlay-focus/`（hold 持续 open、overlay 稳定显示、松开隐藏、游戏不暂停）。原独立窗口结果保留。

## 环境/构建
- 严格仅隔离桌面 `mcp-niri_cua_isolated`；清理残留；不提交；无 FRAMES/FIXTURE。
- `/tmp/nocturne-r4-fix/fabric/1.21.1/probe.jar` → `/tmp/p12-gui-1211/probe.jar`，**296250 B**，sha256 `c7f236d5a9499b151000fd3e65283f8d89313fa8857f26d97b39ffecd0635eb9`（核实匹配）。
- 独立 save/state；`probe/fabric/run.sh ~/.cache/nocturne-fabric-p00/1.21.1` + `PROBE_QUICKPLAY=1`；`gui/target/debug/nocturne-gui`（先 `--overlay`，后普通独立窗口），`NOCTURNE_STATE/NOCTURNE_GUI_STATE=/tmp/p12-gui-1211/state`。
- 世界：`(0.5,121,0.5)`，箱子 `(0,122,1)`；清空背包，slot0 diamond_sword×1。

## GUI 操作 + 箱子验证（独立窗口）
- 普通 GUI 窗口带系统标题栏（Modules 标签 y=65、Stealer Toggle (1227,665)）；真实鼠标点击 MODULES → `Chest stealer`：
  - 首次普通窗口未调整 y 偏移点击无效（`03-stealer-on.png` 显示 Visuals 未切换），调整坐标后成功：
  - **request**：`1 a45b5cc0-71ae-4539-e362-2972efd3b2d8 stealer 27 true`
  - **ack**：`1 a45b5cc0-71ae-4539-e362-2972efd3b2d8 stealer 27 true | idle 5585066199905`
  - **gui.conf**：`stealer true`、`stealerEnderChest false`
  - `05-stealer-on.png`：Modules 页 Chest stealer 勾选；关闭 GUI 后游戏因失焦暂停，点击 Back to Game (640,280) 恢复。
- 右键 `(0,122,1)` 箱子（`06-after-stealer-on-chest.png` 热键栏出现钻石剑），日志（`client.log` 21:14:55）：
  - `stealer menu open rows=3 title=Chest chestCount=1 invCount=0`
  - `stealer chest slot=0 item=diamond_sword count=1`
  - `stealer take slot=0 item=diamond_sword name=diamond_sword count=1 window=1`
  - `stealer close reason=no_eligible chestCount=0 invCount=1`
- 关闭：重新启动普通 GUI 窗口（新 GUI runtime 会话 `94691ef0-94b5-f5da-bca3-012713fdccc4`，revision 计数器重置为 27），点击同一 Toggle：
  - **request**：`1 94691ef0-94b5-f5da-bca3-012713fdccc4 stealer 27 false`
  - **ack**：`1 94691ef0-94b5-f5da-bca3-012713fdccc4 stealer 27 false | 5605339617355`
  - **gui.conf**：`stealer false`；`07-stealer-off.png` 未勾选。
- 禁用验证：`/clear @s`；正确命令 `/item replace block 0 122 1 container.0 with minecraft:apple 1` 放 apple（首次误用 `/replaceitem` 无效，`08` 为空箱）；右键开箱 2.4s：`stealer` 日志 **0 条**，apple 留在箱内（`09-disabled-apple-remain.png`），无取物。

## 日志/清理/异常/未覆盖
- 全程 `confirm-mismatch`/`write_rejected`/`fault` 0；`FATAL` 0、`Exception` 18（离线 auth/缺 assets 环境告警）、`world render unavailable` 0、无 `frames.jsonl`；无旧双路径。
- `client.log`/`gui.log`/`gui-normal.log`/`gui.conf`/`overlay-key`/`request`/`ack`/`runtime`/`latency.jsonl`/`launch.json` 已保存；已停止游戏/GUI/隔离桌面，无残留；未提交。
- 未覆盖/限制：`--overlay` 物理 RSHIFT 焦点抖动已由 `1211-overlay-focus/` 复测 PASS（按隔离桌面 DISPLAY=:3/XAUTHORITY+Wayland 环境启动 GUI；xdotool 物理 Shift_R 保持显示/松开隐藏/游戏不暂停）；Fabric 因每次重启独立 GUI 窗口产生新 runtime 会话，request revision 在单次会话内为 27（true/false），未在同一 GUI 进程内取得 27→28 递增（Forge 已覆盖 28→29）；未测末影箱开关/其他设置/HUD 编辑器。

## 证据
`evidence/p12-gui-stealer-2026-12-30/1211/`：
`summary.md`、`client.log`、`gui.log`、`gui-normal.log`、`gui.conf`、`overlay-key`、`request`、`ack`、`runtime`、`latency.jsonl`、`launch.json`、`00-world-chest.png`、`01-gui-open.png`、`02-gui-normal.png`、`03-stealer-on.png`、`05-stealer-on.png`、`06-after-stealer-on-chest.png`、`07-stealer-off.png`、`09-disabled-apple-remain.png`。
