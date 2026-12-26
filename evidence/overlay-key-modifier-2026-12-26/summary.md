# 覆盖键修饰键（Shift+Q）真机验证（2026-12-26）

## 配置
- 新临时 state `/tmp/p14-ovkey/state`；`gui.conf` 中 `secondKey Shift+Q`（其余字段沿用产品配置）。
- `./client.sh --overlay`（硬件 GL，游戏目录复用 `/tmp/nocturne-prod/game`）；run.sh 自动重建 `nocturne-probe.jar`（12-26 12:59，含新修饰键映射）。
- 启动后 `$state/overlay-key` 内容为 **`Shift+Q`**（GUI 发布成功）；游戏内 HUD Keybinds 同步显示 `Menu Shift+Q`。

## 事件验证（xdotool 驱动，读取 `$state/hold` 与窗口列表）
| 操作 | hold | 窗口 | 结论 |
|---|---|---|---|
| 仅按住右 Shift（Shift_R）1.2s | 文件不存在（未产生 open） | 仅 Minecraft，GUI 隐藏 | PASS：不再响应 RSHIFT |
| 按住 Shift_L + Q | `open 32196364547970` | Nocturne · Controls 显示并聚焦 | PASS：Shift+Q 打开覆盖界面（截图 `01-shift-q-open.webp`，底部显示 “Shift+Q overlay”） |
| 松开 Q（Shift 仍按住） | `closed 32203911010512` | GUI 隐藏、Minecraft 重新聚焦 | PASS：松开任一键关闭 |
| 再按 Shift_L + Q → 先松开 Shift（Q 仍按住） | `open 32212571156527` → `closed 32213817063426` | GUI 隐藏、Minecraft 聚焦 | PASS：松开修饰键同样关闭 |

- 游戏日志无 `world tick/render unavailable`、`product trajectory read failed`、异常栈。
- 未覆盖：普通无修饰键 token 的快速对照（可选，`secondKey F8`）未执行；仅验证 Shift+Q 与旧 RSHIFT 失效。

## 证据
`evidence/overlay-key-modifier-2026-12-26/`：`summary.md`、`01-shift-q-open.webp`、`gui.conf`、`overlay-key`、`hold`、`launch.log`、`game.log`。
