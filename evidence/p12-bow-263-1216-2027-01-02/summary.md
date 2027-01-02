# P12.3 Fabric 26.3 / 1.21.6 弹射物轨迹清除（箭/雪球）真机补测（2027-01-02）

## 结论
- **Fabric 26.3：PASS**（单人近墙箭 + 雪球轨迹 preview 创建与结束后清除均实际观察）。
- **Fabric 1.21.6：PASS**（单人近墙箭 + 雪球轨迹 preview 创建与结束后清除均实际观察）。
- **范围**：仅上述两版本单人世界、近墙（z=289）箭/雪球场景；不外推其他版本/加载器、长距离抛物线、末影珍珠/鸡蛋、生物/水中命中、多人或性能；不代表 PROJECT_COMPLETE。
- **产物差异说明（1.21.6）**：任务文本预期 `311029 B / f58e1acea8e9d9361a11df83d7ed0279137c209f917d9516c77bd9b2a25dc34d`，但实际 `sha256sum` 与 `/tmp/nocturne-r5.6/logs/fabric-all.log:10` 均为 `311410 B / 2b0c46492d69cfcb6ff8dc8ed37983def0961b6d715a53b01bceb7e2bc60a3ab`（entries=274、core=True、tests=0；jar mtime `2027-01-02 16:12:48`，与 R5.6 构建一致）；在 `/tmp/nocturne-r5.6` 中未检索到 `f58e1a`/`311029`。缓存未被其它操作改动，系任务文本预期值与 R5.6 实际构建记录不一致；本证据使用构建日志核实的 R5.6 产物并如实记录该差异。
- **26.3 产物**：`~/.cache/nocturne-fabric-p00/26.3/probe.jar`，`309549 B`，sha256 `ac0ce9300eb5900fbef881f0e0695f70fe5964582d5651ebe24baa4338bda9d0`，与文本预期及 `fabric-all.log:11` 完全一致。

## 环境与隔离
- 全程仅 `mcp-niri_cua_isolated`（launch/window/key/click/type/screenshot/desktop），未触碰宿主桌面/宿主输入/用户 `~/.minecraft` 真实存档，未改动先前证据目录。
- 26.3：`/tmp/p123-bow-fabric-26.3/`（state + save 副本自 `/tmp/r56-verify/f26-save/Reference`）；Java 25（`run.sh` 按 `game.json` 自动选择），升级确认界面：`I Know What I'm Doing!` → `Upgrade done for world "Reference"`（`26.3/client.log:240-249`）→ `Yes` → `joined the game`（`:271`）。
- 1.21.6：`/tmp/p123-bow-fabric-1.21.6/`（state + save 副本自 `/tmp/r55-verify/fabric-save/Reference`）；Java 21，直接进入世界 `joined the game`（`1.21.6/client.log:214`），无升级确认。
- 启动命令模板（每版本 `launch.json`）：
```
env -u WAYLAND_DISPLAY -u NOCTURNE_FRAMES -u NOCTURNE_FIXTURE \
DISPLAY=:3 XAUTHORITY=$d/Xauthority \
NOCTURNE_STATE=/tmp/p123-bow-fabric-<ver>/state NOCTURNE_GUI_STATE=/tmp/p123-bow-fabric-<ver>/state \
TEST_SAVE=/tmp/p123-bow-fabric-<ver>/save \
PROBE_JAR=/home/liuyyx/.cache/nocturne-fabric-p00/<ver>/probe.jar \
PROBE_QUICKPLAY=1 PROBE_GUI_SCALE=1 \
bash probe/fabric/run.sh /home/liuyyx/.cache/nocturne-fabric-p00/<ver> \
> evidence/p12-bow-263-1216-2027-01-02/<ver>/client.log 2>&1
```
- 临时实例：26.3 `/tmp/tmp.XfjSU3FWB0`，1.21.6 `/tmp/tmp.3pw9cZyCfZ`；`latest.log`/`command_history.txt` 已复制入对应版本目录。

