# P07 · DarkClient 风格 Dropdown（含 ACCEPTANCE B 本机矩阵）

范围：Linux Niri 隔离桌面、X11/XWayland 窗口，1280×720、1280×800、1920×1080、2560×1440 输出，100%/150%/200% 缩放；另测 820×520 窄窗。中英双语沿用 P05/P06 基线（本轮未逐格重切语言）。

## 07.1 PASS · 面板

- 7 个类别面板固定宽 168 逻辑像素，位置独立保存在 `gui-ui.conf`；可拖动面板标题栏移出并重叠。实测将 Rendering 从 `20,70` 拖至 `511,325`，落盘并在重启后恢复。[默认](01-darkclient-default.png)、[拖动重叠](03-overlap-drag.png)。
- 标题栏始终保留拖动区；右侧 20×20 折叠箭头独立响应，点击折叠后仅保留 30px 标题栏。[折叠](02-collapsed.png)。
- 展开面板内部独立 `ScrollArea`，实测滚动 Rendering 到 Hide behind walls 不影响其他面板。
- 重叠时仅最上层响应：Rendering 拖到 HUD 上方后点击重叠区域复选框，改动的是 Rendering 的 `frameParts`（1→3），HUD 未被修改；点击/拖动会把该面板提升到顺序末尾。
- 拖至右下角 `919,585` 后缩到 820×520 再放大到 1248×768，位置保持且标题可见；`Reset UI/重置布局` 清空持久化布局并按当前窗口重算默认网格，实测 7 个面板恢复 `20,70` 等默认位置、全部 `collapsed=false`。[重置布局](06-reset-layout.png)。

## 07.2 PASS · 一份设置

- `Store` 是唯一业务配置源。Fatality 关闭 `Name tags` 后配置落盘 `names false`，切到 Dropdown 展开 Rendering 可见同名复选框未勾选；在 Dropdown 勾回后配置为 `names true`，再切回 Fatality 同步。[重启保留](07-restart-dropdown.png)。
- 界面状态单独写入 `gui-ui.conf`（shell、Fatality 分类、面板顺序、各面板 x/y/collapsed），与 `gui.conf` 的设置值分离；空布局默认选中 Fatality，主动切到 Dropdown 后重启直接恢复 Dropdown，Fatality 的 Modules 分类与 Dropdown 面板折叠/位置各自保留。
- 连续 10 轮往返切换界面（20 次壳层切换）后 `gui.conf` 的 md5 未变化（`6e62bd042312b25fd0e53faf73ace7f5`），面板折叠状态和设置值保持不变，无重复应用。

## 07.3 PASS（本机范围） · 搜索与动画

- Dropdown 底部共用搜索框与清空按钮，跨类别搜索 `name` 命中 Rendering、World、Profile；折叠的 World 在搜索期间临时展开显示匹配行，清空后恢复原折叠状态且颜色/位置未变。[搜索定位折叠项](04-search-collapsed.png)、[清空恢复](05-search-cleared.png)。
- 折叠箭头使用 120 ms 旋转过渡 `animate_bool_with_time`；连续双击间隔 70 ms 时最终 `collapsed=false` 与配置文件一致。
- 展开中立即切回 Fatality，再切回 Dropdown 时折叠状态已落盘为展开；拖动中启动第二窗口使焦点离开，拖动在释放后停止，位置 `511,325` 已落盘，重新聚焦并移动指针不会继续跟随，控件状态一致。[失焦现场](08-focus-loss.png)。
- 未覆盖项：Windows/macOS 原生平台、Wayland 原生覆盖可见性（winit 限制，XWayland 路径已测）；真实游戏覆盖窗口中的 Dropdown 见 P08 报告。

## ACCEPTANCE B · 分辨率/DPI 矩阵（本机范围）

X11 后端用 `env -u WAYLAND_DISPLAY WINIT_X11_SCALE_FACTOR=<1.5|2.0>`，Niri 输出比例固定 1.0；每格使用独立空状态目录重启，避免沿用上一比例的面板坐标。截图见 [`accb/`](accb/)。

| 物理输出 | 显示比例 | 逻辑尺寸 | Fatality | Dropdown |
|---|---:|---:|---|---|
| 1280×720 | 100% | 1280×720 | `1280x720-100-fatality.png` | `1280x720-100-dropdown.png` |
| 1280×720 | 150% | 853×480 | `1280x720-150-fatality.png` | `1280x720-150-dropdown.png` |
| 1280×720 | 200% | 640×360 | `1280x720-200-fatality.png` | `1280x720-200-dropdown.png` |
| 1920×1080 | 100% | 1920×1080 | `1920x1080-100-fatality.png` | `1920x1080-100-dropdown.png` |
| 1920×1080 | 150% | 1280×720 | `1920x1080-150-fatality.png` | `1920x1080-150-dropdown.png` |
| 1920×1080 | 200% | 960×540 | `1920x1080-200-fatality.png` | `1920x1080-200-dropdown.png` |
| 2560×1440 | 100% | 2560×1440 | `2560x1440-100-fatality.png` | `2560x1440-100-dropdown.png` |
| 2560×1440 | 150% | 1706×960 | `2560x1440-150-fatality.png` | `2560x1440-150-dropdown.png` |
| 2560×1440 | 200% | 1280×720 | `2560x1440-200-fatality.png` | `2560x1440-200-dropdown.png` |

- 三档比例下文字、控件和面板随逻辑尺寸缩放，未见重叠或越界；Dropdown 150%/200% 标题和标签按设计省略（如 `Panel opa...`），面板内滚动可用。
- 1920×1080 200% Dropdown 第二行面板底部由画布/面板滚动到达，`1920x1080-200-dropdown-scrolled.png` 记录滚动后状态；其余矩阵格默认布局全部在可见区内。
- 1280×800 基线 150%/200% 另见 `1280x800-150-*`、`1280x800-200-*`（已存在）。

## 构建与单测

- `cargo build --manifest-path gui/Cargo.toml` 成功。
- `cargo test --manifest-path gui/Cargo.toml`：29 passed（布局持久化、桥接回执与写入安全回归；日志见 `P08/08.3/rust-tests.log`）。
