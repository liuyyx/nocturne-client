# Forge 1.8.9 Scaffold 黑名单 registry ID 修复最终复测（2026-12-28）

## 结论：PASS
- 新 jar：`/tmp/nocturne-r3-scaffold4/forge-game/mods/nocturne-probe.jar`，**341175 B**，2026-12-28 23:14:53，sha256 `b0d4bffc0e7651328c19be48180d28bb2aad917f2cbffd71ed15cbccb2905185`；环境 `NOCTURNE_SCAFFOLD_DEBUG=1`（仅抓调试行）；无 FRAMES/FIXTURE；临时 state/game `/tmp/r3scaffold4/forge`（存档副本 `新的世界`）。
- **跳过 glass_pane：PASS（debug 证实 raw/norm）**
  - `scaffold slot debug index=0 raw=tile.thinGlass norm=glass_pane block=net.minecraft.block.BlockPane`
  - `scaffold slot debug index=1 raw=tile.stone norm=stone block=net.minecraft.block.BlockStone`
  - `scaffold enabled=true`、`scaffold state=active`
  - `scaffold place x=-1 y=100 z=0 slot=1 before=5 after=4 ok=true placed=1`（选 **slot=1 stone**，slot=0 未选中/未消耗）
  - `scaffold target support=0,100,0 targetAir=true supportSolid=true slot=1 state=active`
  - `/testforblock -1 100 0 stone` → `Successfully found the block at -1,100,0.`（stone 非 glass_pane，`01-skip-glass.png`）；ack `scaffold 33 true | active`。
  - 说明：`NOCTURNE_SCAFFOLD_DEBUG=1` 下每 tick 都输出 slot 扫描 debug 行（大量重复 debug 属预期调试输出；无重复 `scaffold place`）。
- **仅黑名单物品：PASS（no_material/不放置）**
  - 关闭后清空背包，仅给 `glass_pane 5`（slot0），切 yaw180（目标 `0,100,-1` 空），启用：debug 仅 `index=0 raw=tile.thinGlass norm=glass_pane block=net.minecraft.block.BlockPane`；日志 `scaffold enabled=true`、`state=active`、`scaffold state=no_material`；**无 `scaffold place`**；`/testforblock 0 100 -1 air` → `Successfully found the block at 0,100,-1.`（未放置，`02-no-material.png`）；ack `scaffold 35 true | no-material`。
- **关闭/槽位/日志**：`scaffold=false`（ack `scaffold 36 false`）→ `scaffold enabled=false`、`state=disabled`（`03-disabled.png` 热键栏高亮恢复 slot3）；全部日志来自 `ScaffoldBindings:info/slot`，无旧路径 `ScaffoldOverlay:place`/双写；`FATAL` 0、`Exception` 0、`world render unavailable` 0、无 `frames.jsonl`。

## 环境/场景
- 严格仅隔离桌面 `mcp-niri_cua_isolated`（先 stop 清理；未提交/未改源码）；平台 `(0,100,0/1/2)`、`(1,100,0/1/2)` stone，玩家 `(0.5,101,0.5)` yaw90（后 yaw180）；`/gamemode 0`、`/difficulty 0`；入世后杀 GUI，state/request 串行；`scaffoldDelay=6`、其他模块关闭。
- 游戏/GUI 已关闭、隔离桌面已停止（`state: stopped`），无残留进程。

## 证据
`evidence/r3-scaffold-2026-12-28/forge-fix3/`：
`summary.md`、`forge-client.log`、`game.log`、`gui.log`、`ack`、`request`、`runtime`、`latency.jsonl`、`overlay-key`、`launch.json`、`01-skip-glass.png`、`02-no-material.png`、`03-disabled.png`。

## 未覆盖
- 未测其他黑名单项（iron_bars/chest 等）；未测关闭 debug 环境后的最终发布 jar（本轮按任务使用含调试行的新 jar；正式构建需移除/关闭 debug 输出后由 CI 验证）。
- 未重复 yaw90/yaw180 stone 多向放置/延迟精确 ms（前序 `forge/` 已覆）。
