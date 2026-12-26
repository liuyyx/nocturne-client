# Fabric 26.3 HUD + names/worldEsp 真机验证（2026-12-26）

## 启动
- `probe.jar` 12-26 11:59 构建（65455B，含 `HudOverlay`/`WorldOverlay`）；缓存 `~/.cache/nocturne-fabric-p00/26.3`。
- 命令：`TEST_SAVE=/tmp/p14-263/save PROBE_JAR=.../26.3/probe.jar PROBE_QUICKPLAY=1 NOCTURNE_STATE=/tmp/p14-hud263/state NOCTURNE_FRAMES=... env -u WAYLAND_DISPLAY probe/fabric/run.sh <cache>/26.3`；Welcome→Continue、存档升级确认→Yes 后入世。
- 场景：P00 盔甲架（Left/Right/Hidden），第一人称静止，viewport 416×248；`Settings` 不读 gui.conf，通过 `state/request` 写入 names/worldEsp 与 HUD 开关。

## 结果
- **HUD 组件：FAIL（布局/坐标缩放错误）** — `01-hud-names-esp-on.webp`：面板在 26.3 下被放大并相互重叠（Inventory 巨大占左半屏、Notifications/Potions 覆盖中央、Keystrokes 仅右下部分可见、Target/ArrayList/Keybinds 被遮挡不可读）；疑似 `GuiGraphicsExtractor` 绘制坐标空间与 `context.guiWidth()/guiHeight()`（416×248）不一致，需适配层修正。能确认渲染的内容：Notifications（Name Tags enabled / ESP enabled）、Potions（No effects）、Keystrokes（部分）、Inventory 网格；Target/ArrayList/Keybinds 无法判读。
- **names：PASS** — `02-names-esp-only.webp`（关闭 HUD 面板后）显示 `Right`/`Left` 名称标签；`03-names-esp-off.webp` 关闭 names/worldEsp 后名称标签消失。
- **worldEsp：无法独立判定** — 02/03 中盔甲架周围的青色框为 Host fixture markers（P00 常驻），与 WorldOverlay ESP 重叠，无法区分 ESP 是否单独绘制；未生成可见 living 实体。
- **FrameLog**：PASS，`frames.jsonl` 4138 行，viewport 416×248，targets 为 Left/Right（visible=true）、Hidden（false）。
- 无崩溃/异常栈；日志仅离线可选资源缺失 `NoSuchFileException` 与 401 认证错误。

## 证据
`evidence/fabric-26.3-2026-12-26/`：`summary.md`、`01-hud-names-esp-on.webp`、`02-names-esp-only.webp`、`03-names-esp-off.webp`、`frames.jsonl`、`launch.log`。
