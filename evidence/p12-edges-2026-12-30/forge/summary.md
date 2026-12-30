# P12.3 剩余边界真机 - Forge 1.8.9（2026-12-30）

## 结论
- 1) InvManager 手动介入后立即禁用：**PASS**（手动布局保留、日志 `invmanager enabled=false` + `stop reason=disabled`、旧计划无后续 move/confirm-mismatch）。

## 环境
- 严格仅隔离桌面 `mcp-niri_cua_isolated`；清理残留；不提交；未设 FRAMES/FIXTURE/STEALER/GUI overlay。
- 构建：`/tmp/nocturne-r4-fix/forge189-probe.jar` → `/tmp/p12-edges-forge/game/mods/nocturne-probe.jar`，**442660 B**，sha256 `41d4a5de02b98fa13252b3f926c4772f88103f9f94b76dacb49cf34fa7b51ae1`（核实匹配）。
- 独立 game/state/存档副本；`probe/forge189/run.sh --product` + `NOCTURNE_SOFTWARE_GL=1`。进入世界后补铺 y=100 石平台 (`(-27/-26,100,282/283)`)，tp `(-26.5,101,282.5)` yaw0、resistance。

## 1. InvManager 手动介入后立即禁用（Forge 1.8.9）
- 布局：slot0 dirt×5；slot9 dirt×10；slot10 diamond×5；slot11 dirt×10；slot12 stone×3（`00-inv-layout.png`）；`invManagerDelay=500`、`invManager=false` 先开背包截图确认，再 `invManager=true`、按 E 重新打开。
- 时序/操作：轮询日志约 **512.3ms** 后见 `invmanager plan moves=3 clicks=7 invCount=33`；检测到后立即 desk-input 点击 `(604,443)`=slot9（拾起 dirt10×10）→ `(859,443)`=slot13 空槽（放下），同时在 plan 后约 **51ms** 写入 `invManager=false` 请求。
- 截图：`00-inv-layout.png`（移动前 `[dirt10, diamond5, dirt10, stone3, 空]`）→ `01-after-manual-disabled.png`/`02-after-wait.png`（slot9 空、slot13 dirt10×10、其余不变；等待后仍保持）。
- 关键日志（`forge-client.log` 20:28:26–27）：
  - `invmanager menu open invCount=33`；`before slot=0 dirt5 / slot=9 dirt10 / slot=10 diamond5 / slot=11 dirt10 / slot=12 stone3`
  - `invmanager plan moves=3 clicks=7 invCount=33`
  - `invmanager enabled=false`
  - `invmanager stop reason=disabled`
  - 之后无 `move index`/`sorted`/`clean`/`confirm-mismatch`/`write_rejected`；`confirm-mismatch` 总计数 0。

## 状态/清理/异常
- 最终状态：`invManager=false`、`scaffold=false`、`killAura=false`、`killAuraVillagers=false`、`names=false`、`worldEsp=false`、`stealer=false`；`request`/`ack`/`runtime`/`latency.jsonl`/`launch.json`/`forge-client.log` 已保存。
- `FATAL` 0、`Exception` 0、`world render unavailable` 0、无 `frames.jsonl`；无产品异常。
- 游戏与隔离桌面已停止，无残留；未提交。

## 未覆盖/说明
- 仅覆盖“plan 后立即手动移动→立即禁用”的单次时序；未测手动移动后执行 move 中途禁用、多物品冲突或重复禁用/重开。
- Scaffold delay=6 与 WanderingTrader 分类在 Fabric 1.21.1 侧执行，未在 Forge 1.8.9 重复。

## 证据
`evidence/p12-edges-2026-12-30/forge/`：
`summary.md`、`forge-client.log`、`launch.json`、`request`、`ack`、`runtime`、`latency.jsonl`、`00-inv-layout.png`、`01-after-manual-disabled.png`、`02-after-wait.png`。
