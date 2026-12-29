# R4 Fabric 26.3 全量真机验证(2026-12-29)

## 结论:核心 PASS(NameTag 视觉样本部分受限;细节见未覆盖)
- **构建**:`~/.cache/nocturne-fabric-p00/26.3/probe.jar` 复制到 `/tmp/r4-263/probe.jar`(**264480 B**,sha256 `9225a4dd35b9b12e40240e6dea56a6402c785f7fad07fa4d19a437f43c2d4593`,与预期一致);jar 含 `nocturne/Host.class`、`HudBindings`、`InventoryRuntime` 等共享类。测试用 1.21.1 `reference-1.21.1` 副本升级到 26.3;`NOCTURNE_STATE=/tmp/r4-263/state`、`TEST_SAVE=/tmp/r4-263/save`、`PROBE_QUICKPLAY=1`;无 GUI;未设 `NOCTURNE_FRAMES`/`NOCTURNE_FIXTURE`。Welcome→Continue、升级确认→I Know What I'm Doing、Join→Yes。
- **NameTag(R1):部分 PASS(标签可见/无旧双画;Pig 样本被箱子遮挡)**
  - 日志/ack:`names true/false/true`、`nameScale 100→150→100` 全部接受;HUD Name Tags 面板默认开启。
  - 自建 y=100 平台、Pig/Villager 于前方;`01-names-100.png` 可见单个绿色/青色 `Villager` 标签(部分位于 HUD 下方),无旧 WorldPresenter 重复标签;`names=false`(`02-names-off.png`)后标签消失;`names=true,nameScale=150`(`03-names-150.png`)、第三人称 F5(`04-thirdperson.png`)、恢复 100(`05-names-100.png`)已采集。Pig 位于箱子后方被遮挡,未逐像素核对缩放大小/第三人称跟随;未用自定义命名实体。
- **Stealer(含食物分类):PASS**
  - 箱子 `(0,102,2)` 放 `diamond_sword`(slot0)、`apple`(slot1)、`baked_potato`(slot2)、`potato`(slot3);`stealer=true` 打开普通箱,日志:
    - `stealer menu open rows=3 title=Chest chestCount=4 invCount=0`
    - `stealer chest slot=0 item=diamond_sword` / `slot=1 item=apple` / `slot=2 item=baked_potato` / `slot=3 item=potato`
    - `stealer take slot=0..3 ... window=2`(4 件全部取走)
    - `stealer close reason=no_eligible chestCount=0 invCount=4`
  - ack `stealer 50 true | idle`。`baked_potato`/`potato` 被识别为可取物品并实际 take(日志无单独 `kind=food` 字段,以 take 行为确认食物分类生效);`06-stealer-food.png` 为取完后的界面。
  - 另一次空箱开启:`menu open chestCount=0` → `close reason=no_eligible chestCount=0 invCount=0`。
- **InvManager:PASS**
  - 生存背包 `hotbar.0=dirt×5`、`slot9=dirt×10`、`slot10=diamond×5`、`slot11=dirt×10`、`slot12=stone×3`;`invManagerDelay=50`、`invManager=true` 打开背包:
    - `invmanager menu open invCount=33`
    - `invmanager before slot=0 dirt:0 count=5 / slot=9 dirt:0 count=10 / slot=10 diamond:0 count=5 / slot=11 dirt:0 count=10 / slot=12 stone:0 count=3`
    - `invmanager plan moves=3 clicks=7 invCount=33`
    - `move index=1/3 clicks=2 slots=11,9`;`2/3 clicks=3 slots=12,10,12`;`3/3 clicks=2 slots=12,11`
    - `sorted moves=3 clicks=7 invCount=33`;`clean invCount=33`
    - `after slot=0 dirt:0 count=5 / slot=9 dirt:0 count=20 / slot=10 stone:0 count=3 / slot=11 diamond:0 count=5`(热键栏不变)
  - `07-invmanager-sorted.png` HUD inventory 确认快照 `5 | 20 3 5`;打开界面期间 `invManager=false` → `invmanager enabled=false`、`invmanager stop reason=disabled`(`08-invmanager-disabled.png`);ack `active`→false。
- **离世/重进:PASS**
  - Esc → `09-pause.png` → Save and Quit:日志 `NocturneTest left the game`、`Stopping server`,ack `invManager 54 false | not-ready`。
  - 重进同存档:19:33:43 `joined the game` at `(0.5,101,0.5)`;日志仅 `killaura world changed`、`scaffold world changed`,无旧 invManager plan/stealer 残留;ack `invManager 54 false | 4123410775708`;`10-rejoin.png` HUD 仍显示 inventory `5 | 20 3 5`(确认快照/存档物品无旧残留)。
- **共享路径/异常**:日志均来自共享 `[Nocturne] stealer/invmanager` 格式与 HUD inventory 快照,无旧 `StealerOverlay`/旧 names 双路径日志;`confirm-mismatch`/`write_rejected`/`fault` 0;`FATAL` 0;`world render unavailable` 0;无 `frames.jsonl`。`Exception 36` 为离线服务/资产缺失/ narrator flite 等既有告警(本缓存缺 `assets/objects/80/8030...`、离线 auth/Realms),非产品功能异常。

## 未覆盖/说明
- 26.3 首次 `chat` 辅助脚本 BackSpace 误删命令末字符导致 `/gamemode creative @s` 失败,玩家摔死;修正 helper 后重生/重建平台完成场景。`/difficulty 0` 在 26.3 参数语法不符仅报错;`/replaceitem` 已不适用,改用 `/item replace block/entity ... with ...`。
- NameTag 的 Pig 标签被箱子遮挡,仅 Villager 标签可见(且部分在 HUD 下);`nameScale=150` 缩放大小与 F5 相机跟随未逐像素比对;未测自定义命名实体。
- 26.3 普通箱/食物分类仅单次样本(sword/apple/baked_potato/potato);未测大箱、末影箱、容量满、手动槽位冲突/跨窗口 A→B invalidation 实时构造。
- 无 GUI overlay(`NOCTURNE` state/request 方式);未测 GUI 设置面板联动。

## 证据
`evidence/r4-anchors-2026-12-29/263/`:
`summary.md`、`launch.log`、`launch.json`、`request`、`ack`、`runtime`、`latency.jsonl`、`00-load.png`、`00-after-continue.png`、`00-upgrade2.png`、`00-ingame.png`、`00-death.png`、`01-names-100.png`、`02-names-off.png`、`03-names-150.png`、`04-thirdperson.png`、`05-names-100.png`、`06-stealer-food.png`、`07-invmanager-sorted.png`、`08-invmanager-disabled.png`、`09-pause.png`、`10-rejoin.png`。
