# P12.3 剩余真机补测 - Forge 1.8.9（2026-12-31）

## 结论
- 1) 自然实体 names/ESP/遮挡：**PASS**（多实体标签/ESP；石墙只挡 Pig，Pig 标签/框消失、Zombie 保留；拆墙恢复；关闭清除）。
- 2) 弓箭消耗与轨迹：**PASS（preview + 发射消耗；无显式 `traj cleared` 日志，轨迹转为 `traj start`）**。

## 环境/构建
- 严格仅隔离桌面 `mcp-niri_cua_isolated`；清理残留；不提交；无 FRAMES/FIXTURE/GUI。
- 昨日 `/tmp/nocturne-r4-fix/forge189-probe.jar` 已不存在；用当前源码 `NOCTURNE_BUILD_ONLY=1 bash probe/forge189/run.sh --product` 重建到 `/tmp/p12-rem-forge/game/mods/nocturne-probe.jar`，**442660 B**，sha256 `cd4975a8cce326a127aeac0b28b61ed62e6c0132367667b74892838e5ab878eb`。
- 独立 game/state/存档副本（`~/.minecraft/saves/新的世界` 复制为 Reference）；`probe/forge189/run.sh --product` + `NOCTURNE_SOFTWARE_GL=1`；进入世界后建 y=150 高空平台，tp `(0.5,151,0.5) yaw0 pitch10`、survival+resistance。

## 1. 自然实体 names/ESP/遮挡（最终有效场景 y=150）
- 平台：地板 `(-1..1,150,0..1)`，Pig 支撑 `(-2,150,3)`，Zombie 支撑 `(1,150,4)`；`/summon Pig -1.5 151 3.5`、`/summon Zombie 1.5 151 4.5`；`names=true`、`worldEsp=true`。
- 日志：`[Nocturne] world feature names=true`、`[Nocturne] world feature esp=true`（19:08:34）；关闭 `names=false`/`esp=false`（19:08:44–45）。
- 可见（`01e-visible.png`）：右侧 Pig 显示单个 `Pig` 标签 + 青色 ESP 框；左侧 Zombie（白天燃烧）显示单个 `Zombie` 标签 + ESP 框；无错误/重复。
- 遮挡：在 `(-1,151..153,2)` 放 3 格 stone 墙（`Block placed`）→ `02e-occluded.png`：石墙只遮挡 Pig，Pig 标签/ESP 框消失，Zombie 标签/ESP 框保留；`/setblock ... air` 拆墙 → `03e-restored.png`：Pig 标签/框恢复。
- 关闭：`04e-off.png` 无标签/框；随后 `/kill @e[type=Pig]`/`Zombie` 清理。
- 说明：y=120 旧平台/NoAI 的前几次尝试（`01`–`04d`）受水面/实体移动/NoAI 渲染影响未作为结论；以 y=150 的 `01e`–`04e` 为准。

## 2. 弓箭消耗与轨迹（同会话）
- 准备：creative `/setblock 0 151 8 stone`、`0 152 8 stone`（前方 z=8 目标墙）；`/clear nocturnetest`；`/give nocturnetest bow 1`、`/give nocturnetest arrow 5`（聊天确认）；tp `(0.5,151,0.5) 0 0`，survival+resistance；按 `1` 选弓槽；`worldTraj=true`。
- Preview（`05-bow-preview.png`）：日志 `[Nocturne] traj preview kind=ARROW axis=Z ticks=2 x=0.5000 y=152.4182 z=8.0000`；画面显示拉弓与目标处轨迹终点框；HUD inventory 箭数 **5**。
- 发射：xdotool 物理右键 `mousedown 3` 保持 **1.25s** → `mouseup 3`；`06-after-fire.png` 显示箭已射出、热键栏箭数 **5→4**（消耗 1）；日志：
  - `[Nocturne] straj start id=1 kind=ARROW x=0.3475 y=152.5238 z=3.4932`
  - `[Nocturne] traj start id=1 kind=ARROW x=0.3513 y=152.5038 z=6.4619 mx=0.0074 my=-0.0463 mz=2.9632`
  - 发射后 1.6s 内未出现显式 `traj cleared` 日志；轨迹由 preview 更新为追踪中的 `traj start id=1`（箭仍在世界中），无异常。
- 日志：无 confirm-mismatch/write_rejected/fault；`FATAL` 0、`Exception` 0、`world render unavailable` 0、无 `frames.jsonl`。

## 清理/未覆盖
- `forge-client.log`/`game.log`/`request`/`ack`/`runtime`/`latency.jsonl`/`launch.json` 及 `01e`–`06` 等截图已保存；游戏与隔离桌面已停止，无残留；未提交。
- 未覆盖：Zombie 白天燃烧（遮挡/标签判断不受影响）；未等待箭落地后 `traj cleared`；未测长距离/多步弧形轨迹（目标墙 z=8，preview ticks=2）；未用命令计数箭数（截图热键栏 5→4）；未测 Forge GUI overlay/FRAMES。

## 证据
`evidence/p12-remaining-2026-12-31/forge/`：
`summary.md`、`forge-client.log`、`game.log`、`request`、`ack`、`runtime`、`latency.jsonl`、`launch.json`、`01e-visible.png`、`02e-occluded.png`、`03e-restored.png`、`04e-off.png`、`05-bow-preview.png`、`06-after-fire.png`（`01`–`04d` 为早期诊断截图）。
