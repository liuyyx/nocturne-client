# P12.3 容器协作边界真机补测(2026-12-29)

## 结论:PASS(窗口 A→B 切换与 InvManager 快速关闭/重开;手动拖槽竞态未覆盖)
- **构建**:
  - Forge 1.8.9:`/tmp/nocturne-r3-host-forge2/nocturne-probe-forge.jar` → `/tmp/p12-forge/game/mods/nocturne-probe.jar`,**431720 B**,sha256 `7297af85824cc438b5452d001d033a32fba12ab9bcbd3ee4c4d4cc79b90b2ec5`(匹配);独立 game/state/存档副本(Reference 平台),无 GUI overlay;未设 FRAMES/FIXTURE/STEALER/KA。
  - Fabric 1.21.1:`/tmp/nocturne-r3-1211-fix2/fabric/1.21.1-probe.jar` → `/tmp/p12-1211/probe.jar`,**282988 B**,sha256 `0448855877a621ccd9fc149961d5a732f4cffb91de2d963164770f3a47face02`(匹配);独立 save(reference-1.21.1 副本)/state;`probe/fabric/run.sh ~/.cache/nocturne-fabric-p00/1.21.1`、`PROBE_QUICKPLAY=1`;未设 FRAMES/FIXTURE。
- 两个宿主测试场景均为 y=100 石平台、相邻间隔 1 格的两只独立单箱 A/B(不形成大箱),A 放 `diamond_sword`、B 放 `apple`;玩家分别对准 A/B。

### 1. Forge 1.8.9 A→B 窗口切换:PASS
- A 箱 x=-455,z=-1331(slot0 diamond_sword);B 箱 x=-453,z=-1331(slot0 apple)。
- `stealer=true` 开 A:
  - `stealer menu open rows=3 title=Chest ke...`(实际 key=container.chest)` chestCount=1 invCount=33`
  - `stealer chest slot=0 item=sworddiamond count=1`(Forge 1.8.9 legacy rawName 归一化为 `sworddiamond`,热键栏实际获得 Diamond Sword)
  - `stealer take slot=0 item=sworddiamond name=sworddiamond count=1 window=3`
  - 0.25s 内立即 Esc 关闭 A:`stealer stop reason=screen_closed chestCount=1 invCount=34`;`chest-after slot=0 item=sworddiamond count=1`(关闭瞬间快照未刷新,实际已入包 invCount=34;无后续 A 重复 take/写入)
- 立即 tp 对准 B 右键:
  - `stealer menu open rows=3 title=Chest key=container.chest chestCount=1 invCount=34`
  - `stealer chest slot=0 item=apple count=1`
  - `stealer take slot=0 item=apple name=apple count=1 window=4`
  - `stealer close reason=no_eligible chestCount=0 invCount=35`
  - `forge-01-ab-switch.png`:热键栏有 apple + sword,HUD inventory 两件图标更新;窗口 A 无跨窗口二次 take,无 `confirm-mismatch`/`write_rejected`/`fault`。
- ack `stealer 2/4 true | idle`;`stealer=false`(rev 3/5)。

### 2. Forge 1.8.9 InvManager 快速关闭/重开:PASS(快速关闭取消计划)
- 设置 `invManagerDelay=500`(Settings 允许范围 20..500;首次误填 1000 被拒为测试输入错误,日志 `invManagerDelay out of range`);打开主背包,0.22s 后立即按 E 关闭:
  - `invmanager menu open invCount=33`;`before slot=0/9/10/11/12 ...`
  - `invmanager stop reason=screen_closed moves=0`(**未执行任何 move,取消计划,无写入**)
- 改 `invManagerDelay=50` 重开背包:
  - 出现一次快速切换遗留的 `stop reason=screen_closed moves=0` 后,新窗口重新规划:
  - `invmanager plan moves=3 clicks=7 invCount=33`
  - `move index=1/3 clicks=2 slots=11,9`;`2/3 clicks=3 slots=12,10,12`;`3/3 clicks=2 slots=12,11`
  - `sorted moves=3 clicks=7`;`after slot=0 dirt5 / slot=9 dirt20 / slot=10 stone3 / slot=11 diamond5`;`forge-02-invmanager.png`。
- 无手动槽位点击/Shift 点击覆盖测试(见未覆盖);无 `confirm-mismatch`/`fault`/死循环;关闭后 `stop reason=disabled`(rev 9)。

