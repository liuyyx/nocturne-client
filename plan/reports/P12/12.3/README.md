# P12.3 · ACCEPTANCE C 逐格验收准入与阻塞矩阵（未开始）

日期：2026-12-21
状态：**未完成**。本轮只核对准入条件与已有证据覆盖，不新增伪造 PASS，不把 P12.2 的 P00 短测当作 ACCEPTANCE C。

## 验收前置

- 首个原生环境：Linux Niri/XWayland 隔离桌面，RTX 5060，窗口化。
- P12.3 要求在首个可用原生环境对每个适用版本与加载环境执行 ACCEPTANCE C：真实启动、加载世界、逐项测试（P00/P02/P04 与 P08/P09/P10/P11 功能）。
- 当前阶段依赖 P07–P11；P11 仍 BLOCKED（仅 11.2 模型资产来源/授权待用户确认；11.1、11.3、11.4、11.5 已完成 Forge 1.8.9 两轮离线验收，见 [P11/report.md](../../P11/report.md)），不能签 P12.3。

## 现有证据覆盖（Linux）

| 组合 | P00 | P02/P04 | P08 | P09 | P10 | P11 | 结论 |
|---|---|---|---|---|---|---|---|
| Forge 1.8.9 | PASS（P00 锚点 + P12.2 短测） | PASS（P02/P04 锚点） | PASS（本机范围） | PASS（1.8.9 范围） | PASS（1.8.9 范围） | BLOCKED（11.1/11.3/11.4/11.5 PASS；11.2 BLOCKED） | **BLOCKED** |
| Fabric 1.16.5 | PASS（P03 锚点） | PASS（P03/P04 锚点） | 未接线/未测 | 未接线/未测 | 未接线/未测 | BLOCKED | **BLOCKED** |
| Fabric 1.21.11 | PASS（P00 锚点） | PASS（P04 锚点） | 未接线/未测 | 未接线/未测 | 未接线/未测 | BLOCKED | **BLOCKED** |
| Fabric 26.3 | PASS（P00 锚点） | PASS（P04 锚点） | 未接线/未测 | 未接线/未测 | 未接线/未测 | BLOCKED | **BLOCKED** |
| 其余 Fabric/Forge 适用版本 | P00 短测 PASS（见 `12.2/*-p00.log`） | 未逐版本跑 P12.3 | 未逐版本 | 未逐版本 | 未逐版本 | BLOCKED | **NOT RUN** |
| 原版（vanilla） | 无受支持入口 | — | — | — | — | — | **BLOCKED**（201 行） |
| NeoForge | 官方元数据不可达 | — | — | — | — | — | **UNKNOWN**（201 行） |

## 环境准备进展

- Java 16 持久缓存 `$HOME/.cache/nocturne-jre16` 已登记到 P12.1 清单的 1.17/1.17.1 行；`probe/fabric/run.sh` 在未设置 `PROBE_JAVA` 且要求 Java 16 时自动回退该路径，已用 `bash -x` 验证解析到 `/home/liuyyx/.cache/nocturne-jre16/bin/java`。
- P00/P12.2 的 Forge 54 版、Fabric 49 版短测日志仍在 `plan/reports/P12/12.2/`；它们只证明各版本 P00 投影/标签一致性，不替代 P02/P04/P08/P09/P10/P11 的逐项验收。

## 解除条件

1. P11 解除阻塞或用户明确允许按当前状态记录 P12 阻塞。
2. 将 P08/P09/P10 等功能按版本族接入对应 Fabric/Forge 宿主，并按 P12.3 要求在 Linux 原生环境逐格真实执行、保留证据。
3. 每次适配器改动后复测对应族首尾、改动版本和受牵连能力；不得用组内相似替代逐个实测。
