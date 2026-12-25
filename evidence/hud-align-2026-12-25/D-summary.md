# D. 回归结果

- 状态 token：`state/ack` 含 `active ...`；日志 `stealer enabled=true`、`killaura state=disabled`、`scaffold state=no_material`，状态切换正常。
- 日志异常：`game.log` 中 `world tick unavailable`=0、`world render unavailable`=0、`product trajectory read failed`=0、无 Java 异常栈；仅 OpenAL 无声卡环境 ERROR（与产品逻辑无关）。原始日志：`D-game.log`。
- `latency.jsonl` 有记录（重启前 1 行：hudInventory ms=59290；后续运行继续写入），P14.2 记录存在。
- 已关闭本次启动的 GUI/游戏进程，并执行 `mcp-niri_cua_isolated desktop --action stop` 关闭隔离桌面。
- 结论：PASS。