## 场景搭建（真实聊天/按键输入）
两版本均通过 `key t` 打开聊天、`type` + `Backspace`/逐键修正末字符、`Return` 执行，成功命令（1.21.6 见 `1.21.6/client.log:226-246`，26.3 见 `26.3/client.log:294-320`）：
- `/gamemode survival @s` → `Set own game mode to Survival Mode`；
- `/clear @s`；
- `/fill -29 100 279 -23 100 285 minecraft:stone` → `Successfully filled 49 block(s)`；
- `/fill -29 101 289 -23 104 289 minecraft:stone` → `Successfully filled 28 block(s)`（近墙 z=289）；
- `/tp @s -26.5 101 281.5 0 0`（面向 +z，距墙 7.5 格；两版本均出生点附近已加载区块）；
- `/give @s minecraft:bow 1`、`/give @s minecraft:arrow 64`、稍后 `/give @s minecraft:snowball 16`。
- 输入工具注意点：隔离 `type` 偶发破坏长串末字符（沿用 Backspace+逐键修正）；`click --x/--y` 在 `--region` 缩放截图后会按视图像素校验，须先用全屏截图刷新 view；1.21.6 第 2 次雪球前鼠标点击导致镜头下俯（已在第 3 次 `/tp` 复位后于近墙复测）。

## request/ack 与日志（两版本一致语义）
- 26.3 session `56a3a000-0000-4000-8000-000000000021`（`26.3/requests.json`）：
  - 持弓有预览：`worldTraj 1 true` → `active 12910221756761`；
  - 雪球清除后重发 `worldTraj 1 true` → `idle 12962486940231`（`preview.active()` 语义）；
  - `worldTraj 2 false` → ack 时间戳 `12962563501077`，`26.3/ack-final.txt` 为最终态。
- 1.21.6 session `56a3a000-0000-4000-8000-000000000022`（`1.21.6/requests.json`）：
  - 持弓有预览：`worldTraj 1 true` → `active 13073058045613`；
  - 清除后重发 `worldTraj 1 true` → `idle 13182241177912`；
  - `worldTraj 2 false` → ack 时间戳 `13182404741403`，`1.21.6/ack-final.txt` 为最终态。
- 两版本共享 `WorldPresenter` 均不打印 `world feature traj=true` 行；等价确认为 ack `active/idle` + `traj preview kind=...` 日志 + HUD `Trajectories` 指示/通知。

## Fabric 26.3 实测结果
1. **箭（`26.3/00`–`04`）**：
   - `00-setup.png`：平台/近墙/弓 + 64 箭；`01-arrow-preview.png`：`Trajectories enabled` + 墙面终点框；日志 `26.3/client.log:317`（17:51:20）`traj preview kind=ARROW axis=z ticks=2 x=-26.5000 y=102.4182 z=289.0000`。
   - `02-arrow-draw.png`（17:51:24 左右）：右键按住 1.25s 拉弓，箭数 64；释放后 `03-arrow-after-release-03s.png` 与 `04-arrow-after-clear.png`：箭插墙、箭数 **64→63**、轨迹线/终点框消失；日志 `:318`（17:51:31）`traj preview cleared (projectile ended)`。
2. **雪球（`26.3/05`–`07`）**：
   - 给 16 雪球并切槽 3：`05-snowball-preview.png` 有青色轨迹线/终点框；日志 `:322`（17:51:52）`traj preview kind=SNOWBALL axis=z ticks=5 x=-26.5000 y=102.2077 z=289.0000`。
   - 右键投掷：`06-snowball-after-throw.png`（0.35s）雪球飞行、数量 **16→15**；`07-snowball-after-clear.png` 雪球与 preview 均消失；日志 `:323`（17:52:02）`traj preview cleared (projectile ended)`。
3. **关闭 worldTraj**：`08-preview-disabled.png` 显示 `Trajectories disabled`；日志 `:324`（17:52:13）`traj preview cleared (disabled)`（当时无活动 preview，仅验证关闭日志/通知/无预览）。

## Fabric 1.21.6 实测结果
1. **箭（`1.21.6/00`–`04`）**：
   - `00-setup.png` 平台/近墙/弓 + 64 箭；`01-arrow-preview.png` 有 `Trajectories enabled` 与终点框；日志 `1.21.6/client.log:243`（17:54:03）`traj preview kind=ARROW axis=z ticks=2 x=-26.5000 y=102.4182 z=289.0000`。
   - `02-arrow-draw.png` 拉弓（箭数 64）；释放后 `03-arrow-after-release-03s.png` 与 `04-arrow-after-clear.png`：箭插墙、箭数 **64→63**、preview 消失；日志 `:244`（17:54:15）`traj preview cleared (projectile ended)`。
