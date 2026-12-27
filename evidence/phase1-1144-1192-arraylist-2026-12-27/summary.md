# Fabric 1.14.4 / 1.19.2 HUD ArrayList 直接可见补齐（2026-12-27）

## 结论
- **1.14.4：PASS** — 右上 ArrayList 直接可见，条目顺序/文字：`Trajectories`、`Name Tags`、`Ore ESP`、`ESP`（不同长度），无教程 toast 遮挡。
- **1.19.2：PASS** — 右上 ArrayList 直接可见，条目顺序/文字：`Trajectories`、`Name Tags`、`Ore ESP`、`ESP`，无教程 toast 遮挡。

## 1.14.4
- 缓存/探针：`~/.cache/nocturne-fabric-p00/1.14.4`（Java 8，`probe.jar` 183.2K）；存档 `/tmp/p14-263/save` 副本（1.21.11 降级，`Load Anyway` 后加载）；临时 state `/tmp/phase1-1144-arraylist/state`。
- 首次启动教程 toast 遮挡 ArrayList；在临时 work `options.txt` 加 `tutorialStep:none` 后重启（同 work/存档，`1144-launch2.log`），进入世界位于 `(0.5, 4.0, 0.5)`。
- state 请求 `hudArrayList=true`、`names=true`、`worldEsp=true`、`worldTraj=true`、`worldOre=true` 全部 ack；日志 `[Nocturne] nameScale 100 fontHeight 9`、`[Nocturne] world feature ore=true`。
- 截图 `1144-arraylist.png`：右上 ArrayList 面板直接显示 4 行；通知栏同时显示 `Name Tags enabled` / `ESP enabled` / `Trajectories enabled` / `Ore ESP enabled`。
- 日志无 `world tick unavailable`/`world render unavailable`/`product trajectory read failed`/FATAL。

## 1.19.2
- 缓存/探针：`~/.cache/nocturne-fabric-p00/1.19.2`（Java 17，`probe.jar` 185.4K）；临时 work `/tmp/phase1-1192-work`（`options.txt` 含 `tutorialStep:none`）；state `/tmp/phase1-1192-arraylist/state`。
- **偏差**：直接用 1.21.11 存档降级时 1.19.2 服务端报 `MalformedJsonException` 无法入世（`1192-launch.log`）；改用既有 `/tmp/p14-1165/save`（1.8.9 存档）副本升级，成功入世于 `(-51.5, 81.0, -169.5)`（`1192-launch2.log`）。
- state 请求 `hudArrayList=true`、`names=true`、`worldEsp=true`、`worldTraj=true`、`worldOre=true` 全部 ack；日志 `[Nocturne] nameScale 100 fontHeight 9`、`[Nocturne] world feature ore=true`。
- 截图 `1192-arraylist.png`：右上 ArrayList 面板直接显示 4 行；通知栏显示 `Name Tags enabled` / `ESP enabled` / `Trajectories enabled` / `Ore ESP enabled`。
- 日志无 `world tick unavailable`/`world render unavailable`/`product trajectory read failed`/FATAL。

## 未覆盖/限制
- 1.19.2 未用 1.21.1 降级存档（既有 1.21.11 降级失败，改用既有 1.8.9 存档升级）；1.14.4/1.19.2 本次只验证 ArrayList 可见与条目顺序，未重复验证世界层 markers/ESP 渲染细节；1.14.4 通过临时 `options.txt` 关闭教程 toast。
- 已关闭游戏并停止隔离桌面。

## 证据
`evidence/phase1-1144-1192-arraylist-2026-12-27/`：
`summary.md`、`1144-arraylist.png`、`1192-arraylist.png`、`1144-launch.log`、`1144-launch2.log`、`1192-launch.log`、`1192-launch2.log`、`1144-request.txt`、`1144-ack.txt`、`1144-runtime.txt`、`1192-request.txt`、`1192-ack.txt`、`1192-runtime.txt`。
