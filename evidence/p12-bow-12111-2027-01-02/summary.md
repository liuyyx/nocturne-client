# P12.3 Fabric 1.21.11 弹射物轨迹清除（弓箭/雪球）真机补测（2027-01-02）

## 结论
- **PASS（仅限 Fabric 1.21.11 单人场景的箭/雪球轨迹 preview 创建与结束后清除）**。
- 箭：选中弓后日志创建 `traj preview kind=ARROW axis=z ticks=2 x=-26.5000 y=102.4182 z=289.0000`（`client.log:269`）；右键满蓄力拉弓并释放，箭数 **64→63**，命中近墙后日志出现 `traj preview cleared (projectile ended)`（`client.log:270`），截图中轨迹终点框/青线消失、无 preview 残留（`01`–`04`）。
- 雪球：选中雪球槽后日志创建 `traj preview kind=SNOWBALL axis=z ticks=5 x=-26.5000 y=102.2077 z=289.0000`（`client.log:274`）；右键投掷后雪球数 **16→15**，命中/结束日志出现 `traj preview cleared (projectile ended)`（`client.log:275`），截图中 preview 消失（`05`–`07`）。
- 关闭 `worldTraj`：request `false` 后日志 `traj preview cleared (disabled)`（`client.log:276`），HUD 出现 `Trajectories disabled` 通知且无轨迹预览（`09-preview-disabled.png`）。
- **范围边界**：仅 Fabric 1.21.11 单人世界近墙（z=289）弓箭/雪球清除场景，不外推其他版本/加载器、multiplayer、长距离抛物线、末影珍珠/鸡蛋、生物/水中命中、箭拾取或全模块；不代表 PROJECT_COMPLETE。

## 产物核对
| 项 | 值 |
|---|---|
| probe.jar 路径 | `/home/liuyyx/.cache/nocturne-fabric-p00/1.21.11/probe.jar` |
| 大小 | `310503 B` |
| sha256 | `6beba68425cde817290760c5da2dd4a4dc02ab505a4c93ca7d0d217cbc27022e` |
| 核对 | `sha256sum` 运行前复核一致；与 `/tmp/nocturne-r5.6/logs/fabric-all.log:11` 记录一致（未静默更换产物） |

## 环境与隔离
- 全程仅 `mcp-niri_cua_isolated`（launch/window/key/click/type/screenshot/desktop），未使用宿主桌面/宿主输入。
- 临时目录：`/tmp/p123-12111-bow/`（state `/tmp/p123-12111-bow/state`、存档副本 `/tmp/p123-12111-bow/save`，复制自 `/tmp/p123-12111/save`，`allowCommands=1`）；未触碰用户真实存档/state，未动 potions 证据目录。
- 启动（`launch.json`）：
```
env -u WAYLAND_DISPLAY -u NOCTURNE_FRAMES -u NOCTURNE_FIXTURE \
DISPLAY=:3 XAUTHORITY=$d/Xauthority \
NOCTURNE_STATE=/tmp/p123-12111-bow/state NOCTURNE_GUI_STATE=/tmp/p123-12111-bow/state \
TEST_SAVE=/tmp/p123-12111-bow/save \
PROBE_JAR=/home/liuyyx/.cache/nocturne-fabric-p00/1.21.11/probe.jar \
PROBE_QUICKPLAY=1 PROBE_GUI_SCALE=1 \
bash probe/fabric/run.sh /home/liuyyx/.cache/nocturne-fabric-p00/1.21.11 \
> evidence/p12-bow-12111-2027-01-02/client.log 2>&1
```
- Quickplay 进入单人世界 `NocturneTest joined the game`（`client.log:212`）；临时实例 `/tmp/tmp.HsT07I5lr5`，`latest.log` 与 `command_history.txt` 已复制入证据目录。

## 场景搭建（真实聊天命令）
- 通过 `key --key t` 打开聊天、`type` 输入并在末字符用 `Backspace`+逐键修正（隔离桌面 `type` 偶发破坏长串末字符；早期错误命令见 `client.log:225-234`，非产品问题），最终成功执行（`client.log:259-272`）：
  - `/gamemode survival @s`（17:04:40，Survival）；
  - `/clear @s`；
  - `/fill -29 100 279 -23 100 285 minecraft:stone` → `Successfully filled 49 block(s)`；
  - `/fill -29 101 289 -23 104 289 minecraft:stone` → `Successfully filled 28 block(s)`（近墙 z=289）；
  - `/tp @s -26.5 101 281.5 0 0`（面向 +z，距墙 7.5 格）；
  - `/give @s minecraft:bow 1`、`/give @s minecraft:arrow 64`、稍后 `/give @s minecraft:snowball 16`。
- 说明：早期尝试传送至未加载区块 `(0.5, 151, 0.5)` 导致 `That position is not loaded` 并跌落死亡（`client.log:241-242,252-253`），随后重生并改用出生点附近已加载区块坐标完成搭建；该过程为测试场景操作，不是产品异常。