2. **雪球（`1.21.6/05`–`10`）**：
   - `05-snowball-preview.png`：雪球槽、数量 16，终点框可见；日志 `:248`（17:54:32）`traj preview kind=SNOWBALL axis=z ticks=5 x=-26.5000 y=102.2077 z=289.0000`；首次投掷后 `:249`（17:55:01）`traj preview cleared (projectile ended)`（16→15）。
   - `06/07`：再次投掷（数量 15→14，`Trajectories` 指示保留但无轨迹线；镜头被输入点击带向下俯视），日志 `:251-252`（17:55:16-17）`traj preview kind=SNOWBALL ...` / `cleared (projectile ended)`。
   - `08-snowball-preview-wall.png`、`09-snowball-after-throw-wall.png`、`10-snowball-after-clear-wall.png`：`/tp` 复位面向近墙后的干净复测（数量 14→13）：日志 `:255-257`（17:55:39-41）`ARROW preview` → `SNOWBALL preview ... z=289.0000` → `cleared (projectile ended)`；`08` 见终点框、`09` 见雪球飞行、`10` 雪球与 preview 消失。
3. **关闭 worldTraj**：`11-preview-disabled.png` 显示 `Trajectories disabled`；日志 `:258`（17:55:53）`traj preview cleared (disabled)`（当时无活动 preview，仅验证关闭日志/通知/无预览）。

## 日志检查
| 项 | 26.3（`client.log` 325 行） | 1.21.6（`client.log` 259 行） |
|---|---|---|
| `module fault` / `FATAL` / `IllegalStateException` / `tick fault` / `NullPointerException` | 0 / 0 / 0 / 0 / 0 | 0 / 0 / 0 / 0 / 0 |
| `Settings must be used` / `Built probe jar` / `traj preview unavailable` / `projectile ground probe` | 0 / 0 / 0 / 0 | 0 / 0 / 0 / 0 |
| `Exception` 计数 | 16 | 10 |
| 离线/环境告警 | 图标资源缺失（`:81-`）、Minecraft Services 公钥超时（`:103-104`）、用户属性 401（`:140`）、Narrator `libflite`（`:149-`）、Realms `SignedJWT`（`:186-187`）、翻译缺失（`:194-`）、`Requested post effect does not exist: minecraft:end_of_frame` WARN（`:275`）、Worker `Failed to fetch mob spawner entity` x5（`:289-293`） | 图标资源缺失（`:59-60`）、Narrator `libflite`（`:80-81`）、翻译缺失（`:146-147`） |
| 结论 | 均为既有离线资源/认证/世界生成环境告警，无产品模块/轨迹运行时异常 | 同左 |

## 收尾与证据清单
- 两版本运行结束后均执行 `mcp-niri_cua_isolated desktop --action stop` → `{"state":"stopped","keep":false,...}`；`pgrep -af 'KnotClient|nocturne-fabric-p00|net.fabricmc.loader|minecraft'` 无输出，无残留游戏进程。
- 未修改产品源码/测试/文档，未 commit/push。
- 目录 `evidence/p12-bow-263-1216-2027-01-02/`：
  - `summary.md`
  - `26.3/`：`launch.json`、`client.log`、`latest.log`、`requests.json`、`ack-final.txt`、`command_history.txt`、`00-setup.png`、`01-arrow-preview.png`、`02-arrow-draw.png`、`03-arrow-after-release-03s.png`、`04-arrow-after-clear.png`、`05-snowball-preview.png`、`06-snowball-after-throw.png`、`07-snowball-after-clear.png`、`08-preview-disabled.png`
  - `1.21.6/`：`launch.json`、`client.log`、`latest.log`、`requests.json`、`ack-final.txt`、`command_history.txt`、`00-setup.png`、`01-arrow-preview.png`、`02-arrow-draw.png`、`03-arrow-after-release-03s.png`、`04-arrow-after-clear.png`、`05-snowball-preview.png`、`06-snowball-after-throw.png`、`07-snowball-after-clear.png`、`08-snowball-preview-wall.png`、`09-snowball-after-throw-wall.png`、`10-snowball-after-clear-wall.png`、`11-preview-disabled.png`
