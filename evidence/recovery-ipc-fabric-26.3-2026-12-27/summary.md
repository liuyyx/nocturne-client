# Fabric 26.3 GUI 连续修改 / 无响应合并 / 断线重连（P12.3 补齐，2026-12-27）

## 结论
**PASS** — 连续 30 次快速切换、游戏 `SIGSTOP` 4.5s 期间 20 次点击、GUI kill 后同 state 重启全部通过：无 panic/崩溃，request 按 ID 合并（STOP 期间仅 2 个新 request，非 20 个），CONT 后收敛最后意图且无过期中间值回放，重连新 session 完整重放 25 项设置并恢复物理 RSHIFT 覆盖显示。

## 环境与方法
- 当前 26.3 `probe.jar` 198418B（sha256 `f768a7e94502ba90…`）+ `/tmp/p14-263/save` + 临时 state `/tmp/recovery-ipc-263/state` + `nocturne-gui --overlay`；XWayland `:3` 隔离桌面；进入世界后**直接物理按住 Right Shift**（xdotool keydown/up，未用 hold 注入）显示并保持覆盖 GUI；点击用 desk-input 虚拟指针（Name tags 复选框 `(504,118)`）。三阶段中覆盖 GUI 均保持显示/focused，游戏 `Saving and pausing game` 0、帧计数持续增长。

## 1. 连续 30 次 Name tags 快速点击
- 点击间隔：每击调用 25.4–32.3ms（加 30ms 间隔，实际约 55–62ms <100ms）；总 span **1.68s**。
- `gui.conf` 保存 **30 次**（mtime 唯一 30）；request 转换 31 次：初始 `hudInventory 25` → `names 26..55` 连续；最终 request `names 55 true`、ack 收敛、`gui.conf names=true`。
- `latency.jsonl` 新增 **30 行**，全部 `id=names`、revision 26–55 连续；ms **2–24ms**（中位 13ms，P95 21ms）；无中间残留。
- 截图 `rapid30-overlay.png`（覆盖 GUI 可见）。

## 2. 游戏无响应（`SIGSTOP` 4.5s + 20 次点击）
- 游戏 Java pid 2147959；STOP 期间 GUI pid 2148861 存活、overlay focused、无 panic；20 次点击均保存 `gui.conf`（mtime 唯一 21，含初始）。
- request 仅 **3 次状态**（初始 `names 55 true` → `names 56 false` → `names 57 true`）：首次点击发布 rev56 后 GUI 等待 ack；3s `ACK_TIMEOUT` 后发布队列中合并后的最新值 rev57；**未产生 20 条 request，队列未增长**。
- STOP 期间 ack 保持 `names 55 true`，latency 保持 30 行不变；CONT 后 ack 收敛 `names 57 true`、`gui.conf=true`；latency **+1 行**：`{"id":"names","revision":57,...,"ms":1514}`（publishMs 6178.754→frameMs 6180.268，包含剩余 STOP 时间）；**无 rev56 false 的过期回放**。
- 隐藏覆盖后截图 `after-stop-cont.png`：游戏正常渲染 HUD、`Name Tags enabled x30`、名牌可见、非暂停；日志 `Saving and pausing game` 0，frames 2133→4317。

## 3. GUI 断线重连
- kill 旧 GUI pid **2148861**（runtime `25c7506a-0559-dcc1-95b9-0713ff9c2743`）→ 同 state 重启新 GUI pid **2150440**、runtime 新 session `afb54508-56e6-fd31-e8a2-6d661d4f24a3`。
- 25 项设置按 `HOST_SETTINGS` 顺序重放 revision 1–25（`names`…`hudInventory` 25 个 ID 全部出现）；最终 request `hudInventory 25 true`、ack 收敛 active；latency 31→56（**+25 行**，revision 1–25，ms 1–32、中位 13）。
- 新 session 期间未重放旧 session 操作（新 latency 仅 rev1–25；旧 rev26–57 无新增）。
- 重连后物理 RSHIFT 再次显示覆盖 GUI（`reconnect-rshift.png`）、hold open；松开 hold closed/GUI 隐藏/游戏重聚焦；游戏继续渲染（frames 4317）、无暂停。

## 日志与清理
- `gui.log` 0 字节；游戏日志无产品异常/`world tick unavailable`/`world render unavailable`/`product trajectory read failed`/FATAL/panic；Exception 33/ERROR 9 为既有离线认证/缺失资源/Narrator/OpenAL 告警。
- 已关闭游戏/GUI 并停止隔离桌面。

## 未覆盖/备注
- STOP 4.5s 超过 GUI `ACK_TIMEOUT=3s`，因此观测到 rev56→rev57 一次合并重发；这正是按 ID 合并行为，非 20 条队列。
- rev57 的 latency 1514ms 包含 STOP 剩余时间，不代表正常帧延迟；其余阶段 ms 正常。
- 单次真机样本；仅 Linux 隔离桌面软件 GL；未做多 GUI 并发。

## 证据
`evidence/recovery-ipc-fabric-26.3-2026-12-27/`：
`summary.md`、`report.json`（含 `final_state`）、`latency.jsonl`（56 行）、`launch.log`、`frames.jsonl`、`gui.log`、`rapid30-overlay.png`、`after-stop-cont.png`、`reconnect-rshift.png`、`request`、`ack`、`runtime`、`gui.conf`、`hold`、`overlay-key`、`analysis.txt`、`final-analysis.txt`。
