# Fabric 1.21.1 弓箭弹射物清除复测 3（2027-01-01，HEAD c6e4539b + inGround GroundProbe 修复）

## 结论：PASS
- 近墙 z=8 满蓄力发射箭：箭数 5→4，插墙后 **约 1s** 出现 `traj preview cleared (projectile ended)`（09:53:32），0.6s/3.0s 截图终点青框消失（墙区青色像素 77 → **0**），无残留。
- 雪球回归：预览 `kind=SNOWBALL axis=z ticks=5 z=8.0000`（青像素 107）→ 投掷后约 1s 日志 `cleared (projectile ended)`（09:54:07），0.5s/2.0s 青像素 **0**。
- 无箭拉弓不发射不消耗（复测通过）；仍显示持弓预览（与既有行为一致）。

## 构建/环境
- 当前工作树重建到临时缓存：`/tmp/bow3-cache/1.21.1/probe.jar`，**307431 B**，sha256 `cee011cc4c245a015c0b5d89c269a02809394907fc2b6eda825108d4c8927c83`。
  - `unzip -Z1` 确认含 `nocturne/ProjectileLifecycle.class`、`nocturne/ProjectileLifecycle$GroundProbe.class`、`ProjectileLifecycle$Sample.class`、`nocturne/WorldBindings.class`。
  - 源码 `WorldBindings`：`ARROW_IN_GROUND = new ProjectileLifecycle.GroundProbe(class_1665.class, "field_7588", null)`。
- 严格仅隔离桌面；先清理残留；临时 gameDir `/tmp/bow-rerun3/work`（复制 `New World` 存档）+ 空临时 state `/tmp/bow-rerun3/state`；无 FRAMES/FIXTURE/legacy flags；Java 21 KnotClient；`launch.log`。
- 进入世界后原版聊天命令成功：`/clear NocturneTest`、`/fill -3 150 -3 3 150 3 stone`（49 格平台）、`/fill -3 151 8 3 154 8 stone`（近墙 z=8，28 格）、`/tp NocturneTest 0.5 151 0.5 0 0`、`/give NocturneTest bow 1`、`/give NocturneTest arrow 5`；选槽 1。
- state `request = 1 82b2c3d4-1111-2222-3333-444455556666 worldTraj 10 true`（无换行），ack `worldTraj 10 true`；预览日志 09:53:28 `traj preview kind=ARROW axis=z ticks=2 x=0.5000 y=152.4182 z=8.0000`。

## 实测结果
1. **近墙箭（z=8，满蓄力）**：
   - xdotool 右键 `mousedown` 1.3s → `mouseup`：`01-near-draw.png` 箭数 5、终点青框可见（墙区青像素 77）；
   - `mouseup` 后 0.6s `02-near-after-06s.png`、3.0s `03-near-after-30s.png`：箭数 **5→4**、青像素 **0**，准星/墙面无终点框残留（可见箭矢插在墙上，但预览已清除）；
   - 日志 09:53:32 `[Nocturne] traj preview cleared (projectile ended)`（发射后约 1s）。
2. **雪球回归**：
   - 说明：首次尝试误按槽 2（该槽为 Arrow×4，因 `projectileClearedKind` 仍为 ARROW 未重开预览；`04`–`07` 为排除的误选槽截图）。
   - 重新 `/give NocturneTest snowball 3`（弓在槽1、雪球进入槽2），按 2 选雪球：09:54:06 日志 `traj preview kind=SNOWBALL axis=z ticks=5 x=0.5000 y=152.2077 z=8.0000`，`10-snowball2-preview.png` 青像素 107；
   - 右键投掷：09:54:07 日志 `traj preview cleared (projectile ended)`；`11-snowball2-after-05s.png`/`12-snowball2-after-20s.png` 墙区青像素 **0**，终点框消失、无残留。
3. **无箭拉弓**：
   - `/clear NocturneTest`（09:53:50 Removed 8 item(s)：弓+箭4+雪球3）；09:53:51 `/give NocturneTest bow 1`；09:53:52 日志 `traj preview kind=ARROW axis=z ticks=2 ...`（无箭仍显示预览）；
   - 按住右键 1.3s 拉弓（`08-noarrow-draw.png` 弓拉满、快捷栏无箭）→ 松开（`09-noarrow-after.png`）：未发射、无消耗、无 `projectile ended` 日志。
4. **日志/清理**：
   - `launch.log` `FATAL` 0、`Exception` 18（离线认证/资源环境告警）、`world render unavailable` 0、无 `frames.jsonl`；无产品异常栈。
   - 游戏/隔离桌面已停止，无残留；未提交/推送；未改源码。

## 未覆盖/说明
- 本轮仅验证近墙 z=8 的箭插墙 inGround 清除 + 近墙雪球清除；未重测远距离落地/真远墙 z=40（上一轮的几何缺陷）、鸡蛋/末影珍珠、水/生物命中、箭被拾取/自然消失长时行为；
- 雪球首次误按槽2（Arrow）未产生新预览属既有 `projectileClearedKind` 行为（切到同 Kind 槽位不会重开预览），未单独判定为缺陷；
- 无箭拉弓仍显示预览（非本轮修复目标，保持既有行为）。

## 证据
`evidence/p12-bow-2027-01-01/fabric-rerun3/`：
`summary.md`、`launch.log`、`launch.json`、`request`、`ack`、`01-near-draw.png`、`02-near-after-06s.png`、`03-near-after-30s.png`、`04-snowball-preview.png`（误选槽排除）、`05-snowball-throw.png`、`06-snowball-after-07s.png`、`07-snowball-after-27s.png`、`08-noarrow-draw.png`、`09-noarrow-after.png`、`10-snowball2-preview.png`、`11-snowball2-after-05s.png`、`12-snowball2-after-20s.png`。
