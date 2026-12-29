# Fabric 1.21.11 R4 整合真机验证(2026-12-29)

## 结论:PASS
- **构建**:`/tmp/nocturne-r4-host-12111/probe-12111.jar` → `/tmp/r4-host-12111/probe.jar`,**282651 B**,sha256 `b6c1abaf547b25b8e3aab04cafbf975f21d8f96dbc5cfd54d15f8693dbb3117b`(匹配);独立 `/tmp/r4-host-12111/save`(`reference-p00-20261219` 副本)+ 临时 state;缓存 `~/.cache/nocturne-fabric-p00/1.21.11`、`PROBE_QUICKPLAY=1`;未设 FRAMES/FIXTURE。
- **工具说明**:1.21.11 窗口在 Xwayland 下 XTEST 修饰符(`:`/`_`/`@`/Ctrl+V)失效;聊天命令用 `xdotool type` 安全字符 + `wchord` 输入 `:`/`_`;玩家目标用小写 `nocturnetest`。属测试输入工具限制。
- **场景**:Welcome→Continue 进入世界(初始 `0.5,4,0.5`),`click` 聚焦后 creative 建 y=100 石平台(40 块),chest `(0,102,2)`,Pig `(2.5,101,3.0)`,切 survival + resistance,`/time set day`;HUD 面板全开。

### 1. NameTag(开关/缩放):PASS
- ack:`names true`、`nameScale 16 150`、`names 17 false`、`names 18 true`、`nameScale 19 100`。
- `06-names-100.png`:实体可见单个青色 `Entity` 标签(未命名 Pig 显示 `Entity`;reference 中另有实体各自一个标签,非同一实体双画),无旧双画。
- `07-names-150.png`:`nameScale=150` 后标签明显更大;`08-names-off.png`:toast `Name Tags disabled`,实体无标签,HUD/Game 继续。
- 恢复 `names=true,nameScale=100`;无旧 WorldPresenter/legacy names 双路径日志。

### 2. Stealer(普通箱 diamond_sword + apple):PASS
- 箱子 `container.0=diamond_sword`、`container.1=apple`;`stealer=true` 右键:
  - `stealer enabled=true`
  - `stealer menu open rows=3 title=Chest chestCount=2 invCount=0`
  - `stealer chest slot=0 item=diamond_sword count=1` / `slot=1 item=apple count=1`
  - `stealer take slot=0 item=diamond_sword name=diamond_sword count=1 window=1`
  - `stealer take slot=1 item=apple name=apple count=1 window=1`
  - `stealer close reason=no_eligible chestCount=0 invCount=2`
  - ack `stealer 20 true | idle`;`09-stealer.png`:界面自动关闭,hotbar/HUD inventory 出现剑与苹果图标(快照更新);`stealer=false`(rev 21)。仅共享 `[Nocturne]` 单路径;无 confirm-mismatch/write_rejected/fault。

### 3. InvManager(排序 + HUD 快照):PASS
- `/clear nocturnetest` 后 `container.0 dirt5 / .9 dirt10 / .10 diamond5 / .11 dirt10 / .12 stone3`;`invManagerDelay=50`、`invManager=true`,按 E:
  - `invmanager plan moves=3 clicks=7 invCount=33`
  - `move index=1/3 clicks=2 slots=11,9`;`2/3 clicks=3 slots=12,10,12`;`3/3 clicks=2 slots=12,11`
  - `sorted moves=3 clicks=7 invCount=33`;`after slot=0 dirt5 / slot=9 dirt20 / slot=10 stone3 / slot=11 diamond5`;热键栏不变
  - `10-invmanager.png`:背包 GUI 显示合并/排序结果(dirt20/stone3/diamond5)、热键栏 dirt5;HUD inventory `5 | 20 3 5`。
  - 开界面时 `invManager=false` → `enabled=false`、`stop reason=disabled`(ack `invManager 24 false`);关闭背包。

### 4. 离世/重进:PASS
- Esc→Save and Quit to Title:日志 `left the game`、`Stopping server`;ack `invManager 24 false | not-ready`;重进同存档 `logged in ... at (0.5,101,0.5)`;日志仅 `killaura world changed`、`scaffold world changed`;无旧 target/plan/stealer 残留;ack `invManager 24 false | 12360785866641`;`13-rejoin.png`:HUD/背包快照、实体标签/Name Tags/ESP 列表恢复,无异常/双画。

## 日志/异常/清理
- 日志仅共享 `[Nocturne]` 单路径;无旧 names/StealerOverlay/Hud 双路径;`confirm-mismatch`/`write_rejected`/`fault` 0。
- `FATAL` 0、`world render unavailable` 0、无 `frames.jsonl`;`Exception` 27 为离线 auth/缓存缺 assets objects(`NoSuchFileException /assets/objects/...`)、旧 reference 存档 Forge 属性解码等既有环境告警,非产品异常。
- `request`/`ack`/`runtime`/`latency.jsonl`/`launch.json` 已保存;已停止游戏/隔离桌面(`state=stopped`),无 KnotClient 残留;未提交 git。

## 未覆盖/说明
- NameTag 使用未命名 Pig(显示 `Entity`),标签位置与 HUD Inventory 面板重叠/另有参考存档实体;未用自定义命名实体,未逐像素比较 100/150 大小。
- Stealer 仅普通箱双物品单次;未测大箱/末影箱/容量满/其他食物。
- 未测 RSHIFT GUI/焦点(本轮无 GUI),未测 RSHIFT/legacy `settings==null`;未改源码。
- 首次启动 reference 旧世界有 Forge 属性 decode 告警;已切当前 1.21.11 正常运行。

## 证据
`evidence/r4-host-2026-12-29/12111/`:
`summary.md`、`launch.log`、`launch.json`、`request`、`ack`、`runtime`、`latency.jsonl`、`06-names-100.png`、`07-names-150.png`、`08-names-off.png`、`09-stealer.png`、`10-invmanager.png`、`13-rejoin.png`。