### 3. Fabric 1.21.1 A→B 窗口切换:PASS
- A 箱 `(0,102,2)` diamond_sword;B 箱 `(2,102,2)` apple;`stealer=true` 开 A:
  - `stealer menu open rows=3 title=Chest chestCount=1 invCount=0`
  - `stealer chest slot=0 item=diamond_sword count=1`
  - `stealer take slot=0 item=diamond_sword name=diamond_sword count=1 window=1`
  - `stealer close reason=no_eligible chestCount=0 invCount=1`(A 自动关闭后立即对准 B)
- 立即对准 B 右键:
  - `stealer menu open rows=3 title=Chest chestCount=1 invCount=1`
  - `stealer chest slot=0 item=apple count=1`
  - `stealer take slot=0 item=apple name=apple count=1 window=2`
  - `stealer close reason=no_eligible chestCount=0 invCount=2`
  - `fabric-01-ab-switch.png`:热键栏 apple + sword、HUD inventory 两件图标;A 无后续写入/重复 take;无 `confirm-mismatch`/`write_rejected`/`fault`。
- ack `stealer 15 true | idle`;`stealer=false`(rev 16)。

### 4. Fabric 1.21.1 InvManager 快速关闭/重开:PASS
- `invManagerDelay=500`、`invManager=true`;按 E 打开后 0.22s 立即关闭:
  - `invmanager menu open invCount=33`;`before slot=0/9/10/11/12 ...`
  - `invmanager stop reason=screen_closed moves=0`(计划取消,无 move)
- 改 `invManagerDelay=50` 重开:出现一次 `stop reason=screen_closed moves=0` 后,新窗口重新规划并完成:
  - `invmanager plan moves=3 clicks=7 invCount=33`
  - `move index=1/3 clicks=2 slots=11,9`;`2/3 clicks=3 slots=12,10,12`;`3/3 clicks=2 slots=12,11`
  - `sorted moves=3 clicks=7 invCount=33`;`after slot=0 dirt5 / slot=9 dirt20 / slot=10 stone3 / slot=11 diamond5`;`fabric-02-invmanager.png`
- 关闭后 `disabled`/`stop reason=disabled`(rev 20);无用户手动改动被覆盖测试(见未覆盖);无 `confirm-mismatch`/`fault`/死循环。

## 日志/异常/清理
- 两宿主日志仅共享 `[Nocturne]`/`Bindings` 单路径;无旧 names/StealerOverlay/Hud 双路径;`confirm-mismatch`/`write_rejected`/`fault`/`invalidateAll` 0(Forge bad 过滤仅误匹配 `hud layout loaded defaults`)。
- Forge:`FATAL` 0、`world render unavailable` 0、无 `frames.jsonl`;`Exception` 2 均为本测试故意探测的 `invManagerDelay out of range`(1000 超范围),非产品异常。
- Fabric:`FATAL` 0、`world render unavailable` 0、无 `frames.jsonl`;`Exception` 19 为离线 auth/缓存缺 assets objects(`/assets/objects/...`)等既有环境告警,非产品异常。
- 已保存两宿主 `request/ack/runtime/latency/launch` 与截图;已停止游戏/隔离桌面(`state=stopped`),无 KnotClient/launchwrapper 残留;未提交 git。

## 未覆盖/说明
- **手动介入未执行**:InvManager 计划在 500ms 延迟下于快速关闭时 `moves=0` 被取消;未能在计划执行间隙用鼠标点击/Shift 点击移动槽位并验证“不覆盖用户手动改动”;已测替代场景为“快速关闭重开”→取消旧计划并重算,无覆盖/错误。
- 未测 A→B 在**同一 tick 确认未完成**时通过外部强制窗口切换(实际 A 已 take 并关闭/快速 Esc;无跨窗口二次写/no_eligible 丢物);未测大箱/末影箱/容量满/手动拖槽。
- Forge 1.8.9 legac rawName 记录为 `sworddiamond`(日志命名归一化),实际物品为 Diamond Sword,不影响 take/HUD;未修改源码。
- 未设 FRAMES/FIXTURE;未启动 GUI overlay。

## 证据
`evidence/p12-window-switch-2026-12-29/`:
`summary.md`、`forge-client.log`、`fabric-launch.log`、`forge-01-ab-switch.png`、`forge-02-invmanager.png`、`fabric-01-ab-switch.png`、`fabric-02-invmanager.png`、`forge-request`/`forge-ack`/`forge-runtime`/`forge-latency.jsonl`/`forge-launch.json`、`fabric-request`/`fabric-ack`/`fabric-runtime`/`fabric-latency.jsonl`/`fabric-launch.json`。
