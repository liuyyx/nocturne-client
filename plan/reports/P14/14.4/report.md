# P14.4 · 历史回归复验(PASS:原始帧/自动回归复跑,2026-12-27 真机复跑补齐)

日期:2026-12-22（2026-12-27 更新）
环境:Linux 7.3.9-1-cachyos x64;Java 8(`/usr/lib/jvm/java-8-openjdk`);Python 3;Rust/Cargo;Forge 1.8.9 库路径。

## 2026-12-27 真机复跑（当前产品 jar/新 frames）

- 证据：`evidence/p14.4-rerun-2026-12-27/summary.md`、`1-p02-189-summary.md`、`2-scoreboard-hud-summary.md`、`p02-189/`、`scoreboard-hud.png`、`launch.log`、`game.log`。
- P02 1.8.9 三故障：`normal` pass=true，912 帧（visible=912、motion_visible=682、missing_measurements=0、mismatch=0、occluded_fp=0），p95/max 1080p **0.6548/0.6548px**；`previous-camera` fail，p95/max **386.52/489.56px**；`offset-8` fail，p95/max **8.470/8.470px**；未改阈值，固定 ArmorStand 可见/遮挡目标、yaw 0..24° 高速往返，保证可见目标在屏内。
- 计分板 HUD：`scoreboard-hud.png`（1920×1080）原版 sidebar（`Test / Nocturne 1`）、聊天、快捷栏均未被遮挡/改写；HUD/names/ESP 同时可见，`Left`/`Right` 有 ESP 框与名牌、`Hidden` 被遮挡。
- 日志/清理：仅 OpenAL/twitch/FML 签名等环境噪声，无产品异常；游戏与隔离桌面已停止。
- 未覆盖：Fabric `--list-mods`/`Nocturne.overlay`（当前树无该入口）、360° 连续转身路径（评分器对屏外可见目标计 `missing_measurements`）、其他分辨率。

## 自动回归

完整输出见 [regression.log](regression.log)(以 `ALL_REGRESSION_OK` 结尾)。

| 范围 | 结果 |
|---|---|
| `probe.config.HistoryGuardsTest` | PASS:14 tests(未来配置保留、当前配置原子保存/备份、未知/缺失字段、生命周期与激活期、相机视角形状) |
| `nocturne.MarkersTest` | PASS:屏外包围盒与标签异常隔离 |
| `nocturne.ReferenceProjectionTest` | PASS:5 tests |
| `nocturne.SettingsTest` | PASS:共享意图样例、50 次变更、规模样例、重复/过期修订与重启 |
| `nocturne.combat.KillAuraTest` | PASS:26 checks |
| `nocturne.movement.ScaffoldTest` | PASS:31 checks |
| `nocturne.player.StealerTest` | PASS:40 checks |
| `nocturne.player.InvManagerTest` | PASS:86 checks |
| `nocturne.hud.HudTest` | PASS:109 checks |
| `nocturne.world.WorldFeaturesTest` | PASS:89 checks |
| Python `unittest discover -s probe` | PASS:6 tests(帧日志/计分脚本) |
| Python `probe/migration/test_import_v1.py` | PASS:6 tests(导入反例/范围/只读目录/未知键) |
| `cargo test --manifest-path gui/Cargo.toml` | PASS:29 passed(含 bridge 过期 ack/断连事件忽略) |

## 原始帧历史故障复跑

命令与完整 JSON 见 [historical-replay.log](historical-replay.log)。

- P02 `normal` 在三锚点原始帧均 `pass:true`:1.8.9 1181 帧、1.21.11 1506 帧、26.3 1561 帧。
- P02 `previous-camera` 三锚点均 `pass:false`(如 1.8.9 P95 530.23 px@1080p)。
- P02 `offset-8` 三锚点均 `pass:false`(如 1.8.9 P95 8.50 px@1080p)。
- P00 过期帧计分测试 4 tests OK;P08 导入反例 6 tests OK。
- 断连/禁用:P02 [reconnect](../../P02/reconnect/)、[P08 报告](../../P08/report.md) 与 Rust bridge 测试覆盖。

## 计分板

原版 sidebar/聊天/快捷栏同屏未被覆盖或改动:见 [P10 报告](../../P10/report.md) 与 `plan/reports/P10/14-combined-scoreboard.png`(同一 Forge 1.8.9 联合场景现场)。

## 范围说明

本轮既保留封存真机原始帧与自动回归，也已用当前产品 jar/新 frames 真机复跑 P02 1.8.9 三故障与 1920×1080 计分板 HUD 核验（Fabric `--list-mods` 未覆盖）。14.4 记 **PASS（本机 Linux/Forge 1.8.9 真机 + 既有锚点原始帧范围）**；P14 整体仍 **ACTIVE**（14.1 PARTIAL、14.3 FAIL 需用户决定、P13 平台缺），不得报告 `PROJECT_COMPLETE`。
