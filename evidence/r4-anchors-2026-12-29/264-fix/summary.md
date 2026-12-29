# R4 Fabric 26.4 最小重测(修复场景后,2026-12-29)

## 结论:PASS(核心 NameTag/Stealer/HUD 新鲜快照/离世重进均通过)
- **构建/启动**:`/home/liuyyx/.cache/nocturne-fabric-p00/26.4/probe.jar` → `/tmp/r4-264-fix/probe.jar`,**264503 B**,sha256 `9993c887a4a68ac9cd0a67e7dd55188900e98d960592a76a6341bd91392f6ef0`;`TEST_SAVE` 为 1.21.1 `reference-1.21.1` 副本升级到 26.4;`NOCTURNE_STATE=/tmp/r4-264-fix/state`、`PROBE_QUICKPLAY=1`;无 GUI;未设 `NOCTURNE_FRAMES`/`NOCTURNE_FIXTURE`。
- **安全出生/场景**:Welcome→Continue、升级确认→I Know What I'm Doing→Join Yes;日志 `NocturneTest joined the game`。先 `/gamemode creative NocturneTest` → `/tp NocturneTest 0.5 100 0.5 0 10` → `/fill 0 99 0 3 99 3 minecraft:stone` 成功(`Successfully filled 16 block(s)`),再放 chest `(0,101,2)`、Pig/Villager(y=100),最后切回 survival;未死亡。
- **Stealer(剑):PASS**
  - `stealer=true` 打开普通箱,日志:
    - `stealer enabled=true`
    - `stealer menu open rows=3 title=Chest chestCount=1 invCount=0`
    - `stealer chest slot=0 item=diamond_sword count=1`
    - `stealer take slot=0 item=diamond_sword name=diamond_sword count=1 window=1`
    - `stealer close reason=no_eligible chestCount=0 invCount=1`
  - ack `stealer 22 true | idle`;`06-stealer-sword.png` 显示 HUD inventory 面板新出现 sword 图标(新鲜快照已更新)。
- **Stealer(食物):PASS**
  - 空箱重开:`menu open chestCount=0 invCount=1` → `close reason=no_eligible`。
  - 放入 `baked_potato`:`menu open chestCount=1 invCount=1` → `stealer chest slot=0 item=baked_potato count=1` → `stealer take slot=0 item=baked_potato name=baked_potato count=1 window=3` → `close reason=no_eligible chestCount=0 invCount=2`;ack `idle`;`07-stealer-food.png` 显示 HUD inventory 两个图标(sword + baked_potato),热键栏同步。
- **NameTag:PASS**
  - 平台扩为 `-4..4/5` 后传送 Pig `(-1.5,100,2.5)`、Villager `(-2.8,100,3.0)` 至视野右侧;`14-names-100.png`:可见单个青色 `Pig` 标签(及 Villager),无旧双画;`15-names-off.png`:`Name Tags disabled` toast,标签全部消失;`16-names-150.png`:`Name Tags enabled x2` toast,`nameScale=150` 后 `Villager`/`Pig` 标签明显放大;`17-thirdperson.png` 已采集 F5 第三人称;最后恢复 `nameScale=100`。request/ack:`names true/false/true`、`nameScale 100/150/100` 全部接受。
  - 注:首次移动实体到 `(-1.5,100,4.0)` 超出原平台坠落后已扩平台重测;`10/11/12` 为无效前置截图,以 `14/15/16/17` 为准。
- **Host 新窗口/切世界/invalidate 未清空新鲜快照:PASS**
  - 同一进程内离世/重进与 Stealer 操作期间 HUD inventory 快照从 0→1→2 正确更新,未出现空快照/失效;日志无 `invalidateAll`/清理异常,`confirm-mismatch`/`write_rejected`/`fault` 0。
- **离世/重进:PASS**
  - Esc → `08-pause.png` → Save and Quit:日志 `Stopping server`、`NocturneTest left the game`,ack `stealer 23 false | not-ready`。
  - 重进同存档:19:43:48 `joined the game` at `(0.5,100,0.5)`;日志仅 `killaura world changed`、`scaffold world changed`,无旧 stealer plan/目标残留;ack `stealer 23 false | 4729731928902`;之后 NameTag 重测正常。
- **日志/清理**:`FATAL` 0、`world render unavailable` 0、无 `frames.jsonl`、bad 0;`Exception 40` 为离线 auth/Realms、缓存缺 assets 对象、narrator flite 等环境告警(非产品异常)。已 `pkill -f KnotClient` 并停止隔离桌面(`state=stopped`),`pgrep` 无残留;未提交 git。

## 未覆盖/说明
- 除 F5 截图外未做逐像素缩放/相机转动跟随对比;未用自定义命名实体。
- 未在本轮复测 InvManager(已由 `../264/summary.md` 首轮 PASS 覆盖);未测大箱/末影箱/容量满/多人 guard/手动 slot 冲突。
- Stealer 取物后立即自动关闭(HUD 正常);未测 stealer=false 后开箱不取等额外分支。

## 证据
`evidence/r4-anchors-2026-12-29/264-fix/`:
`summary.md`、`launch.log`、`launch.json`、`request`、`ack`、`runtime`、`latency.jsonl`、`01-names-100.png`、`02-names-off.png`、`03-names-150.png`、`04-thirdperson.png`、`05-names-100.png`、`06-stealer-sword.png`、`07-stealer-food.png`、`08-pause.png`、`08-worldlist.png`、`09-rejoin.png`、`10-names-100.png`、`11-names-off.png`、`12-names-150.png`、`13-thirdperson.png`、`14-names-100.png`、`15-names-off.png`、`16-names-150.png`、`17-thirdperson.png`。
