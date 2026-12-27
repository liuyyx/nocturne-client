# P06 · 默认 Fatality

范围：Linux Niri 隔离桌面，Rust/Vulkan 独立窗口，默认空配置启动。证据均为当前构建实机截图。

## 06.1 PASS · 首屏与分类

- 空配置启动默认显示 Fatality；主色 `#151515/#1C1C1C/#FF615A`，平面低反光。
- 顶栏 4 个分类：`Visuals/视觉`、`Modules/模块`、`Input/输入`、`Profile/档案`；左侧快速索引逐项列出当前分类的设置；正文为三列卡片 + 中央预览（窄窗两列滚动）；底部为搜索与状态工具条。[默认](01-default.png)、[Modules](02-modules.png)、[中文](07-zh.png)。
- 分类切换后侧栏索引与正文卡片同步更新：Visuals = Rendering + Appearance（12 项），Modules = HUD + World（12 项），Input = Input + Movement（8 项），Profile = Profile（5 项）。索引点击可定位并高亮对应行；实测点击索引“名称字号”后把 `nameScale` 从 125 调到 140 并落盘。[窄窗](06-narrow.png)。

## 06.2 PASS · 导航与编辑

- 共 37 个可检索测试项，ID 唯一，默认值全部通过类型校验；包含同名 `Name tags`（`names` 与 `worldNames`）以及 `ESP 距离`、`FPS 计数器`、`HUD 颜色`、`语言标签` 等中英混排项。单测 `definitions_are_unique_and_typed`、`valid_change_bumps_revision_and_round_trips` 等 14 项全过。
- 搜索跨分类匹配 id、中英文名称与分组名：输入 `name` 返回 Rendering 的 `Name tags`/`Name size`、World 的重复 `Name tags`、Profile 的 `Display name`，三列与左侧索引同步显示。[搜索结果](03-search.png)。
- 在搜索结果中把 `Frame style` 改为 Gradient 并落盘 `frameStyle 1`；清空搜索后恢复原分类（Modules）且正文/索引同步。[空结果](04-empty-search.png) 显示 `No settings match “namezz”` 与清空提示，× 按钮可清空并恢复分类视图。搜索框与正文使用不同 ScrollArea id，清空后保留原滚动位置；索引选择状态独立于搜索。
- 切换分类再返回内容与索引一致；搜索框聚焦计入文本焦点，`F6` 不切换模块。

## 06.3 PASS · 联动预览

- 预览使用固定样例角色 `PreviewPlayer/样例角色`，标注 `Sample preview · No game connected`；不是真机画面。
- 联动字段：`names` 控制名称显示，`nameScale` 缩放字号（实测 125%→200%），`accent` 同时驱动名字与边框颜色（颜色编辑器改动后预览同步），`frameStyle` solid/gradient/outline，`frameParts` 控制实心/阴影/发光。实测关闭名称 + 200% + Shadow/Glow 后画面同步变化并回读 `nameScale 200 / frameParts 7`。[联动](05-preview-linked.png)。
- `Reset preview/还原预览` 将五项预览相关设置恢复默认并关闭颜色编辑器；实测回读 `names true / nameScale 125 / frameStyle 0 / frameParts 1 / accent #FFFF615A`。
- 底部工具条只保留可执行入口：搜索输入框与清空 × 按钮；其余为快捷键提示与保存状态文本，无空按钮。

## 构建与单测

- `cargo build --manifest-path gui/Cargo.toml` 成功。
- `cargo test --manifest-path gui/Cargo.toml`：14 passed。

## 2026-12-27 当前 `defs.retain` 对账

- 本节仅对账当前源码，不删除历史 06.1/06.2/06.3 记录，也不改变既有 PASS 范围声明。当前 `gui/src/settings.rs` 的 `demo_defs` 共定义 54 项，经 `defs.retain` 保留 31 项：
  - 26 个宿主设置：`names`、`nameScale`、`worldEsp`、`worldTraj`、`worldOre`、`killAura`、`killAuraRange`、`killAuraCps`、`killAuraPlayers`、`killAuraMobs`、`killAuraAnimals`、`killAuraVillagers`、`killAuraEsp`、`scaffold`、`scaffoldDelay`、`stealer`、`stealerEnderChest`、`invManager`、`invManagerDelay`、`hudTarget`、`hudArrayList`、`hudKeybinds`、`hudKeystrokes`、`hudPotions`、`hudNotifications`、`hudInventory`。
  - 5 个界面/预览项：`frameStyle`、`frameParts`、`accent`（仅预览）、`secondKey`（overlay key）、`resetButton`（恢复默认）。
- 历史 P06 中的 `worldNames`、`FPS 计数器`、`HUD 颜色` 已不在当前 `demo_defs` 中；`Display name`（`displayName`）、`ESP 距离`（`espDistance`）、`语言标签`（`langTag`）已被 `defs.retain` 过滤、当前界面不显示。历史分类项数（12/12/8/5）与 37 个可检索项是当时构建快照，当前保留清单以上述 31 项为准；历史截图/搜索/联动预览记录保留。
- 当前被剔除的 23 项：`panelOpacity`、`toggleKey`、`displayName`、`serverOnly`、`tracers`、`tracerWidth`、`glow`、`hideBehindWalls`、`corner`、`background`、`espDistance`、`blockEsp`、`chestEsp`、`fullbright`、`noWeather`、`panicKey`、`searchKey`、`autoSprint`、`airJump`、`speedLimit`、`smartMove`、`langTag`、`showBadge`。
