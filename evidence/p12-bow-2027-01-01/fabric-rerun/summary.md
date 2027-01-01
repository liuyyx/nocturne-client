# Fabric 1.21.1 弓箭弹射物清除复测（2027-01-01，HEAD c6e4539b + 未提交 ProjectileLifecycle 修复）

## 结论：FAIL
- 满蓄力拉弓预览正常出现、松开发射后箭数 **5→4**（后续 3→2），但**未出现** `traj preview cleared (projectile ended)`；等待 0.8s/3.8s/5s/8s 后终点青色框仍持续显示（墙区像素稳定 72），按标准判 **FAIL**。
- 无箭拉弓不发射/不消耗（已复测），预览仍显示（与修复前一致）。

## 构建/环境
- 当前工作树（未提交改动：HudEditorInput/ProjectileLifecycle 及相关 Host/WorldBindings/WorldPresenter/WorldCapabilities 等）用 `probe/fabric/build.sh` 重建到临时缓存：
  - `/tmp/fix-fabric-cache/1.21.1/probe.jar`，**306071 B**，sha256 `9e2a0bdd9d59c59009f4248a9df19456e3eb44f27b9de44434d5949decf82b18`。
  - `unzip -Z1` 确认含 `nocturne/HudEditorInput.class`、`nocturne/ProjectileLifecycle.class`、`nocturne/ProjectileLifecycle$Sample.class`、`nocturne/HudBindings.class`、`nocturne/Host.class`。
- 严格仅隔离桌面；临时 gameDir `/tmp/bow-rerun/work`（复制自 `/tmp/p12-bow-fabric/save` 的 `New World` 存档）+ 临时 state `/tmp/bow-rerun/state`；未设 FRAMES/FIXTURE/legacy flags；`launch.log`。
- 进入世界 (-8.5,73,2.5)，用原版聊天命令搭建验证场景（日志 CHAT 成功）：
  - `/clear NocturneTest`；`/fill -3 150 -3 3 150 3 stone`（49 格）；`/fill -3 151 8 3 154 8 stone`（28 格近墙）；`/tp NocturneTest 0.5 151 0.5 0 0`；`/give NocturneTest bow 1`；`/give NocturneTest arrow 5`；选槽 1。
  - state 初始化 `request = 1 82b2c3d4-1111-2222-3333-444455556666 worldTraj 11 true`（首次带换行写入曾被拒 `Invalid boolean value for worldTraj`，修正无换行后 ack `worldTraj 11 true` 成功；该异常为测试协议输入错误，仅 1 条 Exception 计入环境/测试噪声）。
- 操作：xdotool 真实按住右键 `mousedown 3` 1.3s，拉弓截图中 `03-draw-preview.png` 可见弓拉满、箭数 5、终点青框；`mouseup 3` 松开发射。

## 实测结果
1. **近墙（z=8，轨迹 ticks=2）**：
   - 日志 09:33:54 `[Nocturne] traj preview kind=ARROW axis=z ticks=2 x=0.5000 y=152.4182 z=8.0000`。
   - 发射后 `02-preview-held` → `03-draw-preview`（箭5）→ `04-after-1s`/`05-after-3s`/`06-after-5s`/`07-after-8s`（箭数 5→4）；
   - 全程**无** `traj preview cleared (projectile ended)`；终点青框持续可见（近墙/十字准星处）。
2. **远墙（z=40，移除了 z=8 墙）**：
   - 12-far-preview.png 终点青框在远墙（墙区像素 72）；`13-far-draw.png` 拉弓（青像素 83）；发射后 `14-far-after-08s.png`/`15-far-after-38s.png` 箭数继续减少、箭头插在远墙，但墙区青色终点框像素仍为 **72**（与预览时一致），无 `projectile ended` 日志；直到后续 `/clear` 移除弓时才出现 `traj preview cleared (no throwable held)`（09:35:38）。
   - 说明两点：箭确实发射/命中（箭数减少且可见箭矢）；但 `ProjectileLifecycle` 在 1.21.1 产品路径没有产生 `ended(ARROW)` → 预览不清除。疑似原因（未最终定位）：`WorldBindings.projectileKind` 的实体类判断（`class_1685/class_1679` 等）与 1.21.1 实际 Arrow 类不符，或弹射物在相邻采样间未被 `observe()` 捕获；需源码核对映射/采样时机。
3. **无箭拉弓**：
   - `/clear NocturneTest`（日志 `Removed 3 item(s)`）+ `/give NocturneTest bow 1`；
   - 持弓拉满截图 `16-noarrow-draw.png`：弓拉满、快捷栏无箭；松开右键后 `17-noarrow-after.png` 未发射、未消耗（无箭可减）；日志给弓后仅出现 `traj preview kind=ARROW axis=z ticks=55 ...`，无 `projectile ended`；预览仍显示。
4. **日志/异常**：
   - `launch.log` `FATAL` 0、`Exception` 19（含 1 条测试 request 格式错误 `Invalid boolean value for worldTraj`，其余为离线认证/资源既有）、`world render unavailable` 0、无 `frames.jsonl`。
   - 隔离桌面/游戏已停止，无残留；未提交/推送。

## 未覆盖/说明
- 未在更远/移动目标、其他弹射物（雪球/鸡蛋/末影珍珠）或非墙地面（landing vs 消失）上测试生命周期；
- 未直接查看 1.21.1 实体类映射以最终确认 `projectileKind` 类 ID 是否匹配；
- 未复测 `traj preview cleared` 的其他路径（无 throwable 路径已验证有效）；
- 只读工具/命令记录见 `launch.log`、`ack`、`request`、`runtime`。

## 证据
`evidence/p12-bow-2027-01-01/fabric-rerun/`：
`summary.md`、`launch.log`、`launch.json`、`token/request/ack/runtime`（`request`、`ack`、`runtime`）、`00-joined.png`、`01-ready.png`、`02-preview-held.png`、`03-draw-preview.png`、`04-after-1s.png`、`05-after-3s.png`、`06-after-5s.png`、`07-after-8s.png`、`08-far-wall-preview.png`、`09-far-after-05s.png`、`10-far-after-25s.png`、`11-far-after-55s.png`、`12-far-preview.png`、`13-far-draw.png`、`14-far-after-08s.png`、`15-far-after-38s.png`、`16-noarrow-draw.png`、`17-noarrow-after.png`。
