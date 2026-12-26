# 1.16.5 视觉异常最小复测（2026-12-27，追加）

- 当前 `1.16.5/probe.jar`（213439B，含 World/Hud Presenter+Bindings，旧 Overlay 未实例化）+ 1.16.5 缓存 + `/tmp/p14-1165/save` + `probe/fabric/1.16.5/run.sh` + 临时 state `/tmp/p14-ret1165/state`（session `60479c5a-64f5-4ede-bf5b-6660dd2cf75d`）；未设 `NOCTURNE_FRAMES`；手动 Singleplayer→Play 入世。
- request 关闭 HUD/模块，置 `names=true`、`worldEsp=true`；进入世界先 `/effect clear @s` 清除 Speed II 药水粒子（上轮大块青色半透明矩形确认为原版 Speed 粒子，非 mod 绘制）；在 `y=99` 平台 tp `(0.5,100,0.5)` 并 `/summon minecraft:chicken ~ ~ ~2 {NoAI:1b}`。
- **结果：PASS**
  - `1165-ret-esp-on.png`：无大型半透明青色粒子块；鸡显示青色 `Entity` 名牌 + 1px 青色细框（四边清晰可见，完整包住鸡碰撞箱）；远处实体仅 `Entity` 名牌。
  - `1165-ret-ore-on.png`：`worldOre=true` + `/setblock ~ ~1 ~4 minecraft:diamond_ore` 后日志 `ores filter=all marks=1 [0,101,4=diamond]`；画面显示 `Diamond Ore` 标签与矿石方块 1px 橙/青框，无粒子块；鸡细框/名牌正常。
  - `1165-ret-ore-cleared.png`：改 stone 后 `marks=0`，矿石标签/框消失（仅余鸡框/名牌）；关闭后日志 `world feature ore=false cleared`。
  - ack 最终 `88442543570952`；工作目录 `/tmp/tmp.ZypmavDmwZ` 无 `frames.jsonl`；日志 118 行；无 `world tick unavailable`/`world render unavailable`/`product trajectory read failed`/产品异常栈。
- 结论：上轮 `worldEsp FAIL/ore 青色块` 复核为药水粒子干扰，1.16.5 WorldPresenter/HudPresenter parity 全部 PASS；无需代码修复。

## 证据
`evidence/phase1-1165-parity-2026-12-27/`：`1165-retest.md`、`1165-ret-esp-on.png`、`1165-ret-ore-on.png`、`1165-ret-ore-cleared.png`、`1165-ret-log.txt`、`1165-ret-launch.log`。
