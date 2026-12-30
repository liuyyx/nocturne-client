# P12.3 GUI 修改 Stealer 真机 - Forge 1.8.9（2026-12-30）

## 结论:PASS
- `client.sh --overlay` 外置 GUI 正常；物理 RSHIFT 显示 GUI、真实鼠标点击 Modules → Chest stealer 开启/关闭；request/ack 与 `gui.conf` 同步生效；开启后开箱取走 diamond_sword，关闭后放 apple 开箱不再取物。

## 环境/构建
- 严格仅隔离桌面 `mcp-niri_cua_isolated`；清理残留；不提交；无 FRAMES/FIXTURE。
- `/tmp/nocturne-r4-fix/forge189-probe.jar` → `/tmp/p12-gui-forge/game/mods/nocturne-probe.jar`（mtime 置未来防重建），**442660 B**，sha256 `41d4a5de02b98fa13252b3f926c4772f88103f9f94b76dacb49cf34fa7b51ae1`（核实匹配）。
- 独立 game/state/存档副本；`NOCTURNE_SOFTWARE_GL=1 NOCTURNE_STATE=/tmp/p12-gui-forge/state NOCTURNE_GAME_DIR=/tmp/p12-gui-forge/game bash client.sh --overlay`；`overlay-key=RSHIFT`；`gui.log` 0 字节。
- 进入世界 `(-26.5,101,282.5)`；箱子 `(-27,102,283)`，slot0 diamond_sword×1；清空玩家背包。

## GUI 操作 + 箱子验证
- 初始（GUI 启动后）：会话 `70bb7077-a2f5-b92f-efc9-0079cbda8ef7`，request/ack `hudInventory 27 true`；`gui.conf` 初始不存在。
- RSHIFT 按住显示 GUI（`01-gui-open.png`）→ 点击 MODULES 标签 (319,38)（`02-modules-tab.png`）→ 真实鼠标点击 `Chest stealer` Toggle (1227,638)：
  - **request**：`1 70bb7077-a2f5-b92f-efc9-0079cbda8ef7 stealer 28 true`
  - **ack**：`1 70bb7077-a2f5-b92f-efc9-0079cbda8ef7 stealer 28 true | idle 5384074071079`
  - **gui.conf**：首次落盘，含 `stealer true`、`stealerEnderChest false`
  - `03-stealer-on.png`：Modules 页 Chest stealer 勾选。
- 松开 RSHIFT 回游戏，右键 `(-27,102,283)` 箱子（`04c-after-stealer-on-chest.png` 热键栏出现钻石剑），日志（`client.log` 21:12:11）：
  - `stealer menu open rows=3 title=Chest key=container.chest chestCount=1 invCount=0`
  - `stealer chest slot=0 item=sworddiamond count=1`
  - `stealer take slot=0 item=sworddiamond name=sworddiamond count=1 window=1`
  - `stealer close reason=no_eligible chestCount=0 invCount=1`
- 重新 RSHIFT 显示 GUI，点击同一 Toggle 关闭（`05-stealer-off.png` 未勾选）：
  - **request**：`1 70bb7077-a2f5-b92f-efc9-0079cbda8ef7 stealer 29 false`（revision 28→29 增加）
  - **ack**：`1 70bb7077-a2f5-b92f-efc9-0079cbda8ef7 stealer 29 false | 5440327728359`
  - **gui.conf**：`stealer false`
- 禁用验证：`/clear`；箱子 slot0 放 apple×1；右键开箱等 2.6s：`stealer` 日志 **0 条**，GUI 保持打开、apple 留在箱内（`06-disabled-chest-open.png`），无取物。

## 日志/清理/异常/未覆盖
- 全程 `confirm-mismatch`/`write_rejected`/`fault` 0；`FATAL` 0、`Exception` 0、`world render unavailable` 0、无 `frames.jsonl`；无旧双路径。
- `client.log`/`game.log`/`gui.log`/`gui.conf`/`overlay-key`/`request`/`ack`/`runtime`/`latency.jsonl`/`launch.json` 已保存；已停止游戏/GUI/隔离桌面，无残留；未提交。
- 说明：初次世界准备命令因 GUI 初始占焦点未生效，聚焦游戏后重做成功（`04b-chest-ready.png`）；最终证据以 `04c` 为准。
- 未覆盖：仅测普通箱 diamond_sword/apple 单件；未测末影箱开关、GUI 其他设置、HUD 编辑器；未测试 RSHIFT 长按焦点抖动边界（Forge 侧稳定）。

## 证据
`evidence/p12-gui-stealer-2026-12-30/forge/`：
`summary.md`、`client.log`、`game.log`、`gui.log`、`gui.conf`、`overlay-key`、`request`、`ack`、`runtime`、`latency.jsonl`、`launch.json`、`00-world-chest.png`、`00-launch.png`、`01-gui-open.png`、`02-modules-tab.png`、`03-stealer-on.png`、`04b-chest-ready.png`、`04c-after-stealer-on-chest.png`、`05-stealer-off.png`、`06-disabled-chest-open.png`。
