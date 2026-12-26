# P14 · 性能与长期稳定性(ACTIVE;14.1 PARTIAL,14.2 PASS,14.4 PASS)

日期:2026-12-22
状态:**ACTIVE**。14.1 基准 PARTIAL（HUD、all-off、GUI 三轮与 Fabric 1.21.11 锚点已采样，原游戏基线工具缺口/26.3/1.16.5 锚点待补）；14.2 初始门槛 PASS（2026-12-26 真机复测 110 次 P95 25ms ≤ 50ms，覆盖模式约 63fps）；14.3 长稳 TODO；14.4 自动回归通过，游戏内复跑与计分板核验待补。

## 状态

- **14.1 基准**:PARTIAL。环境/阈值、`probe/benchmark.py` 帧时间/资源采样与多轮汇总完成；接入后全部关闭（加载探针、全部功能 false）在 Forge 1.8.9 完成 3 轮（固定场景/相机、每轮 60s 预热 + 120s 采样，P95 中位数 20.186ms、最差 20.566ms，证据 `evidence/p14-alloff-2026-12-25/`）；常用 HUD 加标签与框在同场景、硬件 GL 完成 3 轮（P95 中位数 17.626ms、最差 19.346ms，相对 all-off 增量 -2.560ms/-12.7%，证据 `evidence/p14-hud-2026-12-25/`）；GUI 展开完成 3 轮（Round1 引用同场景试点，Round2/3 新采样；P95 中位数 17.072ms、最差 18.519ms，证据 `evidence/p14-gui-2026-12-25/`）；Fabric 1.21.11 锚点完成 3 轮（reference-p00-20261219 场景、416×248 逻辑视口、约 30fps、探针 jar 12-19 构建；P95 中位数 36.448ms、最差 36.682ms，证据 `evidence/p14-anchor-1.21.11-2026-12-26/`，场景/分辨率/窗口与 1.8.9 不同不可直接比较）。HUD 与 all-off 同场景/同相机但非同时间段；原游戏基线仍缺精确帧时间：外部工具 `mangohud`/`vkcapture`/`vkbasalt`/`apitrace`/`fpsmon`/`dstat`/`perf` 均不可用，仅 `nvtop` GPU 利用率（非帧时间），最小解锁条件为安装 MangoHud/PresentMon 或允许最小外部帧采样；26.3/1.16.5 锚点需网络准备（1.16.5 未接入），14.1 保持 PARTIAL。见 [14.1/environment.md](14.1/environment.md)。
- **14.2 初始门槛**:PASS（2026-12-26 真机复测）。修复：Probe overlay 期间临时放宽 `limitFramerate=260` + 关闭 Display vsync（关闭/退出恢复）；`Settings.synchronize` 拆分 request/overlay-key 5ms 轮询与 200ms ack 心跳（新 raw/状态变化立即写 ack，pending/inWorld/FIFO 语义不变）。真机 `./client.sh --overlay`（硬件 GL/prime-run）110 次 Name tags 操作：`latency.jsonl` 110 行（`id=names`，revision 28–137 连续，无菜单回放/启动请求），`count=110, p50=13ms, p95=25ms, max=27ms, pass=true`（门槛 P95 ≤ 50ms）；覆盖模式帧步长中位数 15.82ms（约 63.2fps）；释放 RShift 后恢复焦点，`options.txt` 保持 `maxFps:120 / enableVsync:true / pauseOnLostFocus:true`，日志无异常。早期 2026-12-25 约 5fps/`frameMs` 200ms、P95 219/204ms FAIL 已由 overlay 帧率修复与同步轮询修复解决。证据 `evidence/overlay-latency-2026-12-26/`（`2-sync-summary.md`、`latency-sync.jsonl`、`latency-sync-summary.json`、`frames.jsonl`、`sync-launch.log`、`sync-gui.log`）。
- **14.3 长稳**:TODO。每系统至少一个锚点 60 分钟,切换 GUI 100 次、世界 20 次、重连 10 次,比较预热结束与结束时资源。
- **14.4 复验保护**:PASS(本机/既有原始帧范围)。自动回归全部通过;P02 normal 三锚点 pass:true,previous-camera/offset-8 均 pass:false;P00 过期帧 4 tests、P08 导入 6 tests 通过;断连/禁用与 P10 同场景计分板证据引用。详见 [14.4/report.md](14.4/report.md)。

## 阻塞

- P14 整体需完成 14.1–14.4 并取得 Windows/macOS 平台记录;当前仅 Linux 自动回归证据。
- P13 整体仍缺 Windows/macOS 真机;P11.2/P12.3 未签。
