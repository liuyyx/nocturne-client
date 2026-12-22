# P14 · 性能与长期稳定性(ACTIVE;14.4 自动回归 PARTIAL)

日期:2026-12-22
状态:**ACTIVE**。14.1 基准、14.2 初始门槛、14.3 长稳均未开始;14.4 自动回归通过,游戏内复跑与计分板核验待补。

## 状态

- **14.1 基准**:PARTIAL。环境/阈值、`probe/benchmark.py` 帧时间/资源采样与多轮汇总完成;HUD+标签框状态在 Forge 1.8.9 完成 3 轮实测(P95 中位数 18.79ms、最差 19.05ms),原游戏/全部关闭/GUI 状态、其余锚点(含 1.16.5)待补。见 [14.1/environment.md](14.1/environment.md)。
- **14.2 初始门槛**:TODO。关闭全部功能 P95 增量 ≤ max(5%, 0.5ms),常用 HUD ≤ max(10%, 1ms),GUI 操作到首个呈现帧 P95 ≤ 50ms(≥100 次)。
- **14.3 长稳**:TODO。每系统至少一个锚点 60 分钟,切换 GUI 100 次、世界 20 次、重连 10 次,比较预热结束与结束时资源。
- **14.4 复验保护**:PASS(本机/既有原始帧范围)。自动回归全部通过;P02 normal 三锚点 pass:true,previous-camera/offset-8 均 pass:false;P00 过期帧 4 tests、P08 导入 6 tests 通过;断连/禁用与 P10 同场景计分板证据引用。详见 [14.4/report.md](14.4/report.md)。

## 阻塞

- P14 整体需完成 14.1–14.4 并取得 Windows/macOS 平台记录;当前仅 Linux 自动回归证据。
- P13 整体仍缺 Windows/macOS 真机;P11.2/P12.3 未签。
