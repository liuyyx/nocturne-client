# Fabric 1.21.1 Stealer 修复复测(2026-12-29)

## 结论:部分 PASS(剑取物修复 PASS;apple 仍被 no_eligible 跳过,Stealer 双物品要求 FAIL)
- **构建**:`/tmp/nocturne-r3-1211-fix/fabric/1.21.1-probe.jar` → `/tmp/r3-host-1211-fix/probe.jar`,**283008 B**,sha256 `fefc05336ae706d3e9886b4cbecdfd134596e56fa2dbe4e81a85583a6ba001a8`(匹配);独立 `/tmp/r3-host-1211-fix/save`(reference-1.21.1 副本)、临时 state;`probe/fabric/run.sh ~/.cache/nocturne-fabric-p00/1.21.1`、`PROBE_QUICKPLAY=1`;无 FRAMES/FIXTURE。
- **场景**:Welcome→Continue 进世界后 creative 建 y=100 石平台(49 块),chest `(0,102,3)`,玩家 `(0.5,101,0.5)` yaw0 pitch0;切 survival + resistance;HUD 面板开启。

### 1. Stealer(普通箱 diamond_sword + apple):FAIL(仅 sword 通过)
- 箱子放 `diamond_sword`(slot0)+`apple`(slot1);`stealer=true` 右键打开:
  - 日志出现**两次** `stealer menu open rows=3 title=Chest chestCount=2 invCount=0`(同物品重复 menu open,提示 menu identity 每 tick 变化/模型重置)
  - `stealer chest slot=0 item=diamond_sword count=1` / `slot=1 item=apple count=1`
  - `stealer take slot=0 item=diamond_sword name=diamond_sword count=1 window=1`(**剑修复成功**)
  - 立即 `stealer close reason=no_eligible chestCount=1 invCount=1`;`stealer chest-after slot=1 item=apple count=1`(**apple 未取,箱子仍有 1 件,背包仅 1 件**)
  - `01-stealer.png`:界面自动关闭,hotbar/HUD 仅 diamond_sword。
- 二次只开 apple 箱(chestCount=1,仅 slot1 apple):
  - 两次 `stealer menu open rows=3 title=Chest chestCount=1 invCount=1`
  - `stealer close reason=no_eligible chestCount=1 invCount=1`;**无 take,apple 仍在箱中**(`01b-stealer-apple.png`)。
- 结论:该修复 jar 让 `diamond_sword`(gearKind) 可取,但 `apple` 仍被判定 `useful=false`(Fabric 1.21.1 `InventoryBindings.Item` 仍未填 `foodItem` 或 `StealerBindings.itemView` explicitFlags 与 food 标志不一致);且出现重复 `menu open`。未提交源码修复。
- `stealer=false` 已恢复;无 fault/confirm-mismatch/write_rejected。

### 2. InvManager:PASS
- `/clear @s` 后 `container.0 dirt5 / container.9 dirt10 / container.10 diamond5 / container.11 dirt10 / container.12 stone3`;`invManagerDelay=50`、`invManager=true`,按 E:
  - `invmanager menu open invCount=33`
  - `plan moves=3 clicks=7 invCount=33`
  - `move index=1/3 clicks=2 slots=11,9`、`2/3 clicks=3 slots=12,10,12`、`3/3 clicks=2 slots=12,11`
  - `sorted moves=3 clicks=7 invCount=33`;`after slot=0 dirt5 / slot=9 dirt20 / slot=10 stone3 / slot=11 diamond5`;热键栏不变
  - `02-invmanager.png`:GUI 内 dirt20/stone3/diamond5、热键栏 dirt5;HUD inventory `5 | 20 3 5`(确认快照更新)。
  - 打开期间 `invManager=false` → `enabled=false`、`stop reason=disabled`;关闭背包。

### 3. 离世/重进:PASS
- Esc→Save and Quit:日志 `left the game`、`Stopping server`;ack `invManager 21 false | not-ready`;主菜单→Singleplayer→Reference→Play。
- 重进:21:14:19 `logged in ... at (0.5,101,0.5)`;日志仅 `killaura world changed`、`scaffold world changed`,无旧 target/plan/stealer 残留;ack `invManager 21 false | 10156427411362`;`03-rejoin.png` HUD inventory 仍 `5 | 20 3 5`(hotbar dirt5),无残留。

## 日志/异常/清理
- 日志仅共享 `[Nocturne]`/`Bindings` 单路径,无旧 names/StealerOverlay/Hud 双路径;bad(confirm-mismatch/write_rejected/fault) 0。
- `FATAL` 0、`world render unavailable` 0、无 `frames.jsonl`;`Exception` 计数未逐项列(启动/离线资源告警为既有环境项);无产品异常/崩溃。
- `request`/`ack`/`runtime`/`latency.jsonl`/`launch.json` 已保存;已停止游戏/隔离桌面(`state=stopped`),无 KnotClient 残留;未提交 git。

## 未覆盖/说明
- Stealer 双物品只完成 sword 修复验证;apple 单独复测仍不取(明确 FAIL);未尝试其他 food/gear 物品或大箱/末影箱/容量满。
- 未测 RSHIFT GUI/焦点;未测手动槽位冲突/多人 guard。
- 1.21.1 NameTag 本轮未复测(前轮已 PASS,未改动相关)。

## 证据
`evidence/r3-host-1211-2026-12-29/fix/`:
`summary.md`、`launch.log`、`launch.json`、`request`、`ack`、`runtime`、`latency.jsonl`、`01-stealer.png`、`01b-stealer-apple.png`、`02-invmanager.png`、`03-rejoin.png`。
