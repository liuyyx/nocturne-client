# P07 · DarkClient 风格 Dropdown

范围：Linux Niri 隔离桌面，1280×800 输出、100% 比例、约 1000 逻辑宽窗口；另测 820×520 窄窗。`ACCEPTANCE B` 的 1920×1080、2560×1440 与 150%/200% 显示比例本机输出未能覆盖，未宣称全矩阵通过。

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
- 未覆盖项：ACC B 的多分辨率/DPI 矩阵、真实游戏覆盖窗口中的 Dropdown（P08 接入后复测）。

## 构建与单测

- `cargo build --manifest-path gui/Cargo.toml` 成功。
- `cargo test --manifest-path gui/Cargo.toml`：17 passed（新增布局持久化缺失/往返/损坏 3 项）。
