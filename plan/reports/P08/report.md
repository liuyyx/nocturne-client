# P08 · 旧配置导入、安全写入与窗口接入（本机范围 PASS）

范围：Linux 本机，新 `gui`、旧配置导入与游戏宿主接入。P07 ACCEPTANCE B 的 1280×720/1920×1080/2560×1440 与 100%/150%/200% 矩阵已补，见 P07 报告；08.2/08.3 与 08.1 四格基础链路及补测均已记录。Windows/macOS、OBS 捕获和 Niri 自动浮动规则未在本机实测。

## 08.2 PASS · 旧 v1 导入新配置

工具：`nocturne-gui --import-v1 <modules.json> [--apply]`（默认只预览），状态目录用 `NOCTURNE_GUI_STATE`，写入新位置 `gui.conf`；旧源文件永不修改。工具实现在 `gui/src/import.rs`。

| 旧字段 | 新字段 | 分类 | 规则 |
|---|---|---|---|
| `modules.NameTags.enabled` | `names` | 已迁移 | 布尔原样 |
| `modules.NameTags.values.scale` | `nameScale` | 单位转换 | ×100，限制 50..200，并对齐目标滑条步长 5 |
| `modules.NameTags.bind` | 无 | 明确排除 | 旧模块热键语义不同，仅报告 |
| `modules.NameTags.values.showOwn` | 无 | 明确排除 | 仅报告 |
| 其他 `NameTags`/`values`/`modules`/根字段 | 不写入 | 未知保留 | 仅报告，源文件保持原样 |

六组样本与证据（[`08.2/`](08.2/)）：

1. 正常样本：`normal-preview.txt` 只预览不建目标；`normal-apply.txt` 写入 `names true / nameScale 150`，`normal.conf` 保留其余默认值；`source.sha256` 校验源文件未变。
2. 未知键样本：`unknown-apply.txt` 报告 `extra`、`TargetHud`、`profile`、`rainbow`、`bind`、`showOwn`；`unknown.conf` 不包含未知字段值。
3. 配置损坏：`corrupt.log` 返回 1，不创建目标。
4. 未来版本：旧样本 `version: 2` 在 `future-version.log` 返回 1；目标配置 `nocturne-ui 2` 在 `future-target.log` 返回 1，目标哈希不变（`future-target-check.txt`）。
5. 只读目录：目标目录 `chmod 555` 时 `read-only.log` 返回 1（`Permission denied`），旧目标哈希不变（`read-only-check.txt`）。
6. 重复导入：`normal-repeat.txt` 输出 `no changes`，目标哈希不变（`repeat-check.txt`）。

## 08.3 PASS · 安全退出与写入失败

`gui/src/config.rs` 提供共享 `write_atomic`：写同目录 `.new` 临时文件、`sync_all`、原子 `rename`、同步父目录；失败清理临时文件；`ConfigFile` 与 `UiStore` 共用。新增测试覆盖：

- 写入中断残留半截 `gui.conf.new` 被加载忽略，下一次保存覆盖恢复；
- 临时文件写失败（目录占位/EISDIR）保留旧文件；
- 磁盘满：`/dev/full` 符号链接注入真实 `ENOSPC`（errno 28），旧配置完整保留且临时文件清理；
- 旧 `gui.conf.bak` 存在时不影响当前文件读取；
- 目标损坏/未来版本保持只读并原样保留。

回归证据 [`08.3/`](08.3/)：
- `rust-tests.log`：`cargo test --manifest-path gui/Cargo.toml` 29 passed。
- `panel-config-tests.log`：旧面板 `cargo test` 5 passed（配置解析/P02 反例）。
- `legacy-python-tests.log`：旧迁移工具 6 passed。
- `java-settings-test.log`：`SettingsTest` 通过，覆盖 50 次开关、重复/倒退修订、离世界重入一次、重启恢复（退出停用不覆盖用户意图）。

## 08.1 PASS（本机范围） · 四格基础链路与补测

新 GUI 已接入游戏状态目录（`NOCTURNE_STATE`）：

