# Nocturne Integration Status

## Forge 1.8.9 (priority)

| Module | GUI settings | Persist | IPC | Runtime consumer | Game effect | Status |
|---|---|---|---|---|---|---|
| NameTags (`names`, `nameScale`) | yes | yes | yes | `Settings` -> `Markers`/`WorldOverlay` | real living entities + fixture harness | PASS 2026-12-22 (historical runtime evidence expired; source review 2026-12-25) |
| World features (`names/worldEsp/worldTraj/worldOre`) | yes | yes | yes | `WorldOverlay` | real living entities/players + ores; product-mode trajectory predicts held throwable (`worldTraj`, real-device PASS 2026-12-25, `evidence/integration-2026-12-25/traj-*`, `sameframe-*`) | PASS 2026-12-22 (historical runtime evidence expired; source review 2026-12-25; worldTraj real-device PASS 2026-12-25) |
| KillAura | yes (toggle/range/cps/targets/esp) | yes | yes | `KillAuraOverlay` | real attack adapter | PASS 2026-12-22 (historical runtime evidence expired; source review 2026-12-25) |
| Scaffold | yes (toggle/delay) | yes | yes | `ScaffoldOverlay` | real place adapter | PASS (GUI + real device, 2026-12-25, `evidence/integration-2026-12-25/`) |
| Stealer | yes (toggle/ender chest) | yes | yes | `StealerOverlay` | real chest screen adapter | PASS (GUI + real device, 2026-12-25, `evidence/integration-2026-12-25/`) |
| InvManager | yes (toggle/delay) | yes | yes | `InvManagerOverlay` | real inventory screen adapter | PASS (GUI + real device, 2026-12-25, `evidence/integration-2026-12-25/`) |
| HUD | yes (7 component toggles; dead demo controls hidden) | yes | yes | `HudOverlay` | real crosshair living target (`objectMouseOver`, self fallback)/inventory/module list/keystrokes/keybinds/notifications/active potion effects; `hud-keybinds.conf` loaded in product mode (Forge 1.8.9 reflection verified) | PASS 2026-12-22 (historical runtime evidence expired; source review 2026-12-25); unit PASS 2026-12-25; real-device B Target HUD / C keybind load+save+restart / D regression PASS 2026-12-25 (`evidence/hud-align-2026-12-25/`; C deviation F7 hardcoded); A4 world-align PASS 2026-12-25 (`A4-summary.md`: max_box ≤0.0168px, max_label ≤0.0140px) |

## Runtime status extension (2026-12-25)

- Ack after applied can now report `active`/`idle`/`paused-screen`/`paused-inactive`/`paused-world`/`no-material` for module/HUD toggles; parameters and disabled modules remain applied. `leaveWorld` clears applied/runtime and keeps sticky `labelFailed`.
- Compatibility: new GUI atomically writes `runtime` marker containing its Bridge session UUID; Java emits new tokens only when marker content equals the current request session, otherwise legacy statuses. Old GUI + new Java therefore keeps legacy status; new GUI + old Java maps legacy statuses to applied/not-ready/unsupported/failed. Stale marker sessions fall back to legacy.
- Unit verification PASS 2026-12-25: GUI 34 tests, probe Java 8 javac, SettingsTest runtime cases, WorldFeaturesTest 129, HudTest 112, KillAuraTest 26, ScaffoldTest 31, StealerTest 40, InvManagerTest 86, ReferenceProjectionTest 5, ReferenceProjectionNearTest 6, MarkersTest, HistoryGuardsTest 14; `common.sha256` 17/17 OK. Real-device verification of runtime/pause tokens PASS 2026-12-25 (`evidence/launch-status-2026-12-25/`). HUD product-mode crosshair target and `hud-keybinds.conf` loading: Java 8 javac + HudTest 112/SettingsTest/WorldFeaturesTest 129 PASS 2026-12-25; real-device B Target HUD / C keybind load+save+restart / D regression PASS 2026-12-25 (`evidence/hud-align-2026-12-25/`).

## Verified product path (Forge 1.8.9)

