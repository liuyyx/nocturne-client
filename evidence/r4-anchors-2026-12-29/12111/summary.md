# Fabric 1.21.11 R1/R2 接入真机验证(2026-12-29)

## 结论:PASS
- **构建**:`/tmp/nocturne-r3-integration2/fabric/1.21.11-probe.jar` → `/tmp/r3-host-12111/probe.jar`,**278514 B**,sha256 `24feef979858220e25af478ac5ed90427c4523dc74710a4d655886734f1696db`(匹配);独立 `/tmp/r3-host-12111/save`(`reference-p00-20261219` 副本)、临时 state;缓存 `~/.cache/nocturne-fabric-p00/1.21.11`、`PROBE_QUICKPLAY=1`;无 FRAMES/FIXTURE。Welcome→Continue 进入世界(初始 `0.5,4,0.5`),建 y=100 平台(石 40 块)后完成场景。
- **工具说明**:1.21.11 窗口在 Xwayland 下 XTEST 修饰符(`:`/`_`/`@`/Ctrl+V)无效,聊天命令改用 `xdotool type` + `wchord` 输入 `:`/`_`(命令 `wchord colon`/`underscore`);玩家目标使用大小写不敏感 `nocturnetest`。属测试输入工具限制,非产品异常。

### 1. NameTag(R1):PASS
- state/request `names true`→`false`→`true`、`nameScale 100`→`150`→`100` 均接受(ack `names 48 true`、`nameScale 49 100`、`nameScale 50 150`、`names 51 false`、`names 52 true`、`nameScale 53 100`)。
- 自建 y=100 平台,前右方 Pig(未命名显示 `Entity` 单标签,非双画):
  - `06-names-100.png`:单个青色 `Entity` 标签(+HUD)。
  - `07-names-150.png`:放大后单个标签(标签位于 HUD Inventory 面板附近,幅度目视有限)。
  - `08-names-off.png`:toast `Name Tags disabled`,Pig 无标签(HUD 正常)。
  - `names=true` 恢复、`nameScale=100`;`05-thirdperson.png` 已采集 F5 第三人称。
  - 无旧 WorldPresenter/legacy names 双画、无双路径日志;仅共享 `[Nocturne]` 输出。
- 注:该 reference 存档已有若干实体/旧 Forge 属性解码告警;环境异常见后。

### 2. Stealer(R2):PASS
- 箱子 `(0,102,2)` 放 `diamond_sword`(slot0)+`apple`(slot1);`stealer=true`,tp 至 `0.5,101,0.5` 朝箱右键:
  - `stealer enabled=true`
  - `stealer menu open rows=3 title=Chest chestCount=2 invCount=0`
  - `stealer chest slot=0 item=diamond_sword count=1` / `slot=1 item=apple count=1`
  - `stealer take slot=0 item=diamond_sword name=diamond_sword count=1 window=1`
  - `stealer take slot=1 item=apple name=apple count=1 window=1`
  - `stealer close reason=no_eligible chestCount=0 invCount=2`
  - ack `stealer 54 true | idle`;`09-stealer.png`:界面自动关闭,hotbar 出现 apple、HUD inventory 显示 sword+apple 图标(确认快照更新)。
  - `stealer=false`(ack `stealer 55 false`)。
- 仅 `StealerBindings`/共享 `[Nocturne] stealer` 单路径输出;无 `confirm-mismatch`/`write_rejected`/`fault`。

### 3. InvManager(R2):PASS
- `/clear nocturnetest` 后 `container.0=dirt×5`、`container.9=dirt×10`、`container.10=diamond×5`、`container.11=dirt×10`、`container.12=stone×3`;`invManagerDelay=50`、`invManager=true`,按 E 打开背包:
  - `invmanager menu open invCount=33`
  - `invmanager plan moves=3 clicks=7 invCount=33`
  - `move index=1/3 clicks=2 slots=11,9`;`2/3 clicks=3 slots=12,10,12`;`3/3 clicks=2 slots=12,11`
  - `sorted moves=3 clicks=7 invCount=33`;`after slot=0 dirt:0 count=5 / slot=9 dirt:0 count=20 / slot=10 stone:0 count=3 / slot=11 diamond:0 count=5`;热键栏不变
  - `10-invmanager.png`:排序后背包 dirt20/stone3/diamond5;HUD inventory `5 | 20 3 5`。
  - 打开期间 `invManager=false` → `enabled=false`、`stop reason=disabled`(ack `invManager 58 false`);关闭背包。
- 仅共享 `InvManagerBindings` 输出。

### 4. 离世/重进:PASS
- Esc→Save and Quit to Title:日志 `left the game`、`Stopping server`;ack `invManager 58 false | not-ready`;`12-main.png`、`12-worldlist.png` 正常中文/英文混合菜单。
- 重进同存档:21:05:16 `logged in ... at (0.5,101,0.5)`;日志仅 `killaura world changed`、`scaffold world changed`;无旧 target/plan/stealer 残留;ack `invManager 58 false | 9614035209057`。
- `13-rejoin.png`:HUD inventory 仍 `5 | 20 3 5`,Name Tags 面板恢复,单个青色 `Entity` 标签可见(无双画),Pig/平台/箱子保留。

## 日志/异常/清理
- 日志仅共享 `[Nocturne]`/`Bindings`/`Presenter` 输出;无旧 names/StealerOverlay/Hud 双路径;`confirm-mismatch`/`write_rejected`/`fault` 0。
- `FATAL` 0、`world render unavailable` 0、无 `frames.jsonl`。`Exception 27` 为离线 auth/缓存缺 assets objects(`NoSuchFileException /assets/objects/...`)、旧 reference 存档 `forge.nameTagDistance` 属性解码等环境告警;非本轮产品异常。
- `request`/`ack`/`runtime`/`latency.jsonl`/`launch.json` 已保存;已停止游戏/隔离桌面(`state=stopped`),无 KnotClient 残留;未提交 git。

## 未覆盖/说明
- NameTag 使用未命名 Pig,显示 `Entity` 而非 `Pig`;`nameScale=150` 标签与 HUD Inventory 面板重叠,缩放幅度仅目视可辨;未用自定义命名实体,未测其他生物/多实体遮挡。
- Stealer 仅普通箱双物品(剑+苹果)、单次样本;未测大箱/末影箱/容量满/其他食物。
- 未测 RSHIFT 焦点(本轮为 R1/R2 接入验证,无 GUI overlay);未测 InvManager 手动冲突/跨窗口。
- `xdotool`/clipboard 在 1.21.11 Xwayland 修饰符失效,使用 wchord 规避;首轮命令因输入工具把 `:` 打成 `;` 未执行,已重做并保留正确证据(`06`-`13`)。

## 证据
`evidence/r4-anchors-2026-12-29/12111/`:
`summary.md`、`launch.log`、`launch.json`、`request`、`ack`、`runtime`、`latency.jsonl`、`00-start.png`、`00-ingame.png`、`01-names-100.png`、`02-names-150.png`、`03-names-off.png`、`04-names-100.png`、`05-thirdperson.png`、`06-names-100.png`、`07-names-150.png`、`08-names-off.png`、`09-stealer.png`、`10-invmanager.png`、`11-pause.png`、`12-main.png`、`12-worldlist.png`、`13-rejoin.png`。
