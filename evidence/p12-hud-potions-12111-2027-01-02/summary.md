# P12.3 Fabric 1.21.11 HUD Potions 带实际效果列表真机补测（2027-01-02）

## 结论
- **PASS（仅限 Fabric 1.21.11 HUD Potions 带实际效果列表）**。
- 在隔离桌面启动的本机 Fabric 1.21.11 单人世界中，通过真实键盘输入聊天命令给玩家施加 `minecraft:speed` 与 `minecraft:night_vision`，HUD Potions 面板同时显示 **Night Vision 2:00 / Speed 1:59**（`06-hud-two-effects.png`）；`hudPotions` request 返回 **active**；清除 Speed 后仅剩 **Night Vision**（`08-hud-after-clear-speed.png`）；关闭 `hudPotions` 后面板消失（`09-hud-potions-disabled.png`），重新开启恢复（`10-hud-potions-restored.png`）；清除 Night Vision 后显示 **No effects**（`11-hud-after-clear-all.png` / `12-potions-panel-no-effects-zoom.png`），同时 `hudPotions` ack 自动转为 **idle**（`ack-final.txt`）。
- **范围边界**：本证据仅覆盖 Fabric 1.21.11 产品路径的 HUD Potions 组件及上述单人场景，不外推其他版本、其他加载器、multiplayer、全模块或性能/稳定性；不代表 PROJECT_COMPLETE。

## 产物核对
| 项 | 值 |
|---|---|
| probe.jar 路径 | `/home/liuyyx/.cache/nocturne-fabric-p00/1.21.11/probe.jar` |
| 大小 | `310503 B` |
| sha256 | `6beba68425cde817290760c5da2dd4a4dc02ab505a4c93ca7d0d217cbc27022e` |
| 核对来源 | `/tmp/nocturne-r5.6/logs/fabric-all.log` 第 11 行：`fabric:1.21.11 | PASS exit=0 | 310503 B | 6beba684... | entries=274 core=True tests=0`；`sha256sum` 复核一致 |
| 说明 | 与历史 `12-26` 证据的 probe.jar 不同；也不同于 R5.5 的 1.21.1/26.3 产物；`entries=274`、测试类 0 |

## 环境与隔离约束
- 全程仅使用 `mcp-niri_cua_isolated`（launch/window/key/click/type/screenshot/desktop），未使用宿主 `mcp-niri_cua`/宿主桌面/宿主 niri 输入。
- 独立临时目录：`/tmp/p123-12111/`（state `/tmp/p123-12111/state`、存档副本 `/tmp/p123-12111/save`）；`TEST_SAVE=/tmp/p123-12111/save` 从 `/tmp/r55-verify/fabric-save/Reference` 复制，未写用户真实存档或 state。
- 世界 `level.dat` 的 `allowCommands=1`（byte true）；`PROBE_QUICKPLAY=1` 进入单人世界，`NocturneTest joined the game`（`client.log:211`），出生坐标 `(-26.8624, 68.0, 281.9721)`。
- 启动命令（`launch.json`）：
```
env -u WAYLAND_DISPLAY -u NOCTURNE_FRAMES -u NOCTURNE_FIXTURE \
DISPLAY=:3 XAUTHORITY=$d/Xauthority \
NOCTURNE_STATE=/tmp/p123-12111/state NOCTURNE_GUI_STATE=/tmp/p123-12111/state \
TEST_SAVE=/tmp/p123-12111/save \
PROBE_JAR=/home/liuyyx/.cache/nocturne-fabric-p00/1.21.11/probe.jar \
PROBE_QUICKPLAY=1 PROBE_GUI_SCALE=1 \
bash probe/fabric/run.sh /home/liuyyx/.cache/nocturne-fabric-p00/1.21.11 \
> evidence/p12-hud-potions-12111-2027-01-02/client.log 2>&1
```
- 日志 `/tmp/tmp.RXuOxm391V/logs/latest.log` 已复制为 `latest.log`（无单独 `client-full.log` 文件；`run.sh` 输出即 `client.log`）。

## 真实命令输入与 HUD 动态
1. 隔离桌面聚焦 Minecraft 窗口（`window --action list/focus`，X11 下先 `click --x 640 --y 400` 后才接收键盘）；通过 `key --key t` 打开聊天，`type` + 键盘输入，`key --key Return` 执行。
2. 命令（服务端真实执行，见 `command_history.txt` 与 `client.log`）：
   - `/effect give @s minecraft:speed 30` → `client.log:224-225` `Applied effect Speed to NocturneTest`；随后截图 `02-hud-speed.png` 显示 `Speed 0:29`。
   - `/effect give @s minecraft:night_vision 60` → `client.log:226-227` `Applied effect Night Vision to NocturneTest`。
   - `/effect give @s minecraft:speed 120` → `client.log:234-235` `Applied effect Speed to NocturneTest`。
   - `/effect give @s minecraft:night_vision 120` → `client.log:236-237` `Applied effect Night Vision to NocturneTest`；截图 `06-hud-two-effects.png` 面板同时显示 `Night Vision 2:00`、`Speed 1:59`。
   - `/effect clear @s minecraft:speed` → `client.log:238-239` `Removed effect Speed from NocturneTest`；截图 `08-hud-after-clear-speed.png` 仅 `Night Vision`；`hudPotions` ack 保持 active。
   - `/effect clear @s minecraft:night_vision` → `client.log:240-241` `Removed effect Night Vision from NocturneTest`；截图 `11-hud-after-clear-all.png` 显示 `No effects`，`hudPotions` ack 转为 idle。
