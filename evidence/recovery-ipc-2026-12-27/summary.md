# Forge 1.8.9 产品模式 IPC 恢复门槛验证（2026-12-27）

## 环境
- 当前产品 `probe.jar`（`/tmp/nocturne-prod/game/mods/nocturne-probe.jar`，产品模式自动构建）+ `gui/target/debug/nocturne-gui --overlay`；state/game 复用 `/tmp/nocturne-prod/{state,game}`（存档 `save-source`）；`NOCTURNE_SOFTWARE_GL=1`；**未设 `NOCTURNE_FRAMES`/`NOCTURNE_FIXTURE`**。
- 隔离桌面显示 1280×800；xdotool 按住右 Shift 显示覆盖 GUI（窗口 `Nocturne · Controls`，focused），点击/滑条通过隔离桌面输入。初始 GUI session `b93cb484-65de-b126-f861-3f2c4cd2805d`，进入世界后 `gui.conf names=true`，ack `hudInventory 25 true / active`。
- 进入世界后 GUI 可正常显示与操作（`phase2-after-30clicks.png` 覆盖界面完整显示、无崩溃）。

## 1. 连续修改（30 次 Name tags 点击，间隔 50ms）：PASS
- 初始 `names=false`、request rev26、latency 401 行、gui.log 0B。
- 30 次点击（pointer_sequence，50ms 间隔）后：`gui.conf` `names=false`（30 次偶数翻转最终与最后意图一致）；request rev26→**rev56**（+30），ack 与 request 逐字节一致（`names 56 false`）；`latency.jsonl` 401→**431**（+30，revision 27..56 连续）；无中间值残留；gui.log 仍 0B；无 panic/异常。
- 说明：request/ack 文件为原子单行覆盖（各 1 行），以 `latency.jsonl` 记录每条被游戏接收的 revision 作为请求条数依据。

## 2. 游戏无响应（kill -STOP）：PASS
- 先将 names 置 true：request rev57、ack `names 57 true / active`、`world feature names=true`。
- 对游戏 Java PID 1713582 发送 `kill -STOP`（状态 `T`，持续约 4.65s）；期间 20 次 Name tags 点击（50ms 间隔，起始 true，偶数次后最后意图 true）。
- 期间观察：GUI PID 1718456 存活、gui.log 0B、无异常/panic；request 最终 `names 59 true`（revision 仅 57→58→59：首击 rev58 false 被队列最新值 rev59 true 合并覆盖，未产生 20 条请求，队列未无限增长）；ack 保持旧 rev57（未错误前进）。
- `kill -CONT` 后：ack 由 `not-ready` 很快收敛为 `names 59 true / active`；`latency.jsonl` 仅新增 **1 行 rev59**（`ms=1502`，无 rev58 中间值）；`game.log` 无 `world feature names=false` 回放，画面名牌仍开启（`phase3-game.png`），游戏正常渲染；仅有预期的 `Can't keep up! ... Running 4659ms behind, skipping 93 tick(s)` 服务端告警；无产品异常。

## 3. 断线重连（kill GUI 后用同一 state 重启）：PASS
- kill GUI PID 1718456（转为 defunct）；同 state 重启新 GUI PID **1722519** 存活，`runtime` 发布新 session `4a4f0d3c-7c0a-9b41-f38b-acb00a71920c`（447ms）。
- 配置重放：新 session revision 1..**25**（25 个设置按 gui.conf 重放），`latency.jsonl` 433→**458**（+25）；ack 收敛到 `hudInventory 25 true / active`；最终 `gui.conf names=true` 与游戏最终状态一致。
- 未重放旧操作：request/ack 仅含新 session，无旧 session `b93cb484-...` 请求；game.log 无旧 names 翻转；游戏窗口 focused 且正常渲染（`phase4-reconnected-game.png`）；gui.log 0B。

## 4. 日志/清理
- `gui.log` 0 字节（无 panic/错误）；`game.log` 233 行，无 `world tick unavailable`/`world render unavailable`/`product trajectory read failed`/产品异常栈；仅既有 FML 签名、Twitch、OpenAL 无声卡告警与 STOP 导致的 server keep-up 告警。
- 已关闭 GUI 与游戏 Java 进程，隔离桌面 stopped。

## 未覆盖
- 硬件 GL（本次 `NOCTURNE_SOFTWARE_GL=1`）；磁盘满/权限失败等写文件错误注入；超过单个 ACK_TIMEOUT（3s）多轮重试；游戏 STOP 期间重启 GUI；多次重复重连（本次 1 次）；断线重连后覆盖界面再次按住 Shift 的独立截图（重连后已确认 GUI 隐藏/游戏 focused 与配置重放 ack 收敛）。

## 证据
`evidence/recovery-ipc-2026-12-27/`：`summary.md`、`phase2-after-30clicks.png`、`phase3-game.png`、`phase3-recovered.png`、`phase4-reconnected-game.png`、`gui.log`、`game.log`、`latency.jsonl`、`gui.conf`、`request`、`ack`、`runtime`。
