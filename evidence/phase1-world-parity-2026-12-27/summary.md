# Phase 1 WorldPresenter 重构 Parity 真机验证（2026-12-27）

## 配置
- 1.21.1：`~/.cache/nocturne-fabric-p00/1.21.1` + 真实 mapped 基线（jar 151603B，含 `Host`/`WorldPresenter`/`WorldBindings`/旧 `WorldOverlay` 仍编译）；`TEST_SAVE=reference-1.21.1`、`PROBE_QUICKPLAY=1`、临时 state `/tmp/p14-par1211/state`（session `6bd8e29d-907f-4d0c-a9ca-52f43956fd1c`，`NOCTURNE_FRAMES` 未设）；Welcome→Continue 后入世 `(0.5,77,2.5)`。
- 1.21.2：`~/.cache/nocturne-fabric-p00/1.21.2` + `/tmp/nocturne-1212-mapped`（jar 151602B，adapter 复用 1.21.1 源码）；同 `reference-1.21.1` 自动升级副本、`PROBE_QUICKPLAY=1`、临时 state `/tmp/p14-par1212/state`（session `30d26f1c-88c5-4cef-84b4-444f7b911235`，`NOCTURNE_FRAMES` 未设）；Continue 后直接入世 `(-4.5,75,7.5)`。
- 两版本均写 `state/runtime`（同 session UUID），request 关闭 HUD 7 组件与功能模块，置 `names=true`、`worldEsp=true`。场景：`/fill` 清空、tp 面向 +z、`/summon minecraft:chicken ... {NoAI:1b}`。

## 结果：两版本均 PASS（parity 一致）
- **names/worldEsp（PASS）**：1.21.1 `1211-01-esp-on.png`、1.21.2 `1212-01-esp-on.png` 鸡均显示青色 `Entity` 名牌 + 青色细框；关闭 `worldEsp`/`names` 后 `*-02-esp-off.png` 框与标签均消失；恢复 `names` 后 `*-03-names-off.png` 标签重现、框不出现。
- **worldOre（PASS）**：
  - 1.21.1：`/setblock 0 78 6 minecraft:diamond_ore` → `ores filter=all marks=1 [0,78,6=diamond]`，`1211-04-ore-on.png` 显示 `Diamond Ore` 标签与橙/青框；改 stone → `marks=0`（`1211-05-ore-cleared.png`）；关闭 → `world feature ore=false cleared`。
  - 1.21.2：`/setblock -5 76 11 minecraft:diamond_ore` → `marks=1 [-5,76,11=diamond]`，`1212-04-ore-on.png` 显示 `Diamond Ore` 标签与框；stone → `marks=0`（`1212-05-ore-cleared.png`）；关闭 → `cleared`。
- **worldTraj（PASS）**：
  - 1.21.1：give 雪球选槽 1 → `traj preview kind=SNOWBALL axis=z ticks=0 x=0.5000 y=78.2595 z=3.9772`，`1211-06-traj-on.png` 有青色终点框；切槽 2 → `cleared (no throwable held)`，`1211-07-traj-cleared.png` 无框。
  - 1.21.2：`traj preview kind=SNOWBALL axis=z ticks=0 x=-4.5000 y=76.2595 z=8.9772`，`1212-06-traj-on.png` 有终点框；切槽 2 → `cleared (no throwable held)`，`1212-07-traj-cleared.png` 无框。
- **ack/runtime token**：两版本初始 `ack` 第二行均 `active`（1.21.1 `active 77192157625696`、1.21.2 `active 77398068222313`）；traj 切空槽后均变为 `idle`（1.21.1 `idle 77297673028498`、1.21.2 `idle 77508864983590`），与旧世界层行为一致。
- **默认不写 FrameLog**：未设 `NOCTURNE_FRAMES` 时，两版本工作目录（1.21.1 `/tmp/tmp.sHyTnyNPUL`、1.21.2 `/tmp/tmp.IM912hIEcu`）均无 `frames.jsonl`。
- 日志：1.21.1 390 行、1.21.2 386 行；无 `world tick unavailable`/`world render unavailable`/`product trajectory read failed`/产品异常栈；告警为离线认证/可选资源/Narrator 缺失。

## 差异/未覆盖
- 差异仅玩家坐标/目标坐标（来自存档副本与场景搭建）与 1.21.2 入世瞬间默认 HUD 可见（request 后关闭），功能输出一致。
- 未覆盖：多步飞行轨迹（雪球立即命中，ticks=0）；矿石遮挡/隐藏；自然生成实体；ESP 遮挡模式；1.21.2 KillAura/Scaffold/Stealer/InvManager；原生新建世界。

## 证据
`evidence/phase1-world-parity-2026-12-27/`：`summary.md`、`1211-01..07*.png`、`1212-01..07*.png`、`1211-ore-log.txt`、`1211-traj-log.txt`、`1212-ore-log.txt`、`1212-traj-log.txt`、`1211-launch.log`、`1212-launch.log`、`1211-state-info.txt`、`1212-state-info.txt`。
