# P15 · 最终对账与收尾（ACTIVE；15.1 PARTIAL，15.2 PARTIAL，15.3 BLOCKED）

日期：2026-12-25
状态：**ACTIVE**。当前不得报告 `PROJECT_COMPLETE`；P00–P14 仍有关键未完成项。

## 15.1 干净复现（PARTIAL）

- 已有 Linux Forge 1.8.9 正式入口证据：[README.md](../../../README.md)、[launch-status-2026-12-25](../../../evidence/launch-status-2026-12-25/)、[overlay-latency-2026-12-25](../../../evidence/overlay-latency-2026-12-25/)（正式启动、持久 state/game、独立窗口与 `--overlay`、运行状态、延迟测量）。
- 缺口：三端候选产物、旧配置升级/回退流程、首次无存档引导、其他锚点（1.21.11/26.3/1.16.5 等）。

## 15.2 反向检查（PARTIAL）

- `state-probe` 静态审计结论：
  - 落点：C01–C03、G01–G03、H01–H08、V01–V04、M01–M05；仅 Forge 1.8.9 为全功能，Fabric/其他版本仅 P00 短测；M02 无实现，BLOCKED。
  - 占位/假数据：GUI 预览控件仅预览；`serverOnly` 常禁；fixture 路径门控；legacy `settings==null` 仅测试使用。
  - 旧配置迁移：`legacy-v1.json`、`import.rs`、`FutureConfigGuard` 有测试；旧版回退流程缺。
  - 许可证/分发：仓库无 LICENSE/COPYING/NOTICE；依赖 eframe/egui/egui-wgpu/serde_json/x11rb/gtk4；11.2 模型未入库且授权未确认。
  - 文档一致性：本轮已同步（ARCHITECTURE/INTEGRATION/PROGRESS/P14/P15）。
- 缺口：23 项 ID 最终反查表、许可证/分发限制清单。
- 证据：[P12/report.md](../P12/report.md)、[P14/report.md](../P14/report.md)、[PROGRESS.md](../../../PROGRESS.md)、[legacy-v1.json](../../../probe/migration/legacy-v1.json)、[import.rs](../../../gui/src/import.rs)、[FutureConfigGuard.java](../../../probe/config/FutureConfigGuard.java)。

## 15.3 最终结项（BLOCKED）

P00–P14 当前状态：

- P00–P10：PASS（本机/Forge 范围；各平台差异见 P00–P10 报告）。
- P11：BLOCKED（11.2 模型训练版本/分发授权未确认）。
- P12：ACTIVE/PARTIAL（12.1/12.2/12.4 完成，12.3 未完成；vanilla 无入口 BLOCKED，NeoForge UNKNOWN）。
- P13：ACTIVE（13.1 Linux 本机 PASS；13.2 Windows/13.3 macOS 缺原生环境）。
- P14：ACTIVE/PARTIAL（14.1 缺原游戏基线与其余锚点；14.2 待 60fps 复测；14.3 TODO 长稳；14.4 PASS 本机范围）。

最小解锁条件：P11.2 确认目标哈希/训练版本/分发授权；P12.3 逐格验收；P13.2/13.3 原生 Windows/macOS；P14 补齐原游戏基线/其他锚点、60fps 延迟复测与 60 分钟长稳；P15 补齐 23 项 ID 反查表、许可证/分发清单与三端干净复现。

**结论：当前不得报告 `PROJECT_COMPLETE`。**

## 证据索引

- [P14/report.md](../P14/report.md)、[P14/14.1/environment.md](../P14/14.1/environment.md)、[P14/14.4/report.md](../P14/14.4/report.md)
- [P12/report.md](../P12/report.md)、[P13/report.md](../P13/report.md)、[P11/report.md](../P11/report.md)
- [evidence/hud-align-2026-12-25/](../../../evidence/hud-align-2026-12-25/)、[evidence/overlay-latency-2026-12-25/](../../../evidence/overlay-latency-2026-12-25/)、[evidence/p14-alloff-2026-12-25/](../../../evidence/p14-alloff-2026-12-25/)、[evidence/p14-hud-2026-12-25/](../../../evidence/p14-hud-2026-12-25/)
