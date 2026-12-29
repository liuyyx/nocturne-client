# Forge 1.8.9 Stealer 末影箱 + 中文标题重测(2026-12-29)

## 结论:核心 PASS(末影箱禁用分支日志与预期 HEAD 行为有差异,见下)
- **构建**:使用已提交 HEAD 产品 jar 副本 `/tmp/nocturne-parallel-final/forge/nocturne-probe.jar` → `/tmp/forge-ender-zh/game/mods/nocturne-probe.jar`,**399292 B**,sha256 `704ccf84ec36064e5e5cda98541a80cb63706aab868c1792af7d4f97a7a1ec59`;复制后 `touch` 未来 mtime 防止 `run.sh --product` 重编译(未用未提交实验代码)。直接 `probe/forge189/run.sh --product` 启动(无 GUI overlay),`NOCTURNE_GAME_DIR=/tmp/forge-ender-zh/game`、`NOCTURNE_STATE=/tmp/forge-ender-zh/state`、`NOCTURNE_SOFTWARE_GL=1`;未设 `NOCTURNE_FRAMES`/`NOCTURNE_FIXTURE`/`NOCTURNE_STEALER`。存档为 `~/.minecraft/saves/新的世界` 副本 `Reference`。
- **场景**:严格仅隔离桌面;进入世界先 `/gamemode creative` 防死亡;在 `(-455..-454,100,-1334..-1333)` 用 `/setblock stone` 铺小平台(该世界 `/fill` 持续报 `Cannot place blocks outside of the world`,改用 setblock),玩家 `(-454.5,101,-1333.5)` yaw 0 pitch 0;末影箱放 `(-455,102,-1331)` 准星正前方;`/replaceitem entity NocturneTest slot.enderchest.0 apple 1` 成功(日志 `Replaced slot 200 with 1 * [Apple]`);打开前 `01-aim-ender.png` 确认准星命中方块。
- **工具说明**:1.8.9 隔离桌面下 XTEST Shift 修饰无效,xdotool type 无法输入 `_`/`@`/大写;`setblock ... ender_chest` 用 xdotool 输入前缀 `ender` + Tab 补全得到 `minecraft:ender_chest` 后执行;玩家目标统一用大小写不敏感的 `NocturneTest`(小写也可)避免 `@p`。首次测试请求文件带尾换行导致启动时 1 次 `Nocturne: java.lang.IllegalArgumentException: Invalid boolean value for stealer`(测试输入错误,非产品);去掉换行后解析正常。

### 1. 英文 locale 末影箱(首轮,options `lang:en_us`)
- **`stealerEnderChest=false` + `stealer=true`**:右键打开末影箱,`02-ender-disabled.png` 显示原版界面标题 `Ender Chest`、slot0 有 apple、背包未获得 apple;无 `stealer take`。**HEAD 共享 `StealerPresenter` 在 `pickEnderChest=false` 时于 `acceptsTitle` 阶段直接忽略该界面(StealerPresenter.java:148),不会输出 `stealer menu open rows=3 title=Ender Chest ...` 日志**;因此“先 false 打开确认 rows=3/chestCount=1 + close”这一预期日志在 399292B 构建中未出现,实际行为是“忽略且不取”,记录为与预期日志差异(非功能失败)。
- **`stealerEnderChest=true`**(rev 104;模拟操作/console 观察,日志文件因脚本重启被 `>` 截断未保留,latency.jsonl 保留 rev 104):
  - `20:19:26 [StealerBindings:info:144]: [Nocturne] stealer menu open rows=3 title=Ender Chest key=container.enderchest chestCount=1 invCount=2`
  - `stealer chest slot=0 item=apple count=1`
  - `stealer take slot=0 item=apple name=apple count=1 window=3`
  - `stealer close reason=no_eligible chestCount=0 invCount=3`
  - `03-ender-take.png`:界面已自动关闭,苹果进入热键栏(数量增加),HUD inventory apple 图标更新。
- **空末影箱重开**:`stealer menu open rows=3 title=Ender Chest key=container.enderchest chestCount=0 invCount=3` → `close reason=no_eligible chestCount=0 invCount=3`。
- 随后 `stealerEnderChest=false`(rev 105)、`stealer=false`(rev 106),退出存档。

