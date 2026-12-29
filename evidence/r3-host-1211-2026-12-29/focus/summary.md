# Fabric 1.21.1 overlay/GUI 焦点补测(2026-12-29)

## 结论:PASS(overlay 显示/隐藏、设置切换 request/ack、游戏不暂停、焦点恢复、重进均通过)
- **构建**:`/tmp/nocturne-r3-1211-fix2/fabric/1.21.1-probe.jar` → `/tmp/r3-host-1211-focus/probe.jar`,**282988 B**,sha256 `0448855877a621ccd9fc149961d5a732f4cffb91de2d963164770f3a47face02`(匹配);独立 `/tmp/r3-host-1211-focus/save`(reference-1.21.1 副本)+ 临时 state;`probe/fabric/run.sh ~/.cache/nocturne-fabric-p00/1.21.1`、`PROBE_QUICKPLAY=1`;未设 FRAMES/FIXTURE。
- **GUI/环境**:隔离桌面内同时启动 `gui/target/debug/nocturne-gui --overlay`(同一 `NOCTURNE_STATE`,无宿主桌面输入),`gui.log` 0 字节;state 存在 `overlay-key`=`RSHIFT`;未触碰宿主桌面。实测 1.21.1 下 xdotool `keydown/keyup Shift_R` 可产生真实按住/松开(游戏写入 `hold`=`open ...`/`closed ...`);`mcp-niri_cua_isolated key --action down` 未触发 game hold,改用 xdotool 物理键按下/抬起;鼠标点击用隔离桌面 desk-input。
- **进入场景**:Welcome→Continue;creative 建 y=100 石平台,`/time set day`,召唤 Pig,切 survival + resistance;`names=true`、`nameScale=100`、`worldEsp=true`;HUD 全开;`00-ingame.png`。GUI 启动后生成会话 `bcf90120-af8d-0d9f-d458-2bbe12572aac` 并同步 state。
- **RSHIFT 第一次按住/松开**:
  - 按住 `Shift_R`:game `hold=open`,GUI overlay 出现(`01-overlay-hold.png` / `11-overlay-click2.png`):全屏 Nocturne 界面(Visuals / Rendering: Name tags、Name size 125%、Frame style Solid 等;底部 `Right Shift overlay`);游戏窗口未暂停/未退出世界(松开后 `03-game-after.png` 直接为正常世界,HUD/Player 20/20、无暂停菜单)。
  - 点击 `Name tags` 复选框(desk-input 500,120;mcp click 501,120 未命中/未切换,改用 desk-input 成功):GUI 复选框变为未勾选(`11-overlay-click2.png`),request `1 bcf... names 31/32 false`,ack `1 bcf... names 32 false | ...`;**松开 RSHIFT**:overlay 隐藏,焦点恢复游戏;`12-game-names-off2.png` 中实体名称标签消失,HUD Inventory/Keystroke/ESP 列表仍在,游戏继续;`hold=closed`。
- **RSHIFT 第二次按住/松开 + 切回 Name tags**:
  - 再次按住 `Shift_R`:overlay 稳定显示(`13-overlay-held4.png`);点击 Name tags 复选框切回勾选(`14-overlay-toggled-on.png`,底部 `Saved · running in game`),request `names 33 true`,ack `names 33 true | active`。
  - 松开:overlay 隐藏;`14-game-names-on.png`/`15-rejoin.png` 显示多只 Pig 的单个青色 `Entity` 标签 + 青色 ESP 框,HUD 正常;游戏未暂停,焦点回到游戏(之后可继续聊天/操作)。
- **离世/重进**:Esc→Save and Quit to Title:ack `names 33 true | not-ready`;Singleplayer→Reference→Play 重进:21:43:36 `logged in ... at (0.78,101,-0.19)`;日志 `world feature ore=true`、`killaura world changed`、`scaffold world changed`、`ores filter=all marks=0`;无旧 target/plan/stealer 残留;ack `names 33 true | active`;`15-rejoin.png`:HUD + 多实体标签/ESP 正常,无异常/崩溃。

## 日志/异常/清理
- 日志仅共享 `[Nocturne]`/`Bindings`/`WorldOverlay` 单路径;无旧 names/StealerOverlay/Hud 双路径;`confirm-mismatch`/`write_rejected`/`fault` 0。
- `FATAL` 0、`world render unavailable` 0、无 `frames.jsonl`;`Exception` 18 为离线 auth/缓存缺 assets objects(`/assets/objects/...`)等既有环境告警,非产品异常。
- `request`/`ack`/`runtime`/`latency.jsonl`/`launch.json`/`gui.log` 已保存;已停止游戏/GUI/隔离桌面(`state=stopped`),`pgrep` 无 `nocturne-gui`/`KnotClient` 残留;未提交 git。

## 未覆盖/说明
- 仅点击切换 `Name tags` 复选框;未测 Name size 滑块/Frame style/Filter、其他设置页与输入框。
- 未测窗口失焦自动隐藏(`focused=false` 分支需切到别窗口)与 Esc 隐藏;用 RSHIFT 松开隐藏路径验证。
- 1.21.1 下 mcp key down 未驱动游戏 hold,使用 xdotool 物理 Shift down/up;desk-input 点击生效而 mcp click 单次未切换(证据已保留)。
- 未测多人/其他 GUI 页面/多显示器;未改源码。

## 证据
`evidence/r3-host-1211-2026-12-29/focus/`:
`summary.md`、`launch.log`、`launch.json`、`gui.log`、`request`、`ack`、`runtime`、`latency.jsonl`、`00-ingame.png`、`01-overlay-hold.png`、`03-game-after.png`、`04-overlay-held2.png`、`06-game-after2.png`、`09-overlay-held3.png`、`10-game-after3.png`、`11-overlay-click2.png`、`12-game-names-off2.png`、`13-overlay-held4.png`、`14-overlay-toggled-on.png`、`14-game-names-on.png`、`15-rejoin.png`(其余 `02/05/07/08` 为点击坐标试探/即时截图)。
