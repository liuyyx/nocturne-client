# R3 World 最终回归 3（强制重建）— Fabric 1.21.1（2026-12-27）

## 结论
- **强制重建 probe.jar：PASS** — `bash probe/fabric/build.sh ~/.cache/nocturne-fabric-p00/1.21.1 /tmp/tmp.OgZdI8kNfq` rc=0（`fabric-build.log`），产物 **259710 B**，2026-12-27 22:48:48，sha256 `15f60b12d26ad5b78aacdec7e4eb562d7549535c0a7be0b94432477752e8b846`；`unzip -l` 含 `WorldPresenter.class`、`WorldCapabilities$ScanOrigin.class`、`WorldCapabilities$TickDriver.class`。
- **traj 关闭文案：PASS** — 仅一条旧 Fabric 文案 `traj preview cleared (disabled)`。
- **ore/traj smoke：PASS** — `world feature ore=true`、`ores filter=all marks=1 [5,102,0=diamond]`、`ore=false cleared` 单行；`traj preview kind=SNOWBALL axis=y ticks=32 ...`；无新首次日志/异常/双 runtime；ack `names 6 true | active`。
- 无 `frames.jsonl`、`FATAL` 0、`world render unavailable` 0、`world tick unavailable` 0；Exception 18 为既有离线认证/publickeys、缺失 assets、Narrator 等启动告警。

## 环境/命令
- 严格仅隔离桌面 `mcp-niri_cua_isolated`（先 stop 清理残留；未提交/未改源码；无 GUI overlay；`desktop keep`）；未设 FRAMES/FIXTURE/WORLD_ALIGN。
- 启动：`NOCTURNE_STATE=/tmp/r3f3/1211/state TEST_SAVE=/tmp/r3f3/1211/save PROBE_JAR=<重建后 cache>/probe.jar PROBE_QUICKPLAY=1 bash probe/fabric/run.sh <cache>/1.21.1`；Welcome→Continue 入世；场景 `/fill 5 100 -3 8 100 4 stone`、`/tp @s 6.5 101 -1.5 0 0`、`/setblock 5 102 0 diamond_ore`；会话 `88888888-9999-aaaa-bbbb-cccccccccccc`（手工写 `state/runtime` marker 采样 ack）。

## 关键日志/截图
- ore：`worldOre=true`（ack `worldOre 2 true`）→ `world feature ore=true`、`ores filter=all marks=1 [5,102,0=diamond]`（`01-ore-on.png`）；`worldOre=false`（ack 3 false）→ 单行 `world feature ore=false cleared`。
- traj：`/give @s minecraft:snowball 16`+槽 1、`/tp @s 6.5 101 -1.5 25 20`；`worldTraj=true`（ack 4 true）→ `traj preview kind=SNOWBALL axis=y ticks=32 x=-10.2135 y=74.0000 z=34.3423`（`02-traj-preview.png`）；`worldTraj=false`（ack 5 false）→ **仅一条** `traj preview cleared (disabled)`（`03-traj-off.png`）。
- 写 runtime marker 后 `names=true`（ack `names 6 true | active`），runtime 同会话；`request`/`ack`/`runtime`/`latency.jsonl`/`hello`/`launch.log`/`fabric-build.log`/`launch.json` 已保存。
- 游戏关闭、隔离桌面已停止（`state: stopped`），无残留进程。

## 未覆盖
- Fabric 侧未实际投掷雪球/straj；未测 names/ESP 截图（本轮任务聚焦 ore/traj smoke）；未测多实体/长时稳定性/align/fixture。

## 证据
`evidence/r3-world-final3-2026-12-27/1211/`：
`summary.md`、`launch.log`、`fabric-build.log`、`launch.json`、`01-ore-on.png`、`02-traj-preview.png`、`03-traj-off.png`、`request`、`ack`、`runtime`、`latency.jsonl`、`hello`。