### 2. 中文 locale(重启后同一存档,options `lang:zh_CN`)
- 主菜单/世界列表/游戏内聊天中文化(`05-zh-title.png`、`05-zh-worldlist.png`、`05-zh-ingame.png`);重进存档位于 `(-454.5,101,-1333.5)`,平台与末影箱保留。
- **末影箱**:`stealer=true`(107)、`stealerEnderChest=true`(108);`/replaceitem entity nocturnetest slot.enderchest.0 apple 1` 后右键:
  - `20:21:41 menu open rows=3 title=末影箱 key=container.enderchest chestCount=1 invCount=3`
  - `stealer chest slot=0 item=apple count=1`
  - `stealer take slot=0 item=apple name=apple count=1 window=1`
  - `20:21:42 close reason=no_eligible chestCount=0 invCount=4`
  - `06-zh-ender.png`:界面自动关闭,apple 数量变 2,HUD inventory 更新。
- **普通箱**:`/setblock -455 102 -1331 chest`、`/replaceitem block -455 102 -1331 slot.container.0 apple 1`、重置朝向右键:
  - `20:21:56 menu open rows=3 title=箱子 key=container.chest chestCount=1 invCount=4`
  - `stealer chest slot=0 item=apple count=1`
  - `stealer take slot=0 item=apple name=apple count=1 window=2`
  - `20:21:57 close reason=no_eligible chestCount=0 invCount=5`
  - `07-zh-chest.png`:界面自动关闭,apple 数量变 6,HUD inventory 更新。
- 最后 `stealerEnderChest=false`(109)、`stealer=false`(110);`options.txt` 恢复为 `lang:en_us`(保存 `options-en.txt`/`options-zh.txt`)。

## 日志/异常/清理
- 保留的 `forge-client.log` 为中文第二轮会话(174 行):仅 `StealerBindings`/`Probe` 日志,无 `StealerOverlay`/旧路径;`confirm-mismatch`/`write_rejected`/`fault` 0;`FATAL` 0;`Exception` 0;`world render unavailable` 0;无 `frames.jsonl`。首轮仅有上述 1 次测试输入导致的 `IllegalArgumentException`。
- `ack` 最终 `1 f2fe8c6d-10d5-d8d4-9eb4-14351a2a9397 stealer 110 false | 7024123569079`;`request`/`ack`/`runtime`/`latency.jsonl`/`game.log`/`options-en.txt`/`options-zh.txt` 已保存。
- 已停止游戏/隔离桌面(`state=stopped`),无残留;未提交 git。

## 未覆盖/说明
- 首轮英文 `stealerEnderChest=true` 日志来自运行中 console 输出,因 `run.sh` 重启覆盖 `forge-client.log`/`game.log` 未保留在文件内(截图 `03-ender-take.png` 与 latency rev100-106 可证);中文轮日志完整保留。
- 禁用 `stealerEnderChest=false` 时 HEAD 不输出 `menu open` 日志(见上),未验证旧版预期的日志行。
- 未测大型箱/自定义名箱/其他物品/容量满/GUI overlay;仅 apple 单物品;未测英文普通箱(本轮中文已覆盖)。
- 1.8.9 隔离桌面 XTEST 修饰符失效导致 `_`/`@` 输入受限,已用 Tab 补全与大小写不敏感玩家名规避。

## 证据
`evidence/r3-inv-2026-12-29/forge-ender-zh/`:
`summary.md`、`forge-client.log`、`game.log`、`request`、`ack`、`runtime`、`latency.jsonl`、`options-en.txt`、`options-zh.txt`、`launch.json`、`launch2.json`、`01-aim-ender.png`、`02-ender-disabled.png`、`03-ender-take.png`、`04-pause-en.png`、`05-zh-title.png`、`05-zh-worldlist.png`、`05-zh-ingame.png`、`06-zh-ender.png`、`07-zh-chest.png`(其余 `01-chat-test*`/`02-step*`/`02-tabcheck*` 为输入工具调试截图)。
