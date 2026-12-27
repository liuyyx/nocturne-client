# P05 · 公共控件、输入与动效

范围：Linux Niri 隔离桌面中的独立 Rust/Vulkan GUI 窗口，1280×800 输出、窗口约 1000×720 与 820×620 窄窗，默认字体 Noto Sans CJK Regular/Bold，配置目录为独立临时目录。未改写只读总计划。

## 05.1 PASS · 输入

- 焦点、裁剪与滚动：窄窗下主区出现滚动条，长文本在单行框内横向滚动；失焦提交，重获焦点后无残留按键。
- 文本编辑：`Ctrl+A` 覆盖选区输入 `Hero`、`Backspace` 清空、剪贴板粘贴 `夜间 A`、超过 12 字显示 `13/12` 原因且不覆盖已保存值；空值提交被拒绝并保留最后合法值；`Escape` 取消草稿并还原原值。
- `Tab` 从文本框换焦到 `Restore defaults`，按空格执行重置，回读全部恢复默认。
- 滑条拖拽：从滑条拖出控件（330,266 → 520,360）松开后值不变（取消）；拖入控件内松开提交并落盘 `panelOpacity 80`（步长 0.10，显示 `0.80`），重置回 `1.00`。
- 中文输入：XWayland XIM（fcitx5 + Rime）真实组合输入 `nihao`，候选窗选择后空格提交 `你好`，落盘 `displayName "Nocturne你好"`；[预编辑](05.3/composition-nihao.png) / [提交](05.3/composition-committed.png)。文本聚焦时按 `F6` 未切换模块状态（仍为 OFF）。
- Wayland 原生路径单独确认文本框获得焦点后 egui 输出 `ime=true`；隔离桌面的虚拟键盘不会进入 fcitx 的输入法抓取，故本环境组合选词真机证据使用同一安装的 XWayland XIM 通道，不外推到其他平台。

## 05.2 PASS · 控件

全部控件由同一 `SettingDef` 驱动，改变后写盘并冷启动回读。

| 控件 | 实测 |
|---|---|
| 开关 | `names` true→false；`serverOnly` 不可用，点击不改变值并显示“Requires a joined world” |
| 单选 | `frameStyle` Solid→Gradient，值 0→1 |
| 多选 | `frameParts` 1→3，再点恢复；有效位掩码校验 |
| 滑条 | `panelOpacity` 0.00、0.80、1.00；`nameScale` 125%；拖出取消、拖入提交；端点/步长/小数显示由 14 项单测覆盖 |
| 颜色 | 展开 2×2 通道，拖拽 A 通道后落盘 `#5FFF615A`（alpha 0x5F）并即时更新色块；[证据](05.3/color-alpha.png) |
| 按键 | 默认 `toggleKey F8`；`secondKey` 绑定 `F9`；再给 `toggleKey` 按 `F9` 显示与 Overlay key 冲突且不覆盖原值 |
| 文本框 | 默认/修改/粘贴混排/无效长度/空值/取消/冷启动回读均见 05.1 |
| 按钮 | 无重复标签；`Restore defaults` 清空草稿、取消记录并重置全部 11 项配置 |

## 05.3 PASS · 文字与动效

- 中英混排与粗体回退：`夜间 A`、`Nocturne你好`、中文界面 4 个分类与中英标签正常显示，无缺字或截断；[混排窄窗](05.3/mixed-text-narrow.png)。
- 语言切换：`EN`/`中文` 即时切换两套界面，布局不溢出。
- 悬停：自定义复选框、滑条、顶栏按钮与侧栏条目使用 `animate_bool_with_time` 淡入，反向移动自然中断。
- 展开与反向中断：颜色编辑器由 `Anim`（160 ms）驱动高度裁剪；快速双击（间隔 70 ms）在展开中反向收回，终态恢复紧凑且无重叠/残留点击区；[终态](05.3/color-reverse-interrupt.png)。
- 响应式：Fatality 主区宽于 720 逻辑像素显示三列，否则两列并滚动；DarkClient 面板宽 168–220 自适应，不足时换行；[窄窗](05.3/fatality-narrow.png)、[DarkClient 窄窗](05.3/darkclient-narrow.png)。
- 组件层 `gui/` 内无 Minecraft/加载器版本导入，唯一配置源为 `Store`。

## 构建与单测

- `cargo build --manifest-path gui/Cargo.toml` 成功。
- `cargo test --manifest-path gui/Cargo.toml`：14 passed（动画 4、配置 4、设置校验 6）。
- 早期 05.1/05.2 现场图保留；本报告对应的最新构建界面图在 `05.3/`。

## 2026-12-27 当前 `defs.retain` 对账

- 本节仅对账当前源码，不删除历史 05.1/05.2/05.3 记录，也不改变既有 PASS 范围声明。当前 `gui/src/settings.rs` 的 `demo_defs` 共定义 54 项，经 `defs.retain` 保留 31 项：
  - 26 个宿主设置：`names`、`nameScale`、`worldEsp`、`worldTraj`、`worldOre`、`killAura`、`killAuraRange`、`killAuraCps`、`killAuraPlayers`、`killAuraMobs`、`killAuraAnimals`、`killAuraVillagers`、`killAuraEsp`、`scaffold`、`scaffoldDelay`、`stealer`、`stealerEnderChest`、`invManager`、`invManagerDelay`、`hudTarget`、`hudArrayList`、`hudKeybinds`、`hudKeystrokes`、`hudPotions`、`hudNotifications`、`hudInventory`。
  - 5 个界面/预览项：`frameStyle`、`frameParts`、`accent`（仅预览）、`secondKey`（overlay key）、`resetButton`（恢复默认）。
- 历史 P05 中的 `panelOpacity`、`displayName`、`serverOnly`、`toggleKey` 已被 `defs.retain` 过滤、当前界面不显示（`serverOnly` 等定义仍保留但不可见，不是死按钮）；历史控件测试记录保留为历史证据，当前界面保留清单以上述 31 项为准。
- 当前被剔除的 23 项：`panelOpacity`、`toggleKey`、`displayName`、`serverOnly`、`tracers`、`tracerWidth`、`glow`、`hideBehindWalls`、`corner`、`background`、`espDistance`、`blockEsp`、`chestEsp`、`fullbright`、`noWeather`、`panicKey`、`searchKey`、`autoSprint`、`airJump`、`speedLimit`、`smartMove`、`langTag`、`showBadge`。
