# P13.1 · Linux Niri 平台验证（本机范围，PASS）

日期：2026-12-22
环境：Linux 7.3.9-1-cachyos x64；隔离 Niri 桌面；输出 `winit` 1280×800 @60Hz；NVIDIA GeForce RTX 5060 Laptop GPU，驱动 620.85.02；游戏使用 XWayland/X11 路径；Java 8/17/21/25 已装。

## 已核验项

| 项目 | 结果 | 证据 |
|---|---|---|
| 实际 GPU | PASS：游戏 F3 记录 RTX 5060 Laptop GPU、OpenGL 3.3.0、驱动 620.85.02；本机 `nvidia-smi` 一致 | [P00 00.1 报告](../../P00/00.1/fabric-12111-r1/report.md)、`baseline-hitboxes.png` |
| 窗口缩放 | PASS：P07 覆盖 1280×720/1280×800/1920×1080/2560×1440 × 100%/150%/200%；P08 覆盖 2560×1440 100/150/200 覆盖窗口；运行时缩放变化补测见下 | [P07 报告](../../P07/report.md)、[P07 accb](../../P07/accb/)、[P08 报告](../../P08/report.md) |
| 运行时显示缩放变化 | PASS（本机虚拟输出）：`niri msg output winit scale 1.5` 后输出逻辑尺寸 1280×800→853×533、scale=1.5；Nocturne GUI 窗口自适应为 `821×512`，Preview 下移并出现滚动条；恢复 scale=1.0 后输出回 1280×800 | [scale1.png](scale1.png)、[scale15.png](scale15.png)、[scale-change.txt](scale-change.txt) |
| 失焦 | PASS：P01 覆盖独立/覆盖窗口失焦、拖动中失焦、最小化；P07 拖动中失焦停止且位置落盘；P08 覆盖打开切回游戏隐藏且清理临时输入；P09 Keystrokes 失焦释放、无卡键 | [P01/01.1](../..//P01/01.1/)、[P07 报告](../../P07/report.md)、[P08 报告](../../P08/report.md)、[P09 报告](../../P09/report.md) |
| 输入法 | PASS：P05 XWayland XIM + fcitx5/Rime 组合输入 `nihao` 提交 `你好`；P08 覆盖窗口预编辑/候选/提交并落盘 `displayName "你好"` | [P05 报告](../../P05/report.md)、[P08 报告](../../P08/report.md)、[ime-overlay.log](../../P08/08.1/ime-overlay.log) |
| 两种窗口 | PASS（本机）：P08 独立窗口与覆盖窗口；覆盖 20 次按住/松开 `opens=20 closes=20`、聊天中不误开、F9 改键、透明/浮动、关闭请求只隐藏覆盖、点击穿透矩阵 16 项游戏 press=0 | [P08 报告](../../P08/report.md)、[08.1 证据](../../P08/08.1/) |
| X11/XWayland | 已验证 XWayland 路径（游戏与覆盖窗口）；P07 另用 `WINIT_X11_SCALE_FACTOR` 跑 100/150/200 缩放矩阵；原生 Wayland 覆盖可见性受 winit 限制，未宣称支持 | [P07 报告](../../P07/report.md)、[P08 报告](../../P08/report.md) |
| 游戏内平台能力 | Forge 1.8.9 P00/P02/P04/P08/P09/P10/P11.1/11.3/11.4/11.5 已在本机隔离桌面实测；P11.2 仍 BLOCKED | [P08](../../P08/report.md)、[P09](../../P09/report.md)、[P10](../../P10/report.md)、[P11](../..//P11/report.md) |

## 未覆盖 / 限制

- 隔离 Niri 的 Smithay `winit` 输出仅提供 1280×800 单一物理模式；`xrandr --output winit --mode 1024x768` 返回 `BadMatch`，无法在此虚拟输出验证运行时分辨率模式/物理显示器切换；已用运行时 scale 变化替代验证应用重排与输出逻辑尺寸变化。
- 独占全屏/无边框游戏窗口与多显示器热插拔未在本机虚拟输出验证；X11 原生（非 XWayland）未单独声称支持。
- Windows/macOS 原生平台未测；P12.3 ACCEPTANCE C 全适用组合仍未完成（P11.2 阻塞与跨版本功能未接线），因此 P13 整体未签。

## 结论

13.1 在本机 Linux Niri/XWayland 范围已核验 GPU、缩放（含运行时 scale 变化）、失焦、IME、两种窗口与 XWayland 路径；隔离虚拟输出仅支持 1280×800 单模式，运行时分辨率模式/物理显示器切换作为环境限制披露；本项记 **PASS（本机 Linux 范围）**，P13 整体仍因 Windows/macOS 与 13.4 对账未完成而记 ACTIVE。
