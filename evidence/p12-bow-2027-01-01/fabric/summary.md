# P12.3 Fabric 1.21.1 拉弓发射/消耗/轨迹清除验证（2027-01-01，HEAD c6e4539b）

## 结论:FAIL（发射/消耗 5→4 与初始 preview 正常，但发射后轨迹预览未清除，终点框残留）
- 箭正常发射、箭数 5→4；但等待 5s/8s 无 `traj preview cleared (projectile ended)`，目标墙中心青色终点框持续存在（像素 62–66）；只有清除弓槽后才出现 `traj preview cleared (no throwable held)`。按任务“轨迹预览清除、终点框消失”标准 FAIL。

## 环境/构建
- 严格仅隔离桌面 `mcp-niri_cua_isolated`；清理残留；不提交；无 FRAMES/FIXTURE/GUI。
- 仓库 HEAD `c6e4539b`（工作树干净）；缓存旧 probe.jar（296250B/12-30）不含最新修复，使用 `probe/fabric/build.sh` 从当前源码构建最新 jar 到 `/tmp/p12-bow-fabric-cache/1.21.1/probe.jar` → `/tmp/p12-bow-fabric/probe.jar`，**301663 B**，sha256 `b7507292a672f9a4b0146cd002aeb6f65554983e70611e715dc002cb4a5ed7c6`（含 `nocturne/Host.class`、`WorldPresenter.class`、`fabric.mod.json`；未改仓库/cache 原文件）。
- 独立 save（`reference-1.21.1` 副本）+ 临时 state；`probe/fabric/run.sh ~/.cache/nocturne-fabric-p00/1.21.1` + `PROBE_JAR=/tmp/p12-bow-fabric/probe.jar` + `PROBE_QUICKPLAY=1`；进入世界建 y=120 平台、目标墙 `(0,121/122,8)` stone；tp `(0.5,121,0.5)` yaw0；survival（未给 Resistance）；`worldTraj=true`，其他模块 false。

## 操作/日志/截图
- `/clear @s`；`/give @s minecraft:bow 1`、`/give @s minecraft:arrow 5`；按 `1` 选弓槽。
- 拉弓：xdotool 右键 `mousedown 3` 保持 0.6s 截图 `01-draw-preview.png`：弓拉弓、箭数 5、目标墙中心青色终点框（青色像素 66）；日志：
  - `[09:02:05] [Nocturne] traj preview kind=ARROW axis=z ticks=2 x=0.5000 y=122.4182 z=8.0000`
- 保持至约 1.3s 后 `mouseup 3` 发射：
  - **无 `traj preview cleared (projectile ended)` 日志**（`launch.log` 全部 traj 日志仅 09:02:05 preview、09:02:15 `cleared (no throwable held)`、09:02:16 preview）
  - `02-after-1s.png`/`03-after-2s.png`/`04-after-5s.png`/`07-after-8s.png`：箭数 **5→4**（已发射消耗）；目标墙中心青色终点框**仍存在**（青色像素 62）；预览未因弹射物结束而清除；直至无箭测试 `/clear @s` 移除弓后 09:02:15 才出现 `cleared (no throwable held)`。
- 无箭补测：`/clear @s`、`/give @s minecraft:bow 1`（无 arrow）；按住右键 1.3s 松开（`05-no-arrow-draw.png`/`06-no-arrow-after.png`）：未发射/无箭消耗；但**仍显示 `traj preview kind=ARROW ...`（09:02:16，青色 62）**，无 projectile ended 清除。
- 异常：`FATAL` 0、`Exception` 18（离线 auth/缺 assets 环境告警）、`world render unavailable` 0、无 `frames.jsonl`；无 confirm-mismatch/write_rejected/fault。

## 未覆盖/清理
- 未用命令直接计数箭数（截图 5→4）；未测雪球/末影珍珠/其他弹射物；未定位 Fabric 1.21.1 为何无 `projectile ended` 清除（共享 WorldPresenter 修复可能未覆盖该 Host 的弹射物追踪/清理接线，仅记录现象）；无箭预览仍显示未判定是否为预期；未测多人/其他药水。
- `launch.log`/`launch.json`/`request`/`ack`/`runtime`/`latency.jsonl` 及 `01`–`07` 截图已保存；游戏与隔离桌面已停止，无残留；未提交。

## 证据
`evidence/p12-bow-2027-01-01/fabric/`：
`summary.md`、`launch.log`、`launch.json`、`request`、`ack`、`runtime`、`latency.jsonl`、`01-draw-preview.png`、`02-after-1s.png`、`03-after-2s.png`、`04-after-5s.png`、`05-no-arrow-draw.png`、`06-no-arrow-after.png`、`07-after-8s.png`。