- `gui/src/bridge.rs`：会话 UUID、修订号、顺序队列、`request` 原子发布、持续读取 `ack` 刷新 `not-ready → applied/failed/unsupported`，不等待外部进程阻塞游戏；单测覆盖重复/旧确认、队列顺序、离线和回执刷新。
- `gui/src/app.rs`：配置变化增量同步 `names`/`nameScale`；状态栏显示宿主回执；每 100ms 主动刷新；覆盖模式 `--overlay` 启动默认隐藏，读取 `hold` 的 `open/closed` 控制显示，失焦关闭并清理临时输入，窗口关闭请求只隐藏覆盖，不退出独立窗口。
- `gui/src/keys.rs`：通过 X11 键位查询（`x11rb`）判断右 Shift 物理按下/释放；因 winit Wayland 不支持 `ViewportCommand::Visible`，`--overlay` 在存在 `DISPLAY` 时自动切到 XWayland 窗口；没有 XWayland 的环境尚未覆盖。

Fatality 实测（隔离 Niri + XWayland，Forge 1.8.9 离线测试存档副本，证据 [`08.1/`](08.1/)）：

- 独立窗口：初始 `names/nameScale` 自动下发并 `ack` 已应用；关闭/开启名字在游戏截图可见变化（`fatality-independent-names-off.png` / `names-on.png`）；字号调到 200 后游戏标签放大，重启 GUI 以新会话重新下发 `nameScale 2 200`（`fatality-independent-scale-200-ui.png` / `-game.png`、`fatality-request.txt`、`fatality-ack.txt`）；右 Shift 按住/松开期间独立窗口始终存在，`hold` 从 `open` 变 `closed`。
- 覆盖窗口：启动时窗口列表只有游戏与独立窗口；按住右 Shift 后 `hold=open` 且覆盖窗口出现（`fatality-overlay-open.png`）；松开后 `hold=closed` 且覆盖窗口消失（`overlay-cycle.log`）；覆盖打开时切回游戏触发失焦，覆盖隐藏且 `hold=closed`；对覆盖发送关闭请求后覆盖消失、独立窗口与覆盖进程仍在。

Dropdown 两格实测（同一隔离桌面，状态 [`08.1/`](08.1/)）：

- 独立窗口：Dropdown 壳层加载并显示 `Saved · applied in game`；点击 `Name tags` 发出 `names 3 false` 并收到已应用回执（`dropdown-request.txt` / `dropdown-ack.txt`）；关闭独立窗口重开后以新会话下发 `nameScale 2 125` 并确认（`dropdown-restart-request.txt` / `dropdown-restart-ack.txt`）。
- 覆盖窗口：启动隐藏；按住右 Shift 显示 `hold=open`、出现 Dropdown 覆盖窗口（`dropdown-overlay-open.png`），松开 `hold=closed` 并隐藏；20 次连续按住/松开统计 `opens=20`、`closes=20`（另计初始 closed），结束窗口数为 2，游戏输入追踪 `clicks=0`、每次 `grabbed=false → grabbed=true` 恢复（`dropdown-overlay-20-cycles.log`、`dropdown-game-input.log`）。
- 聊天：在游戏聊天打开后按住右 Shift，`hold` 保持 `closed`，覆盖未打开（`dropdown-chat-check.log`、`dropdown-chat-shift-no-overlay.png`）。
- 改键：在 Dropdown Input 面板把 `Overlay key` 捕获为 `F9`，落盘 `secondKey F9` 并发布 `overlay-key=F9`；右 Shift 不再打开覆盖，F9 按住显示、松开隐藏，窗口数 2→3→2（`dropdown-rebind-f9.log`、`dropdown-rebind-f9-ui.png`、`dropdown-rebind-f9-overlay.png`）。

透明/浮动与拖动补充（同一隔离桌面，证据 [`08.1/`](08.1/)）：

