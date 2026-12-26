# Fabric 26.3 HUD 修复复测（2026-12-26，追加）

- 新 `probe.jar` 12-26 12:03 构建（65464B，`GuiGraphicsExtractor.fill(x,y,x+w,y+h)` 修复）。
- 启动：`TEST_SAVE=/tmp/p14-263/save PROBE_JAR=.../26.3/probe.jar PROBE_QUICKPLAY=1 NOCTURNE_STATE=/tmp/p14-hud263b/state NOCTURNE_FRAMES=... env -u WAYLAND_DISPLAY probe/fabric/run.sh <cache>/26.3`；Welcome→Continue、升级确认→Yes 入世；`state/request` 写入 names/worldEsp 与 HUD 默认开关。

## 结果
- **HUD 布局：PASS** — `04-hud-fixed.webp`：Target（NocturneTest HP 20/20 ARM/FOOD）左上、Keybinds（Menu RSHIFT / HUD editor F7 / Language F9）左侧、Inventory 9×4 正常大小、Potions（No effects）顶部、Notifications（Name Tags enabled / ESP enabled）居中、ArrayList（Name Tags、ESP）右上、Keystrokes（W/A/S/D/LMB/RMB/Shift/SPC）右下；各面板大小/位置正常、不重叠（仅被原版 tutorial toast 轻微覆盖右上）。
- **names：PASS** — `04` 显示 Right/Left 标签；`05-names-esp-off.webp` 关闭后标签消失、Notifications 显示 disabled、ArrayList 清空。
- **worldEsp**：仍无法与 Host fixture markers（常驻青色框）独立区分；未测 living 实体。
- **FrameLog：PASS** — 2665 行，viewport 416×248，targets Left/Right visible、Hidden false；无崩溃/异常栈，日志仅离线可选资源缺失/401 认证告警。

## 证据
`evidence/fabric-26.3-2026-12-26/04-hud-fixed.webp`、`05-names-esp-off.webp`、`frames-fixed.jsonl`、`launch-fixed.log`、`summary-fixed.md`。