Test Agent run 2026-12-22 (no env module flags; only `NOCTURNE_STATE`):
- GUI Rust tests 29 passed; probe javac compiled; SettingsTest passed.
- Product registration logs: `hud enabled`, `world overlay registered`, `killaura registered`, `scaffold registered`, `stealer registered`, `invmanager registered`.
- GUI initial queue sent all 25 `HOST_SETTINGS`; final request/ack `hudInventory 25 true`, status `Saved · applied in game`.
- Toggling Name tags / Kill Aura / Scaffold / Chest stealer / Inventory manager / Name size produced request/ack and runtime logs (`world feature names=false/true`, `killaura enabled=true`, etc.); nameScale 185→135 moved label top 333→341.
- Evidence: historical `/tmp/nocturne-int-test2/` is expired and removed.
- Follow-up fixes: Bridge requeues timed-out requests and resets on Java `hello` (delayed start/restart); F8 fixture teleport gated; HUD target stays real player across world change/F10 gated; old `gui.conf` ignores removed IDs; unused GUI controls filtered; singleplayer guards; `client.sh` added.
- Follow-up compile/unit: GUI 29 passed; probe javac OK; SettingsTest OK (historical `/tmp` logs expired).
- Focused runtime recheck PASS: delayed game start (GUI first 5s) applied all 22 host settings; product-mode F8 no teleport; game restart while GUI open re-applied all settings via hello/requeue; `client.sh` smoke started both windows and bridge files. Historical `/tmp/nocturne-recheck/` and `/tmp/nocturne-client-smoke/` evidence expired.
- Bridge hello reset now clears stale queue too (duplicate pre-game requests removed).
- Potion HUD runtime PASS: `/effect NocturneTest 1 30 1` produced `hud potions active=1` and HUD panel rendered real Speed effect (historical `/tmp/nocturne-potion2/` evidence expired).
- HUD toggle/world/entity/KillAura verification PASS: all 7 HUD component toggles request/ack applied; visible HUD change verified for target/array/keystrokes; real Pig/Zombie ESP box + named Pig name tag rendered; KillAura enabled through GUI produced real damage events (`health=10.0 -> 9.0 -> 1.0`, 19 damage events). Historical `/tmp/nocturne-product/` evidence expired.
- Scaffold/Stealer/InvManager GUI -> real-device effect PASS (2026-12-25): GUI toggles produced request/ack and real place/take/sort actions; restart replay of settings verified. Runtime status semantics were added later and real-device verified PASS 2026-12-25 (`evidence/launch-status-2026-12-25/`). Evidence `evidence/integration-2026-12-25/`.

## P14.2 latency measurement (GUI setting -> first presented frame)

- Measurement chain: GUI publishes `$NOCTURNE_STATE/request` (file mtime = `publishMs`) -> Java `Settings.synchronize` (5ms request/overlay-key polling; 200ms ack heartbeat plus immediate ack on new raw/status change) accepts new raw while in a singleplayer world (`apply()`) and appends to a FIFO pending queue -> `Probe.render` after `frameLog.commit()` drains all queued records with the same `frameMs` and appends `{"id","revision","publishMs","frameMs","ms"}` to `$NOCTURNE_STATE/latency.jsonl`. Menu/non-world replay requests are not queued; `leaveWorld` and non-world render discard pending; rejected/malformed/stale requests and duplicate reads produce no record; no pending means zero I/O; write failure logs once and disables.
- Test Agent steps: start `./client.sh` (product mode, `NOCTURNE_STATE` set), enter a singleplayer world, perform at least 100 GUI setting operations (toggles or parameter changes, one accepted change per operation), then run `python3 -B probe/benchmark.py --latency "$NOCTURNE_STATE/latency.jsonl"`. PASS requires `count >= 100` and `p95_ms <= 50`; keep the JSON output as evidence.
- Status: implementation + deterministic unit/self-test PASS 2026-12-25; real-device 2026-12-26 PASS after Probe overlay framerate fix (`limitFramerate=260`, vsync off, restored on close/exit) and split polling (5ms request, 200ms ack heartbeat/immediate ack): 110 Name tags operations gave `count=110, p50=13ms, p95=25ms, max=27ms, pass=true`; overlay frame step median 15.82ms (~63.2fps); options restored (`maxFps:120 / enableVsync:true / pauseOnLostFocus:true`) and logs clean. Early 2026-12-25 ~5fps/200ms, p95 219/204ms FAIL resolved. Evidence `evidence/overlay-latency-2026-12-26/` (`2-sync-summary.md`, `latency-sync.jsonl`, `latency-sync-summary.json`, `frames.jsonl`).

