# Fabric 1.21.11 / 26.3 worldTraj 轨迹预览真机验证（2026-12-26）

## 配置
- 新 `probe.jar`：1.21.11 12-26 13:08（73308B）、26.3 12-26 13:09（73676B，含 `WorldOverlay` 轨迹逻辑）。
- 1.21.11：缓存 + `reference-p00-20261219` 存档 + `PROBE_QUICKPLAY=1` + 临时 state `/tmp/p14-traj12111/state`；26.3：`/tmp/p14-263/save`（升级确认）+ 临时 state `/tmp/p14-traj263/state`；均 `env -u WAYLAND_DISPLAY`（26.3）与 `NOCTURNE_FRAMES` 绝对路径。
- 通过 `state/request` 关闭 7 个 HUD 组件与 names/worldEsp，并置 `worldTraj=true`。
- 获得雪球：`/give @s minecraft:snowball 16`（1.21.11）/ `/give @s snowball 16`（26.3）；虚拟键盘 `type` 会在命令末尾附加多余字符，使用 BackSpace 删除后成功（实际获得 1 个 Snowball，进入快捷栏 1）。按 `1` 选中、`2` 切空槽。

## 结果（两版本均 PASS）
| 项 | 1.21.11 | 26.3 |
|---|---|---|
| 持雪球日志 | `traj preview kind=SNOWBALL axis=z ticks=0 x=0.5000 y=5.5200 z=2.0000` | 同左（完全一致） |
| 可见轨迹 | `02-12111-traj-preview.webp`：准星附近显示终点框（雪球在 z=2 盔甲架处 ticks=0 立即命中，路径点为空，仅终点框） | `04-263-traj-preview.webp`：同左 |
| 切空槽 | `traj preview cleared (no throwable held)`；`03-12111-cleared.webp` 无残留 | 同左；`05-263-cleared.webp` 无残留 |
| FrameLog | 正常写 `frames.jsonl` | 正常写 `frames.jsonl` |
| 异常 | 无崩溃/异常栈；仅离线缺失可选资源 `NoSuchFileException`/401 | 同左 |

- 说明：`ticks=0` 因 reference 场景雪球正对近处盔甲架（z=2）立即命中，只验证了终点框；多步轨迹点（飞行路径）未覆盖（需朝天空/远处投掷或换场景）。
- 未覆盖：关闭 `worldTraj=false` 的 “cleared (disabled)” 分支；空手从未启用轨迹的初始态；投掷物实际投掷（右键）路径。

## 证据
`evidence/fabric-traj-2026-12-26/`：`summary.md`、`01-12111-give.webp`、`02-12111-traj-preview.webp`、`03-12111-cleared.webp`、`04-263-traj-preview.webp`、`05-263-cleared.webp`、`12111-launch.log`、`12111-frames.jsonl`、`263-launch.log`、`263-frames.jsonl`。

## Fabric 1.16.5 追加（PASS）
- 新 `probe.jar` 12-26 13:11（72964B）；缓存 + `/tmp/p14-1165/save` + 临时 state `/tmp/p14-traj1165/state`，手动 Singleplayer→存档→Play；经 `state/request` 关闭 HUD/names/worldEsp、置 `worldTraj=true`。
- 原存档默认关闭作弊（`allowCommands=0`），`/give` 返回 Unknown command；将 `/tmp/p14-1165/save/level.dat` 的 `allowCommands` 置 1 后重进，`/give @s minecraft:snowball 16` 成功（`Gave 16 [Snowball]`）。虚拟键盘/剪贴板粘贴会在末尾附加 `v`/杂字符，用 BackSpace 修正后命令正确。
- 日志：`[Nocturne] traj preview kind=SNOWBALL axis=z ticks=0 x=-51.5000 y=82.5200 z=-168.0000`；`1.16.5-03-traj-preview.webp` 显示准星处终点框（雪球正对近处树叶立即命中，ticks=0）；按 `2` 切空槽后日志 `traj preview cleared (no throwable held)`，`1.16.5-02-cleared.webp` 无残留；按 `1` 重新选中后再次出现 preview 日志。
- FrameLog 正常写 `frames.jsonl`；无崩溃/异常栈，仅离线 Realms/OpenAL 报错。多步飞行轨迹点与 `worldTraj=false` 分支仍未覆盖。
- 证据：`1.16.5-01-traj-preview.webp`（旧空手截图）、`1.16.5-02-cleared.webp`、`1.16.5-03-traj-preview.webp`、`1.16.5-launch.log`、`1.16.5-frames.jsonl`。
