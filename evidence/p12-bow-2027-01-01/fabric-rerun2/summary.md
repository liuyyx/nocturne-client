# Fabric 1.21.1 弓箭弹射物清除复测 2（2027-01-01，HEAD c6e4539b + class_1667 箭类修复）

## 结论：FAIL（部分修复生效）
- **远距离/落地路径 PASS**：第二次发射后日志出现 `traj preview cleared (projectile ended)`（09:46:26），约 3.1s 后墙/终点区青色像素 134/122 → **0**，终点青框消失、无残留，箭数继续递减（4→3）。
- **近墙（z=8）路径 FAIL**：箭数 5→4、箭可见命中并插在近墙，但 09:45:2x 发射后 **3.2s（及数十秒）内无 `traj preview cleared (projectile ended)`**，准星下方青色终点框持续存在（墙区青色像素 57–66）；直到 09:46:22 移除近墙/切换槽位时才出现 `cleared (projectile ended)`（约 58s 后），不满足“数秒内清除、无残留”。
- 无箭拉弓：不发射不消耗（复测通过）；仍显示预览（与上一轮一致）。

## 构建/环境
- 当前工作树重建到临时缓存：`/tmp/bow2-cache/1.21.1/probe.jar`，**306072 B**，sha256 `bdf2eb5134feb7e5289f283586c081099320aadf16a1b15e723a2d249f71bd81`。
  - `unzip -Z1` 确认 `nocturne/WorldBindings.class`、`nocturne/ProjectileLifecycle.class`、`nocturne/ProjectileLifecycle$Sample.class`、`nocturne/HudEditorInput.class`；
  - `unzip -p ... nocturne/WorldBindings.class | strings` 含 `net/minecraft/class_1667`（及 `class_1679`），源码 `projectileKind`: `entity instanceof class_1667 || entity instanceof class_1679`。
- 严格仅隔离桌面；先清理残留；临时 gameDir `/tmp/bow-rerun2/work`（复制 `New World` 存档）+ 空临时 state `/tmp/bow-rerun2/state`；无 FRAMES/FIXTURE/legacy flags；Java 21 KnotClient；`launch.log`。
- 进入世界后原版聊天命令成功：`/clear NocturneTest`、`/fill -3 150 -3 3 150 3 stone`（49 格平台）、`/fill -3 151 8 3 154 8 stone`（近墙 z=8，28 格）、`/fill -3 151 40 3 154 40 stone`（远墙 z=40，28 格）、`/tp NocturneTest 0.5 151 0.5 0 0`、`/give NocturneTest bow 1`、`/give NocturneTest arrow 5`；选槽 1。
- state `request = 1 82b2c3d4-1111-2222-3333-444455556666 worldTraj 10 true`（无换行），ack `worldTraj 10 true`。初始预览日志 09:45:15 `traj preview kind=ARROW axis=z ticks=2 x=0.5000 y=152.4182 z=8.0000`。

## 实测结果
1. **近墙 z=8（xdotool 右键 mousedown 1.3s → mouseup 发射）**：
   - `01-near-draw.png`：箭数 5、终点青框可见（墙区青色 77）；`02-near-after-07s.png`（57）、`03-near-after-32s.png`（66）：箭数 5→4，箭矢/端点标记仍出现在近墙中心（crop 图确认青框+箭矢形状），**无 cleared 日志**。
   - 直到 09:46:22（约 58s 后，执行移除近墙/切槽操作时）才出现首条 `[Nocturne] traj preview cleared (projectile ended)`；说明箭卡在方块中时 `ProjectileLifecycle` 未在数秒内判结束（可能 stuck arrow 客户端 motion 仍非 <0.25 或需等待实体消失；未最终定位）。
2. **远墙 z=40 / 远距离落地**：
   - 移除近墙 z=8（`/fill ... air`），按 2 再按 1 重置预览；09:46:23 预览日志 `traj preview kind=ARROW axis=z ticks=55 x=0.5000 y=89.7117 z=128.0000`（箭受重力下坠，实际越过/低于 z=40 的 4 格高远墙，落向地面 z=128；因此本轮“远墙”几何未真正命中 z=40 墙面，属未覆盖/测试几何缺陷）。
   - 发射后箭数 4→3；09:46:26 日志 `traj preview cleared (projectile ended)`；`04-far-preview.png` 墙/终点区青色 134、`05-far-draw.png` 119、`06-far-after-06s.png` 122、`07-far-after-31s.png` **0**；截图 07 终点青框消失、无残留，箭数 3。
3. **无箭拉弓**：
   - 09:46:29 `/clear NocturneTest`（Removed 4 item(s)：弓+3 箭）；09:46:31 `/give NocturneTest bow 1`；`08-noarrow-draw.png` 拉满弓但快捷栏无箭；松开后 `09-noarrow-after.png` 未发射、未消耗，仅保持持弓预览（`traj preview kind=ARROW ... ticks=55`），无新增 `projectile ended`。
4. **日志/清理**：
   - `launch.log` `FATAL` 0、`Exception` 18（离线认证/资源环境告警）、`world render unavailable` 0、无 `frames.jsonl`；无产品异常栈。
   - 游戏/隔离桌面已停止，无残留；未提交/推送；未改源码。

## 未覆盖/说明
- 近墙 stuck arrow 未在数秒内清除（本轮核心 FAIL）；未确认客户端 stuck arrow 的 `method_18798()` 运动值/`inGround` 状态与 `landing()` 判据关系；
- 远墙实际命中未验证（箭下坠越过 z=40 4 格高墙落到 z=128；下一轮需把远墙建低/加大高度如 y=140..158 或改用平地落地）；
- 未测其他弹射物、箭插地可拾取阶段、60s 后自然消失路径。

## 证据
`evidence/p12-bow-2027-01-01/fabric-rerun2/`：
`summary.md`、`launch.log`、`launch.json`、`request`、`ack`、`runtime`、`00-ready.png`、`01-near-draw.png`、`02-near-after-07s.png`、`03-near-after-32s.png`、`crop-01-near-draw.png`、`crop-02-near-after-07s.png`、`crop-03-near-after-32s.png`、`04-far-preview.png`、`05-far-draw.png`、`06-far-after-06s.png`、`07-far-after-31s.png`、`08-noarrow-draw.png`、`09-noarrow-after.png`。