## P14 baseline and overlay verification (2026-12-25)

- P14.1 all-off Forge 1.8.9 3 rounds (fixed scene/camera, hardware GL, 60s warmup + 120s sample): P95 median 20.186ms, worst 20.566ms; common HUD+labels/boxes same-scene 3 rounds: P95 median 17.626ms, worst 19.346ms, delta vs all-off -2.560ms/-12.7%; GUI expanded 3 rounds (round1 reuses same-scene pilot; P95 median 17.072ms, worst 18.519ms); original game baseline lacks precise frame timing (mangohud/vkcapture/vkbasalt/apitrace/fpsmon/dstat/perf unavailable; only nvtop GPU utilization; unlock via MangoHud/PresentMon or minimal external frame sampling), other anchors pending; P14.1 PARTIAL. Evidence `evidence/p14-alloff-2026-12-25/`、`evidence/p14-hud-2026-12-25/`、`evidence/p14-gui-2026-12-25/`.
- Overlay window real-device PASS 2026-12-25: initial hidden, hold RSHIFT show, release/Esc/focus-loss hide, mouse capture restored, Fatality/Dropdown usable; historical Dropdown Overlay key label showed Unbound while RSHIFT worked, fixed 2026-12-25 (default None displays Right Shift and publishes RSHIFT). Evidence `evidence/overlay-latency-2026-12-25/1-overlay-summary.md`.
- HUD A/B/C/D real-device 2026-12-25: B Target HUD PASS, C custom keybind/editor save/restart PASS (deviation F7 hardcoded), D regression PASS; A4 world-align PASS (1437 frames, view0 max_box 0.0007px, view1 0.0167px, view2 0.0008px, overall max_box ≤0.0168px, max_label ≤0.0140px, near/offscreen/nulls active, logs 0 exceptions). Evidence `evidence/hud-align-2026-12-25/`.
- P15 final reconciliation: [plan/reports/P15/report.md](plan/reports/P15/report.md) (15.1 PARTIAL, 15.2 PARTIAL, 15.3 BLOCKED; must not report PROJECT_COMPLETE).

## Guardrails

- Singleplayer guard: module overlays check `Minecraft.isSingleplayer()` and pause/reset otherwise.
- Legacy module-config env vars/key toggles are ignored when `NOCTURNE_STATE` settings path is active.
- HUD scenario/target/lang/disable env vars and Probe fault-injection env vars are only for the regression harness.
- World overlays project from the interpolated render-view-entity camera, including third-person back/front offset with block-collision clipping; third-person real-device PASS 2026-12-25 (`evidence/launch-status-2026-12-25/c-*`). Third-person clipping matches vanilla 1.8.9 `orientCamera` exactly via pure `CameraClip`: only 8 ±0.1 offset samples (no center-ray fallback), ray direction from current `rotationYaw`/`rotationPitch`, camera placement along interpolated orientation; `WorldOverlay` uses the render view entity as camera entity (product trajectory preview stays on the player; `Probe` fixture markers still require the player). Unit PASS 2026-12-25: Java 8 probe javac, WorldFeaturesTest 129, ReferenceProjectionTest 5, ReferenceProjectionNearTest 6, SettingsTest; A4 real-device alignment PASS (`evidence/hud-align-2026-12-25/A4-summary.md`).
- P00 same-frame measurement covers the fixture/matrix path; the product parsed-projection path A4 real-device PASS 2026-12-25 (`evidence/hud-align-2026-12-25/A4-summary.md`).
- Formal launch path: `./client.sh` uses persistent `$NOCTURNE_STATE`/`$NOCTURNE_GAME_DIR` and cached `mods/nocturne-probe.jar`; `run.sh --markers` remains the temporary test path.
- No new compatibility matrix work until Forge 1.8.9 product path is verified.
