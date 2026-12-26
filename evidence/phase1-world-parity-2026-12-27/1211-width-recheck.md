# 1.21.1 宽度 parity 复核（2026-12-27，修复后）

- 当前 `1.21.1/probe.jar`（151610B，含修复后的 `WorldBindings` 完整宽度保存）；1.21.1 缓存 + 真实 mapped 基线 + `reference-1.21.1` + `PROBE_QUICKPLAY=1` + 临时 state `/tmp/p14-wfix1211/state`（session `1c0516ac-7e79-4093-b0dd-57e6d414e17b`）；names/worldEsp=true；`/summon minecraft:chicken -2.5 82 7.5 {NoAI:1b}`。
- **PASS**：对同一画面 worldEsp on/off 匹配帧做像素差，测得青色 ESP 框：
  - 修复前（`1211-01-esp-on.png`，parity 首轮）：x=133..141 → **宽 8px**，y=66..88 → 高 22px，宽高比 0.36（半宽缺陷）。
  - 修复后（`1211-fixed-esp-on2.png`）：x=142..160 → **宽 18px**，y=72..102 → **高 30px**，宽高比 0.60，接近鸡碰撞箱 0.4/0.7=0.57 → 已恢复完整宽度，不再半宽。
  - 旧 `WorldOverlay` 基线（`evidence/fabric-world-1.21.2-2026-12-26/01-esp-on.png`）：框宽 24px、高 56px（近距），宽度同样覆盖完整实体。
- names 标签：`Entity` 文本位于框顶上方（行 55..68，框顶 y=72），水平居中正常；关闭 worldEsp 后框消失、标签保留（`1211-fixed-esp-off2.png`）。
- 日志 384 行；无 `world tick unavailable`/`world render unavailable`/`product trajectory read failed`/产品异常栈。
- 1.21.2 本次按任务允许跳过（仅复用上次 parity 结果），未覆盖 1.21.2 修复后宽度复测。

## 证据
`evidence/phase1-world-parity-2026-12-27/`：`1211-width-recheck.md`、`1211-width-recheck.txt`、`1211-fixed-esp-on.png`、`1211-fixed-esp-on2.png`、`1211-fixed-esp-off2.png`、`1211-fixed-launch.log`。