3. **输入工具说明**：隔离桌面 `type` 在长串末尾偶发把最后一个字符送成 `x/z/l`（非游戏问题），导致最初几条聊天命令出现 `Expected integer`/`Expected whitespace...`（`client.log:228-233`、`command_history.txt` 中的 `1z0`/`1x0`/`l20`）；改用“`type` 前缀 + `Backspace` + `key` 逐键输入末字符”后命令全部正常执行。该现象仅为测试输入适配，日志中的 `Applied/Removed effect` 证明游戏真实接收并执行了命令。

## request/ack 与运行时状态
- 协议：state 写 `runtime=56a3a000-0000-4000-8000-000000000012`，按 `1 <session> <key> <id> <value>` 原子替换 `request`，轮询 `ack`（脚本 `/tmp/p123-12111/req.py`，不入库）。
- 完整记录见 `requests.json`；关键行：
  - 有 2 个效果时：`hudPotions 1 true` → `active 9486560826025`；
  - 同时 `hudTarget 3 true`→active、`hudKeystrokes 4 true`→active、`hudInventory 5 true`→active；`hudArrayList 2 true`→idle（此时无启用模块，符合语义；未作为本次重点）；
  - `hudPotions 6 false` → 面板从截图消失；`hudPotions 7 true`（Night Vision 仍在）→ `active`，面板恢复；
  - 清空全部效果后（`ack-final.txt`）：`1 ... hudPotions 7 true / idle 9632339887777`。
- **日志说明**：Fabric 1.21.11 复用共享 `HudPresenter`，其 `hudPotions` 状态通过 `probe/host/HudPresenter.java:190,579,589-592` 的 `runtime.runtime(RUNTIME_IDS[4], HudLayout.runtimeState(enabled, potions.size()>0))` 上报，不打印 `hud potions active=N` 这类计数日志（仅 Forge legacy 路径 `probe/forge189/HudOverlay.java` 有 `hud potions active=` 输出）；因此本版本的“效果计数”由 `hudPotions` ack（有内容 active / 无内容 idle）与 HUD 截图共同确认，`client.log` 中无 potion 计数日志行（检索 `Nocturne] hud` 0 行）。

## 日志检查（`client.log`，241 行）
- `module fault` 0、`FATAL` 0、`IllegalStateException` 0、`tick fault` 0、`NullPointerException` 0、`Settings must be used` 0、`Built probe jar` 0、`hud save failed` 0。
- 4 条 ERROR / 15 条 Exception 均为既有离线/环境告警：
  - `client.log:61-` 图标资源缺失 `NoSuchFileException`；
  - `client.log:82-` Narrator `libflite.so` 缺失；
  - `client.log:118-` 离线认证 `InvalidCredentialsException: Status: 401`；
  - `client.log:133-` Realms `SignedJWT` 解析失败；
  - `client.log:141-` `Failed to load translations for en_us from pack vanilla` 缺资源。
- 无产品模块 fault / tick fault / 渲染异常；HUD 全程正常刷新。

## 截图与证据文件
目录 `evidence/p12-hud-potions-12111-2027-01-02/`：
- `summary.md`（本文件）、`launch.json`、`client.log`、`latest.log`、`requests.json`、`ack-final.txt`、`command_history.txt`
- 关键截图：
  - `01-ingame.png`：进入世界初始 HUD（Potions 面板 `No effects`）
  - `02-hud-speed.png`：首个效果 `Speed 0:29`
  - `06-hud-two-effects.png`：**两个效果同时显示（Night Vision 2:00 / Speed 1:59）**
  - `08-hud-after-clear-speed.png`：清除 Speed 后仅剩 Night Vision
  - `09-hud-potions-disabled.png`：request 关闭 `hudPotions` 后面板消失
  - `10-hud-potions-restored.png`：重新开启后 Night Vision 面板恢复
  - `11-hud-after-clear-all.png`、`12-potions-panel-no-effects-zoom.png`：效果清空后 `No effects`（面板 idle）
  - 其余 `03/04/05/07` 为中间过程截图（含早期时长/单效果状态），不改变结论。
- 注：开启 night_vision 时部分截图中出现大块绿色/青色方块，为离线资源环境下药水粒子纹理渲染异常（环境/资源问题）；HUD Potions 面板文本仍正常，日志无产品异常。`09` 截图含该粒子伪影但不含 Potions 面板，`10`/`11` 面板正常。

## 收尾
- 已执行 `mcp-niri_cua_isolated desktop --action stop` → `{"state":"stopped","keep":false,...}`。
- `pgrep -af 'KnotClient|net.fabricmc.loader|nocturne-fabric-p00|minecraft'` 无输出，无残留游戏/测试进程。
- 未修改产品源码/测试/文档，未 commit/push。