## request/ack 与轨迹日志
- state 写入 `runtime=56a3a000-0000-4000-8000-000000000013`，请求 `1 <session> worldTraj <id> true/false`（`requests.json`）：
  - 持弓且有预览：`worldTraj 1 true` → `active`（`10259401103311`）；日志 `client.log:269` `traj preview kind=ARROW axis=z ticks=2 x=-26.5000 y=102.4182 z=289.0000`。
  - 雪球清除后（选中的是箭物品槽，无手持弹射物）：`worldTraj 1 true` → `idle`；说明 ack 语义随 `preview.active()` 变化（源码 `probe/host/WorldPresenter.java:240-243`）。
  - 关闭：`worldTraj 2 false` → ack 仅时间戳（`10320889072026`），日志 `client.log:276` `traj preview cleared (disabled)`；最终 state `ack-final.txt`。
- **日志说明**：Fabric 1.21.11 共享 `WorldPresenter` 不打印 `[Nocturne] world feature traj=true` 行（该文本仅存在 Forge legacy 路径）；本版本的等价确认为 runtime ack `active` + `traj preview kind=...` 日志 + HUD `Trajectories` 指示/通知。

## 实测结果
1. **箭（`01`–`04`）**：
   - `01-arrow-preview.png`（17:07:11）：持弓出现预览，HUD 显示 `Trajectories enabled`，近墙处可见轨迹终点框；`client.log:269` 记录 ARROW preview。
   - `02-arrow-draw.png`（17:07:24.466）：右键按住 1.25s 拉弓（画面显示拉弓姿态），快捷栏箭数仍为 **64**。
   - 释放后 `03-arrow-after-release-03s.png`（17:07:24.941）与 `04-arrow-after-clear.png`（17:07:26.353）：箭命中并插在墙面（箭矢实体可见），箭数 **64→63**（`04`/`05` 快捷栏可见），轨迹预览线/终点框消失；`client.log:270`（17:07:24）`traj preview cleared (projectile ended)`。
   - 说明：插墙的箭实体保留为原版实体，轨迹 preview 已清除，无 preview 残留。
2. **雪球回归（`05`–`07`）**：
   - 给予雪球 16 并切槽 3：`05-snowball-preview.png`（17:07:42）可见青色轨迹线/终点框与 `Trajectories` 指示；`client.log:274`（17:07:41）`traj preview kind=SNOWBALL axis=z ticks=5 x=-26.5000 y=102.2077 z=289.0000`。
   - 右键投掷：`06-snowball-after-throw.png`（17:07:51.784）可见飞行中的雪球实体、雪球数 **16→15**；`07-snowball-after-clear.png`（17:07:53.199）雪球与轨迹预览均消失；`client.log:275`（17:07:51）`traj preview cleared (projectile ended)`。
3. **关闭 `worldTraj`（可选，`09`）**：
   - request `worldTraj 2 false` 后 HUD 显示 `Trajectories disabled`、右侧 `Trajectories` 指示移除，无轨迹线；`client.log:276` `traj preview cleared (disabled)`。说明：该次操作时选中箭物品槽本无活动预览，故仅证明关闭请求的日志/通知/无预览结果（未再重测“活动预览中途关闭”的视觉清除；由 `cleared (disabled)` 日志覆盖）。

## 日志检查（`client.log`，277 行）
- `module fault` 0、`FATAL` 0、`IllegalStateException` 0、`tick fault` 0、`NullPointerException` 0、`Settings must be used` 0、`Built probe jar` 0、`traj preview unavailable` 0、`projectile ground probe` 0、`hud save failed` 0。
- 4 条 ERROR / 15 条 Exception 均为既有离线/环境告警：图标/翻译/资源缺失 `NoSuchFileException`（`client.log:61-`、`118-`）、Narrator `libflite.so`（`82-`）、离线认证 401（`166-`）、Realms `SignedJWT`（`195-`）。
- 另外 `client.log:225-234` 为隔离桌面输入工具导致的早期错误聊天命令、`241-253` 为测试误传送至未加载区块导致跌落/重生；均为测试操作，不是产品模块/运行时故障。

## 收尾与证据清单
- 已执行 `mcp-niri_cua_isolated desktop --action stop` → `{"state":"stopped","keep":false}`；`pgrep -af 'KnotClient|nocturne-fabric-p00|net.fabricmc.loader|minecraft'` 无输出，无残留游戏进程。
- 未修改产品源码/测试/文档，未 commit/push。
- 目录 `evidence/p12-bow-12111-2027-01-02/`：
  - `summary.md`、`launch.json`、`client.log`、`latest.log`、`requests.json`、`ack-final.txt`、`command_history.txt`
  - 截图：`00-setup.png`（平台/近墙/弓与 64 箭）、`01-arrow-preview.png`、`02-arrow-draw.png`、`03-arrow-after-release-03s.png`、`04-arrow-after-clear.png`、`05-snowball-preview.png`、`06-snowball-after-throw.png`、`07-snowball-after-clear.png`、`09-preview-disabled.png`。
