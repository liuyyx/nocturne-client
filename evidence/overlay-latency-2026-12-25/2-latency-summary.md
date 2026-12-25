# 2. P14.2 延迟真机测量 结果（FAIL）

方法：`./client.sh --overlay`，xdotool 保持右 Shift 显示覆盖界面；在 Dropdown 外观下对 "Name tags" 复选框执行 110 次点击（间隔 190ms，每次等待 request/ack）。原始数据：`latency.jsonl`（112 行 = 110 次操作 + 2 次前置 hudInventory/hudTarget 操作）。

`python3 -B probe/benchmark.py --latency "$state/latency.jsonl"` 输出（`latency-summary.json`）：

```json
{
  "count": 112,
  "p50_ms": 126,
  "p95_ms": 229,
  "max_ms": 45867,
  "pass": false
}
```

- count=112（≥100，满足）。
- p50=126ms，p95=229ms，max=45867ms（该 45867ms 为前置 hudInventory 记录，非本次 110 次点击；仅 110 次点击时 min 14ms / P50≈129ms / P95≈229ms / max≈244ms）。
- P95>50ms，FAIL。
- 原因分析：游戏在 `NOCTURNE_SOFTWARE_GL=1`（llvmpipe）下渲染帧率约 5fps，`frameMs` 步长中位数 202ms；延迟从 GUI publish 到游戏首个呈现帧，受软件渲染帧间隔主导（≥~200ms）。另有同步线程 20ms 轮询与 200ms ack 周期。并非 GUI 焦点丢失（覆盖期间 overlay=true、GUI focused）。
- 原始 JSONL 与 summary 已保存。
