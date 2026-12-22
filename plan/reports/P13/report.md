# P13 · 三个平台逐一签字（ACTIVE；13.1 Linux 本机范围 PASS）

日期：2026-12-22
范围：Linux Niri 隔离桌面、XWayland、NVIDIA RTX 5060 Laptop GPU；Windows/macOS 未接入。

## 状态

- **13.1 Linux**：本机范围已核验 GPU、窗口缩放（含运行时 scale 变化）、失焦、输入法、两种窗口与 XWayland 路径，见 [13.1/report.md](13.1/report.md)；虚拟输出仅 1280×800 单模式，运行时分辨率模式/物理显示器切换作为环境限制披露，记 **PASS（本机 Linux 范围）**。
- **13.2 Windows**：未开始，需原生 Windows 系统、显示缩放、显示器切换、窗口化/无边框、Alt+Tab、中文输入、快速松开右 Shift 与关闭恢复证据。
- **13.3 macOS**：未开始，需原生 macOS、硬件/后端、Retina 逻辑/物理尺寸、窗口切换与输入法证据。
- **13.4 对账**：未开始；依赖三端 ACCEPTANCE C 全适用组合与 P08 四格窗口、P09 编辑、P10 快转、P11 离线样例。

## 阻塞

- P13 整体未签：缺 Windows/macOS 真机与跨平台证据；P12.3 仍因 P11.2 资产确认与跨版本功能未接线未完成。
- 已存在 Linux 证据索引：[P00](../P00/00.1/fabric-12111-r1/report.md)、[P01](../P01/01.1/)、[P05](../P05/report.md)、[P07](../P07/report.md)、[P08](../P08/report.md)、[P09](../P09/report.md)、[P10](../P10/report.md)、[P11](../P11/report.md)。
