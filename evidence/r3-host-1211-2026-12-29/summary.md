# Fabric 1.21.1 ModuleRuntime 整合真机验证(2026-12-29)

## 结论:部分 PASS(核心 HUD/World/KillAura/Scaffold/InvManager/HUD 快照/重进 PASS;Stealer 对剑/苹果 FAIL)
- **构建**:`/tmp/nocturne-r3-integration2/fabric/1.21.1-probe.jar` → `/tmp/r3-host-1211/probe.jar`,**282539 B**,sha256 `21e9f8e9baa11f35786d86dc835af8d2c666afd1288f90e622da847483d93401`(核实匹配);独立 `/tmp/r3-host-1211/save`(reference-1.21.1 副本)、临时 state;`probe/fabric/run.sh ~/.cache/nocturne-fabric-p00/1.21.1`、`PROBE_QUICKPLAY=1`;无 FRAMES/FIXTURE。
- **启动/无重复调度**:Welcome→Continue 进世界;日志仅单一 `[Nocturne] killaura/scaffold/stealer/invmanager enabled=...` 与 `world feature` 输出,无旧 Overlay/EventBus 双路径;`world overlay registered` 等仅 1 次(无重复注册日志)。**HUD/World/NameTag:PASS** — `names=true`、`worldEsp=true`;`01-hud-world.png`/`08-rejoin.png` 可见 HUD、青色 `Entity` 标签与红色 ESP 框;`world feature names=true`、`world feature esp=true`。
- **KillAura:PASS** — survival 中召唤 Pig/Zombie,`02-killaura.png`;日志单一来源:
  - `killaura target id=300 category=ANIMAL health=10.0 ...`
  - `killaura damage id=300 health=9.0`→`8.0`→`7.6`→`6.1`;`killaura attack id=300 ...`
  - `killaura target id=664 category=MONSTER health=18.0 ...`;`damage id=664 health=17.6288`→`17.0288`→`16.0288`→`15.0288`(真实伤害)
  - 关闭后无继续目标/攻击。
- **Scaffold:PASS** — 站平台南缘 yaw0:`scaffold enabled=true`、`state=active`、`scaffold place x=0 y=100 z=5 slot=0 before=16 after=15 ok=true placed=1`(单次放置,`03-scaffold.png`)。
- **Stealer:FAIL(苹果/剑未取;石头可取的绑定根因)**
  - 箱子 `0,102,3` 放 `diamond_sword`(slot0)+`apple`(slot1);`stealer=true` 打开:
    - `menu open rows=3 title=Chest chestCount=2 invCount=15`
    - `chest slot=0 item=diamond_sword` / `slot=1 item=apple`
    - `close reason=no_eligible chestCount=2 invCount=15`;`chest-after` 两件仍在;无 take、无 fault/confirm-mismatch。
  - 替换 slot0 为 `stone` 后:`menu open ...` → `stealer take slot=0 item=stone name=stone count=1 window=2` → `close no_eligible chestCount=1 invCount=34`(石头成功,`04b-stealer-stone.png`)。
  - 根因线索:`probe/fabric/1.21.1/InventoryBindings.java` 构造 `InventoryCapabilities.Item` 仅传 `blockItem`,未填 `foodItem`/`gearKind`;而 `StealerBindings.itemView` 置 `explicitFlags=true`,导致 `StealerPresenter.kindOf` 走 `gearKindOf(empty)=OTHER`、`foodItem=false`,剑/苹果均判 `useful=false` 被跳过;方块的 `blockItem=true` 可被取。属 1.21.1 适配层缺陷(非 ModuleRuntime 调度)。
- **InvManager:PASS** — 背包 `slot0 dirt5`、`slot9 dirt10`、`slot10 diamond5`、`slot11 dirt10`、`slot12 stone3`;`invManagerDelay=50`、`invManager=true` 按 E:
  - `menu open invCount=33`;`plan moves=3 clicks=7`;`move 1/3 slots=11,9`、`2/3 slots=12,10,12`、`3/3 slots=12,11`;`sorted moves=3 clicks=7`;`after slot=0 dirt5 / slot=9 dirt20 / slot=10 stone3 / slot=11 diamond5`;热键栏不变;`05-invmanager.png` 背包/HUD inventory `5 | 20 3 5`。
  - 打开界面时 `invManager=false` → `enabled=false`、`stop reason=disabled`;无后续排序写入。
- **焦点/RSHIFT**:按 `Shift_R` 后无可见 GUI/日志变化(本轮未启动 overlay GUI 进程),截图 `06-rshift.png`;打开/关闭背包后模块继续(InvManager 在 gui 内运行完成、Stealer/World 正常);未覆盖真实 GUI overlay RSHIFT 菜单。
- **离世/重进:PASS** — Save and Quit:日志 `left the game`,ack `stealer 28 false | not-ready`;重进同存档 `logged in ... at (0.5,101,0.5)`;日志仅 `killaura world changed`/`scaffold world changed`,无旧 target/plan/stealer 残留;ack `stealer 28 false | 9207562228139`;`08-rejoin.png` HUD inventory `5 | 20 3 5`、Name Tags/ESP 正常。
- **日志/清理**:`FATAL` 0、`bad`(confirm-mismatch/write_rejected/fault) 0、`world render unavailable` 0、无 `frames.jsonl`;日志仅 `[Nocturne]` 单路径,无旧 `StealerOverlay` 双写。`request`/`ack`/`runtime`/`latency.jsonl`/`launch.json` 已保存;已停止游戏/隔离桌面,无残留;未提交 git。

## 未覆盖/说明
- Stealer 的 `diamond_sword`/`apple` 因上述显式标志缺陷未通过;仅以 `stone` 证明 Stealer 取物/关闭链路可运行;未修改源码(未提交)。
- KillAura 测试前 Zombie 在等待请求期间击杀玩家一次(测试流程问题),重生后加 resistance 再测成功;不影响产品日志。
- RSHIFT GUI overlay 未启动 GUI 进程,仅验证按键无异常与背包开闭后模块继续;F7 未测。
- 未测大箱/末影箱/容量满/多人 guard/legacy `settings==null`;未逐一逐像素核对 ESP 框颜色。

## 证据
`evidence/r3-host-1211-2026-12-29/`:
`summary.md`、`launch.log`、`launch.json`、`request`、`ack`、`runtime`、`latency.jsonl`、`00-start.png`、`00-ingame.png`、`01-hud-world.png`、`02-killaura.png`、`03-scaffold.png`、`04-stealer.png`、`04b-stealer-stone.png`、`05-invmanager.png`、`06-rshift.png`、`07-pause.png`、`07-main.png`、`07-worldlist.png`、`08-rejoin.png`。
