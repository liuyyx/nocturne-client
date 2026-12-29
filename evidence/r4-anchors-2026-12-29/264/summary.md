# R4 Fabric 26.4 冒烟真机验证(2026-12-29)

## 结论:部分 PASS(InvManager 核心通过;NameTag 可见/缩放与 Stealer 取物未完成,见面说明)
- **构建/启动**:`~/.cache/nocturne-fabric-p00/26.4/probe.jar` 复制到 `/tmp/r4-264/probe.jar`(**264503 B**,sha256 `9993c887a4a68ac9cd0a67e7dd55188900e98d960592a76a6341bd91392f6ef0`,与预期一致);`TEST_SAVE` 为 26.3 测试存档副本,升级 26.3→26.4;`NOCTURNE_STATE=/tmp/r4-264/state`、`PROBE_QUICKPLAY=1`;无 GUI;未设 `NOCTURNE_FRAMES`/`NOCTURNE_FIXTURE`。
- **启动/进世界:PASS** —— Welcome→Continue、升级确认→I Know What I'm Doing→Join Yes;日志 `NocturneTest joined the game`;HUD(Target/Potions/Name Tags/Menu/Inventory/Keystrokes)正常显示;`00-start.png`、`00-ingame.png`。
- **NameTag(冒烟):FAIL/未完成可见验证** —— state/request `names=true`、`nameScale=100→150→100` 均被接受(`names 27 true`、`nameScale 28 100`、`nameScale 29 150`),HUD Name Tags 面板存在;但首次运行玩家位于世界出生点附近无可见生物;第二次重开把玩家 tp 到 `(0.5,101,0.5)`(该副本该处无平台)导致摔死,`05-names-100.png`/`06-names-150.png` 仅捕获死亡界面,**未取得可见实体标签及缩放变化截图**(无旧双画/旧 names 路径日志异常)。第三人称跟随未测。
- **Stealer(冒烟):FAIL/未完成取物** —— `stealer=true` 启用/禁用正常(`stealer enabled=true/false`),但两次尝试均未产生 `stealer menu open/take/close`:`00` 首次玩家不在箱子附近且 `setblock` 前该处非容器;重开后在死亡界面执行 `setblock`/右键无效;ack 仅显示 `stealer enabled | idle`,无 `confirm-mismatch`/`write_rejected`/`fault`。未验证 26.4 Stealer 取物及 `close no_eligible`。
- **InvManager(冒烟):PASS** —— 首次进世界(feature 模式,玩家存活)用 `/item replace entity @s container.*` 摆 `hotbar.0=dirt5`、`slot9=dirt10`、`slot10=diamond5`、`slot11=dirt10`、`slot12=stone3`;`invManagerDelay=50`、`invManager=true` 打开背包:
  - `invmanager menu open invCount=33`
  - `before slot=0 dirt:0 count=5 / slot=9 dirt:0 count=10 / slot=10 diamond:0 count=5 / slot=11 dirt:0 count=10 / slot=12 stone:0 count=3`
  - `plan moves=3 clicks=7 invCount=33`
  - `move index=1/3 clicks=2 slots=11,9`;`2/3 clicks=3 slots=12,10,12`;`3/3 clicks=2 slots=12,11`
  - `sorted moves=3 clicks=7 invCount=33`;`clean invCount=33`;`after` 合并/排序输出为 dirt20/stone3/diamond5(完整 tail 见 launch.log)
  - 截图 `04-invmanager.png`;ack `invManager 25 true | active`。随后 `invManager=false` 已请求(未打印 stop 日志,列为未逐项核对)。
- **Host 切世界/清理/日志**:26.4 重开同存档日志 `killaura world changed`/`scaffold world changed`,无 `invalidateAll`/清空新鲜观察异常、无 invalidate/take 错误;`confirm-mismatch`/`write_rejected`/`fault` 0;`FATAL` 0;`world render unavailable` 0;无 `frames.jsonl`。`Exception 37` 均为离线 Realms/auth、缓存缺 `assets/objects/80/8030...`、narrator flite 等既有环境告警,非产品功能异常。
- **离世/重进与 Stealer 回归:未覆盖** —— 26.4 未执行 Save and Quit→重进;因第二次重开场景失败未覆盖 26.4 Stealer 取物与离世清理(26.3 已覆盖,见 `../263/summary.md`)。

## 清理
- 两次 26.4 运行后均已 `pkill -f KnotClient` 并停止隔离桌面(`{"state":"stopped","keep":false}`);`pgrep -af KnotClient` 无残留;未提交 git。

## 证据
`evidence/r4-anchors-2026-12-29/264/`:
`summary.md`、`launch.log`、`launch2.log`、`launch.json`、`launch2.json`、`request`、`ack`、`runtime`、`latency.jsonl`、`00-start.png`、`00-ingame.png`、`01-names-100.png`、`02-names-150.png`、`03-stealer.png`、`04-invmanager.png`、`05-names-100.png`、`06-names-150.png`、`07-stealer-2.png`。
