# Fabric 1.21.11 names/worldEsp 真机验证（2026-12-26）

## 启动与配置
- 新 `probe.jar` 12-26 11:53 构建（65160B，含 `WorldOverlay.class`），缓存 `~/.cache/nocturne-fabric-p00/1.21.11`。
- 命令：`TEST_SAVE=.../reference-p00-20261219 PROBE_JAR=.../1.21.11/probe.jar PROBE_QUICKPLAY=1 NOCTURNE_STATE=/tmp/p14-world12111/state NOCTURNE_FRAMES=... probe/fabric/run.sh <cache>/1.21.11`（Welcome → Continue 后 quickplay 入世）。
- `Settings` 不直接读取 `gui.conf`；按之前 HUD 测试方式向 `$NOCTURNE_STATE/request` 写入意图（`names`、`worldEsp`）由 Settings 同步线程应用并更新 runtime/ack。
- 场景：reference P00 盔甲架（Right/Left/Hidden），相机 `[0.5, ~5.62, 0.5, yaw 0, pitch 0]`，FIRST_PERSON，viewport 416×248。

## 结果
- **names + worldEsp 开启**：`01-names-esp-on.webp`、`03-pig-names-esp.webp`：可见 fixture 盔甲架显示名称标签 `Right`、`Left` 与 ESP 框（青绿色矩形）；Hidden 因被遮挡不绘制。**PASS**。
- **关闭 names/worldEsp**（request 写入 false）：`02-names-esp-off.webp`：`Right`/`Left` 名称标签消失，通知显示 “Name Tags disabled / ESP disabled”；无名称/框绘制。**PASS**。
- 通知面板同时验证（Name Tags enabled / ESP enabled / disabled）。
- **living 实体**：`/summon pig` 命令执行成功（聊天 “Summoned new Pig”），但猪生成在玩家位置/当前视角未看到，且虚拟键盘长命令丢字，未获得 living 实体名称/框的可见截图（代码 `living = entity instanceof class_1309` 已编译，未真机确认）。**未覆盖**。
- **FrameLog**：`frames.jsonl` 6619 行，字段完整，targets 仍为 3 个 fixture（Left/Right/Hidden，visible 状态正常）；markers 未受影响。
- 无崩溃/异常栈；日志仅离线可选资源缺失 `NoSuchFileException`、Narrator/认证/网络告警。

## 证据
`evidence/fabric-world-1.21.11-2026-12-26/`：`summary.md`、`01-names-esp-on.webp`、`02-names-esp-off.webp`、`03-pig-names-esp.webp`、`04-zoom-overlay.webp`、`05-pig-lookdown.webp`、`frames.jsonl`、`launch.log`。