- 透明覆盖：`--overlay` 跳过窗口底色绘制，覆盖截图显示面板下可见 Minecraft 画面（`dropdown-overlay-floating-transparent.png`、`-scrolled.png`）。通过 Niri `window floating` 将覆盖窗口设为浮动后验证；真正自动浮动仍需用户在合成器配置匹配 app-id `nocturne-gui` 的 open-floating 规则，应用本身不修改合成器配置。
- 浮动覆盖点击：点击覆盖控件期间游戏输入 press 计数 `before=0 / after=0`，未观察到点击穿透（单次探针，非逐次矩阵）。
- 拖动中松键：拖动覆盖面板标题过程中释放绑定键 F9，`hold=closed 1960494583919`，窗口数回落为 1（仅 Minecraft），拖动命令退出 0，随后 `hold` 保持 closed 且 `gui-ui.conf` 保存 `Rendering 325 281`。

### 08.1 补测 · IME 覆盖交互（PASS）

证据 [`08.1/ime-overlay.log`](08.1/ime-overlay.log)、[`ime-overlay-preedit.png`](08.1/ime-overlay-preedit.png)、[`ime-overlay-committed.png`](08.1/ime-overlay-committed.png)、[`ime-state.conf`](08.1/ime-state.conf)。隔离 Niri/XWayland 覆盖窗口，独立 fcitx5 + Rime 会话；点击 `Display name` 输入框后输入 `nihao`，覆盖窗口显示 `ni hao` 预编辑与候选列表；空格提交 `你好`，回车保存到 `gui.conf` 的 `displayName "你好"`。结果：覆盖窗口 IME 组合/提交/落盘 PASS。

### 08.1 补测 · 逐次鼠标点击穿透矩阵（PASS）

证据 [`08.1/click-through-matrix.log`](08.1/click-through-matrix.log)。隔离 Niri 1280×800、Forge 1.8.9 单人世界、`NOCTURNE_TRACE_INPUT=1`；覆盖窗口以 `hold=open` 夹具显示。逐次点击：Name tags 复选框、Solid 复选框、Name size 滑条、Display name 文本框、Restore defaults 按钮、Fullbright 复选框、ESP distance 滑条、Rendering 折叠/展开、Reset UI、Reset Settings、搜索框、空白背景、游戏区域、Rendering 滚动、面板拖动，共 16 项，游戏 `[Nocturne] press` 计数始终 `0`。隐藏覆盖返回游戏并在游戏抓取状态点击后，计数 `0→1`，证明游戏输入路径正常且覆盖控件不穿透。说明：暂停菜单 GUI 点击不经过 Forge `MouseEvent`，因此回游戏内抓取状态后采样。

### 08.1 补测 · 高分辨率/DPI 覆盖窗口（PASS，本机范围）

证据 [`08.1/2560x1440-100-overlay-dropdown.png`](08.1/2560x1440-100-overlay-dropdown.png)、[`2560x1440-150-overlay-dropdown.png`](08.1/2560x1440-150-overlay-dropdown.png)、[`2560x1440-200-overlay-dropdown.png`](08.1/2560x1440-200-overlay-dropdown.png)。在隔离 Niri 2560×1440 输出、Forge 1.8.9 单人世界上验证 Dropdown 覆盖窗口 100%/150%/200% 缩放；150%/200% 以新进程重启动覆盖，面板和文字随逻辑尺寸缩放，窗口覆盖全屏且无控件重叠。独立窗口三分辨率矩阵见 P07 [`accb/`](../P07/accb/)；`WINIT_X11_SCALE_FACTOR` 在 1280×720/1920×1080/2560×1440 三档重测，Dropdown 150%/200% 使用独立空布局避免继承旧坐标。

## 限制与未覆盖

- 本机只验证 Linux Niri/XWayland 窗口化；Windows、macOS、Wayland 原生覆盖可见性（winit 不支持 `ViewportCommand::Visible` 的路径已用 XWayland）、OBS 捕获未测。
- 覆盖窗口自动浮动仍依赖 Niri `open-floating` 规则；本机用 `window floating` 验证透明背景，不修改用户合成器配置。
- P07 中文/英文逐格矩阵未在每个分辨率重切语言；中英双语交互沿用 P05/P06 基线。
