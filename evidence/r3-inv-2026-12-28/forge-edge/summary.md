# Forge 1.8.9 R3 Stealer 边界补测（2026-12-28）

## 结论
- **大箱：PASS（取物/rows=6/标题），但 dirt×64 也被取走** — 两相邻 chest 形成 Large Chest；日志（`StealerBindings:info` 共享路径）：
  - `stealer menu open rows=6 title=Large Chest key=container.chestDouble chestCount=65 invCount=0`
  - `stealer chest slot=0 item=sworddiamond count=1`、`stealer chest slot=1 item=dirt count=64`
  - `stealer take slot=0 item=sworddiamond name=sworddiamond count=1 window=1`
  - `stealer take slot=1 item=dirt name=dirt count=64 window=1`（**dirt 也被 Stealer 视为可偷**，与“余物仍在”预期不符；是否期望 dirt 非 eligible 需产品确认）
  - `stealer close reason=no_eligible chestCount=0 invCount=65`；截图 `01-large-open.png`。
  - 再开余物检查未成功执行（自动关闭后按 Esc 误开暂停菜单，后续 rclick 未开箱；日志中后续 `rows=3 title=Chest` 为残留单箱测试，非大箱余物）。
- **末影箱：FAIL/未完成（GUI 未成功打开/未验证 take）** — `/replaceitem entity NocturneTest slot.enderchest.0 diamond_sword 1` 聊天返回 `Replaced slot 200 with 1 * [Diamond Sword]`；用 `wchord` 输入下划线 `/setblock 0 102 2 ender_chest` 成功（`Block placed`，`06-scene-after-resume.png` 可见末影箱）。`stealerEnderChest=false`（ack `stealerEnderChest 44 false`）与 `true`（ack `45 true`）均接受；但右键时准星落在末影箱顶部边缘/受暂停菜单与鼠标状态干扰，未出现末影箱 GUI（无 `title=Ender Chest` 日志，截图 `07-ender-attempt.png` 处于游戏内未开屏），因此未验证 `endrows=3/take/清空/重开 no_eligible`；末尾已设回 `stealerEnderChest=false`（ack 46 false）。
- **中文 locale：未覆盖** — 时间盒内未重启/设置 `zh_CN`；需在 options.txt 设 `lang:zh_CN` 后单独验证 `title=箱子/大箱子/末影箱`（资源为 1.8.9 jar 内置 zh_CN，未执行）。
- **日志/异常**：所有 stealer 日志来自 `StealerBindings:info`，无 `StealerOverlay:` 旧路径/双写；无 `confirm-mismatch`/`write_rejected`/`fault`/`FATAL`；`Exception` 0、`world render unavailable` 0、无 `frames.jsonl`。

## 环境/说明
- 严格仅隔离桌面 `mcp-niri_cua_isolated`（先 stop 清理；未提交/未改源码）；原 `/tmp/nocturne-r3-inv/` 已被系统清理，按任务回退规则从当前源码 `17fdf3cb` 重建 Forge 产品 jar 到 `/tmp/r3inv-edge/forge/game/mods/nocturne-probe.jar`：**376816 B**，2026-12-29 18:39:03，sha256 `4d53299e02f4ff164fa047c822c91901c3b8dc01e50402a9dde8fb60aa0b3419`（含 `StealerBindings`/`StealerPresenter`/`InvManagerBindings`/`InvManagerPresenter`；大小与指定一致，sha 因重建时间戳不同）；临时 state/game `/tmp/r3inv-edge/forge`（存档副本 `新的世界`）；无 FRAMES/FIXTURE/STEALER。
- 场景：玩家 `(0.5,101,0.5)` yaw0 pitch10，平台 stone，箱 `(0,102,2)`/`(1,102,2)`；入世后杀 GUI，state/request 串行（会话 `6fbb9da0-2897-bb1e-1f0b-eb1f6bcf7228`）。
- 输入问题：1.8.9 `_` 需 `wchord`；`/setblock 1 102 2 air` 失败一次（双箱半格替换）；Esc 在自动关屏后误开暂停菜单，导致多次后续聊天/rclick 被暂停菜单拦截；dirt 被取属产品行为观察。
- 游戏/GUI 已关闭、隔离桌面已停止（`state: stopped`），无残留进程。

## 证据
`evidence/r3-inv-2026-12-28/forge-edge/`：
`summary.md`、`forge-client-en.log`、`game.log`、`gui.log`、`ack`、`request`、`runtime`、`latency.jsonl`、`overlay-key`、`launch-en.json`、`01-large-open.png`、`02-large-leftover.png`、`03-ender-false.png`、`04-ender-true.png`、`05-ender-empty.png`、`06-scene-after-resume.png`、`07-ender-attempt.png`。

## 未覆盖
- 大箱余物留存（dirt×64 被取，无法验证余物仍在）；末影箱 false/true 取物与清空重开；中文 locale 普通箱/大箱/末影箱标题；未测满包/窗口切换/多物品评分。
