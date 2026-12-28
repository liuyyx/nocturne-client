# Forge 1.8.9 R3 HUD 边界真机汇总（2026-12-28）

## 结论
- `forge/`：Target HUD（准星实体）**FAIL-未验证** — Pig 已召唤且 ESP/标签可见，但 xdotool 相对瞄准未稳定命中实体，未出现 Target HUD 面板；移开准星无 Target/self 面板符合旧 Forge 仅 `target != null` 绘制语义。F9 语言切换**部分 PASS**（ArrayList 中英切换 PASS；Keybinds 标签在 zh 下仍英文；编辑器命令栏中文未测）。日志无 FATAL/Exception/world render unavailable/`frames.jsonl`。`forge/` 保留该失败/未验证现场，不做修改。
- `forge-target/`：Target HUD（准星实体）**PASS** — 精确坐标/角度场景下准星命中 Pig，左上显示 Target HUD（`P` 头像、`Pig`、绿色血条、`10/10`）；转身背对后 Target HUD 消失、无 self 回退面板。日志无 FATAL/Exception/world render unavailable/`frames.jsonl`。

## 证据路径
- `evidence/r3-hud-edge-2026-12-28/forge/`：Target 未验证现场、部分 F9 证据（`summary.md`、截图、日志）。
- `evidence/r3-hud-edge-2026-12-28/forge-target/`：Target HUD PASS 补测（`summary.md`、`target.png`、`away.png`、日志）。
- 本目录此前无集中 summary，本文件为新增汇总，不改动已有日志/截图。

## 未覆盖
- 多实体切换/遮挡/死亡/最大距离边界、Target HUD 血量动态变化动画、名称含空格/CustomName 未测。
- F9 编辑器命令栏中文、Keybinds 标签 zh 本地化未修复/未验证；Target 失败轮仅作为历史现场保留，不冒充 PASS。
