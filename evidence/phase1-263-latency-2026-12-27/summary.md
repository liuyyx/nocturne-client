# Fabric 26.3 latency.jsonl 真机验证（2026-12-27）

## 结论
**PASS** — 26.3 Host 已逐帧调用 `settings.logLatency(System.currentTimeMillis())`（`probe/fabric/26.3/Host.java:145`）；10 次 Name tags 切换在 state 下生成 **10 行** `latency.jsonl`，全部 `id=names`、revision 26–35 连续、`ms` 9–17ms，无异常。

## 环境
- 当前 26.3 `probe.jar`：190362B，sha256 `684b4b610bde923f63b77a442e3c990fb98490cdf8566bb6f1ddf740ae06da66`。
- 26.3 缓存 + `/tmp/p14-263/save` 副本 + 临时 state `/tmp/phase1-263-latency/state` + `gui/target/debug/nocturne-gui --overlay`；GUI 在世界加载前启动并完成初始设置同步（入世前请求不写入 latency），进入世界后通过共享桥 `hold` 打开 GUI（X11 `:3` 保持 Shift 通过 shift guard），点击 Name tags 10 次。
- GUI 初始 state 无 `gui.conf`/`latency.jsonl`；10 次点击 revision 26→35，值 false/true 交替，最终 `names true`，`gui.conf` sha256 `d6a443a4718ecb614d1133bc5f0efd567e151f0fbde3768fb28372ee405c7885`。

## 结果
| 项 | 结果 |
|---|---|
| Name tags 切换 | 10/10 成功，revision 26–35 连续，ack 10/10 收敛 |
| `latency.jsonl` | 10 行，全部可解析 |
| 字段 | `id="names"` 10/10；revision 26–35；publishMs/frameMs 递增；ms 9–17ms（p50 11.5ms） |
| 日志 | `world tick unavailable` 0、`world render unavailable` 0、`product trajectory read failed` 0、FATAL 0；Exception 33/ERROR 9 均为离线认证/Realms/缺失可选资源/Narrator/OpenAL 既有告警；`gui.log` 0 字节 |

- latency 示例：`{"id":"names","revision":26,"publishMs":1798343328405,"frameMs":1798343328421,"ms":16}`；首行 16ms，末行 12ms。
- 结束后已关闭游戏/GUI 并停止隔离桌面。

## 证据
`evidence/phase1-263-latency-2026-12-27/`：
`summary.md`、`latency.jsonl`、`records.json`、`launch.log`、`gui.conf`、`gui.log`、`request`、`ack`、`runtime`。
