# Fabric 26.3 Stealer 中文本地化标题真机验证（2026-12-27）

## 结论：FAIL（中文语言资源缺失，无法验证中文标题；非 Fabric 修复逻辑失败）
- 已在临时 game `options.txt` 设置 `lang:zh_cn`（启动后仍保留 `lang:zh_cn`），但 26.3 缓存 assets 中 **所有语言对象缺失**：`indexes/34.json` 有 `minecraft/lang/zh_cn.json`（hash `de1ae476…`）但 `assets/objects/de/1ae…` 不存在；日志明确：
  - `Failed to load translations for en_us from pack vanilla`
  - `Failed to load translations for zh_cn from pack vanilla`
- 实际 locale/界面回退为英文：标题/升级提示为英文，Stealer 日志标题为英文 `Chest` / `Large Chest` / `Ender Chest`，未出现中文标题；按任务要求不伪造中文结果。
- **语言设置方式已验证**：`lang:zh_cn` 可写入且保留；Stealer 在英文回退下普通/大/末影箱均正常接受并取物（`not_chest` 0 次），说明 key/标题匹配流程未因 locale 设置损坏。

## 实测结果（英文回退实际标题）
- 环境：严格仅隔离桌面 `mcp-niri_cua_isolated`；当前 26.3 `probe.jar`（199118B，mtime 15:21:35，sha256 `2151748fac1d4e46…`）+ 26.3 缓存；临时 game `/tmp/stealer-locale-263/game`（复制 1.21.11 reference 存档为 `Reference`，mods 放入 fabric-api/probe.jar，`options.txt` 写 `lang:zh_cn`）；临时 state `/tmp/stealer-locale-263/state`；未设 FRAMES/FIXTURE；直接以 `--gameDir` 启动 KnotClient（避免 run.sh 临时 work 丢弃 options.txt）。
- 普通箱（0,5,1，diamond_sword）：`stealer menu open rows=3 title=Chest chestCount=1 invCount=0` → `take slot=0 diamond_sword count=1` → `close no_eligible chestCount=0 invCount=1`；`HAS_SWORD`；截图 `01-normal-chest.png`。
- 大箱（-1/0,5,1，left/right）：`menu open rows=6 title=Large Chest chestCount=1` → `take slot=0` → `close no_eligible`；`HAS_SWORD2`；截图 `02-double-chest.png`。
- 末影箱（`enderchest.0`，`stealerEnderChest=true`）：`menu open rows=3 title=Ender Chest chestCount=1` → `take slot=0` → `close no_eligible`；`HAS_SWORD3`；截图 `03-enderchest.png`；随后 `stealer=false`、`stealerEnderChest=false`。
- 日志统计：`stealer menu open` 3、`stealer take` 3、`close no_eligible` 3、`not_chest` 0、`Failed to load translations for zh_cn` 1；`FATAL` 0、world tick/render/traj 错误 0；Exception 41/ERROR 5 为旧 reference 存档升级/离线资源等既有告警；未设 FRAMES，无 `frames.jsonl`。
- 最终 ack `stealerEnderChest 6 false`；runtime `77777777-8888-9999-aaaa-bbbbbbbbbbbb`；游戏已关闭、隔离桌面已停止。

## 未覆盖/原因
- 未获得中文标题：26.3 缓存缺少全部 lang 对象（含 en_us/zh_cn），无法离线切换中文；需要补齐 26.3 assets 语言对象后重测中文标题。
- 未启动 GUI；未测其他 locale（zh_tw 同样缺失）。
- 英文回退下取物/关闭行为正常，但 **中文标题不再 not_chest** 这一核心断言未能在 26.3 真机确认。

## 证据
`evidence/phase1-263-stealer-locale-2026-12-27/`：
`summary.md`、`launch.log`、`stealer-log.txt`、`options.txt`、`01-normal-chest.png`、`02-double-chest.png`、`03-enderchest.png`、`request`、`ack`、`runtime`、`latency.jsonl`。
