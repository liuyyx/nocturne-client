# P12.3 Forge 1.8.9 轨迹红棕色异常修复复测（2026-12-31，arrow-fix2）

## 结论:PASS（新 jar 下轨迹 preview/重预览/发射/重持弓均无异常；高红棕像素经隔离为 Resistance 药水粒子，非轨迹渲染）
- 初始场景带 `Resistance 5` 药水时像素统计出现数千高值（3139/806/8340/2038），画面可见**玩家周围的 Resistance 红棕色螺旋粒子**（`01-preview-initial.png` 右侧、`05-after-2s.png` 中部）；执行 `/effect nocturnetest clear` 后，所有 preview/重预览/发射 2s/8s/重持弓帧均无粒子尖峰，右侧/中部异常像素为 0（基线仅 HUD 弓图标 + 教程书图标）。
- 轨迹功能：日志出现 `traj preview cleared (projectile ended)`；箭数 5→4（第二次发射 4→3）；2s/8s 截图青色终点标记像素 64→0（终点框消失）；重复 2→1 重预览及发射后重新持弓均恢复 `traj preview kind=ARROW ...` 且无红棕色方块异常；无 FATAL/Exception/render/frames。

## 环境/构建
- 严格仅隔离桌面 `mcp-niri_cua_isolated`；清理残留；不提交；无 FRAMES/FIXTURE/GUI。
- 指定新 jar `/tmp/nocturne-arrow-traj/forge-game/mods/nocturne-probe.jar`（未重建）→ `/tmp/p12-rem4-fix2/game/mods/`，**444542 B**，sha256 `f433536fd1fb88c878a7b8e892e7034499b3cedd4ebf739027e769cf43d20830`（核实匹配）。
- 独立 game/state/存档副本；`probe/forge189/run.sh --product` + `NOCTURNE_SOFTWARE_GL=1`；进入世界后 creative、tp `(0.5,151,0.5) yaw0`、铺 y150 地板、目标墙 `(0,151/152,8)` stone；survival + `/effect give resistance 120 4`（与之前场景相同，后文单独说明其粒子影响）；`/give bow 1`、`/give arrow 5`、选弓槽 1；`worldTraj=true`，其他模块 false。

## 像素统计（阈值：R>G+25 且 R>B+25 且 R>80；区域 x30–1250,y30–650）
### 阶段一：带 Resistance 5（旧场景）
| 截图 | 计数 | 说明 |
|---|---|---|
| `01-preview-initial.png` | **3139** | 右侧 900+ 区 2673 px 为 Resistance 粒子螺旋（见截图右中） |
| `02-repreview1.png` | 466 | 无粒子（教程书 466） |
| `03-repreview2.png` | 466 | 无粒子 |
| `04-repreview3.png` | 806 | 极少量粒子（+340） |
| `05-after-2s.png` | **8340** | 中部 500–900 区 6734 px 为密集 Resistance 粒子 |
| `06-after-8s.png` | 2038 | 单个粒子螺旋仍可见 |
| `07-rehold1.png` / `08-rehold2.png` | 466 / 466 | 无粒子 |
- 证据：Resistance 粒子红棕色螺旋出现在玩家右侧/中部，与轨迹线无关；每次截图粒子随机出现导致统计波动。

### 阶段二：`/effect nocturnetest clear` 后（排除药水粒子）
| 截图 | 全区域计数 | 右 900+ / 中 500–900 / 左 0–500 |
|---|---|---|
| `09-no-potion.png`（preview 仍激活） | 1420 | 0 / 466 / 954（弓/箭 HUD 图标 + 教程书，无异常粒子） |
| `11-nopotion-repreview1.png` | 1420 | 0 / 466 / 954 |
| `12-nopotion-repreview2.png` | 1420 | 0 / 466 / 954 |
| `13-nopotion-repreview3.png` | 1420 | 0 / 466 / 954 |
| `13-nopotion-after-2s.png`（发射后 2s） | 1548 | 0 / 459 / 1089 |
| `14-nopotion-after-8s.png`（发射后 8s） | 1548 | 0 / 459 / 1089 |
| `15-nopotion-rehold1.png` | 1555 | 0 / 466 / 1089 |
| `16-nopotion-rehold2.png` | 1555 | 0 / 466 / 1089 |
- 注：清洁默认场景正常基线按任务参考约 459/466；本场景 HUD 库存面板显示弓/箭图标额外带来左区 ~954–1089 px（棕色弓图标），中部 ~466 为教程书图标；**右侧/中部轨迹区域无粒子/方块尖峰，全部重预览/发射/重持弓 stable 1420–1555**。清除药水粒子后不再出现之前数千+异常。
- 青色终点框像素统计：preview/rehold 均 64 px；发射后 2s/8s 均 **0 px**（终点框消失）。

## 关键日志（`forge-client.log`）
- 22:04:20 `[Nocturne] traj preview kind=ARROW axis=Z ticks=2 x=0.5000 y=152.4182 z=8.0000`
- 多次 `traj preview cleared (no throwable held)` ↔ `traj preview kind=ARROW ...`（2→1 重预览 3 次）
- 22:04:27 **`[Nocturne] traj preview cleared (projectile ended)`**（第一次发射；箭 5→4）
- 22:05:10–13 清除药水后 3 次 `no throwable held`/`preview kind=ARROW`；22:05:16 **`traj preview cleared (projectile ended)`**（第二次发射；箭 4→3）；22:05:25–26 重持弓恢复 preview。
- `FATAL` 0、`Exception` 0、`world render unavailable` 0、无 `frames.jsonl`、无 confirm-mismatch/write_rejected/fault。

## 未覆盖/清理
- 未在“无 Resistance 药水”的新场景从头重跑一次完整初始序列（本轮通过 `/effect clear` 排除粒子后完成全部 3 次重预览/发射/2 次重持弓验证）；未测其他药水粒子/环境粒子对阈值的干扰；未测长时间/多次发射。
- `forge-client.log`/`game.log`/`request`/`ack`/`runtime`/`latency.jsonl`/`launch.json` 及 `01`–`16` 截图已保存；游戏与隔离桌面已停止，无残留；未提交。

## 证据
`evidence/p12-remaining4-2026-12-31/arrow-fix2/`：
`summary.md`、`forge-client.log`、`game.log`、`request`、`ack`、`runtime`、`latency.jsonl`、`launch.json`、`01-preview-initial.png`、`02-repreview1.png`、`03-repreview2.png`、`04-repreview3.png`、`05-after-2s.png`、`06-after-8s.png`、`07-rehold1.png`、`08-rehold2.png`、`09-no-potion.png`、`11-nopotion-repreview1.png`、`12-nopotion-repreview2.png`、`13-nopotion-repreview3.png`、`13-nopotion-after-2s.png`、`14-nopotion-after-8s.png`、`15-nopotion-rehold1.png`、`16-nopotion-rehold2.png`。
