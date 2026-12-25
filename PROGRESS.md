# Nocturne Progress

## Current task

Forge 1.8.9 product integration: GUI settings -> persisted `gui.conf` -> Bridge IPC -> Java `Settings` -> module adapters -> game effect -> ack/status.

## Done in this integration pass

- Extended `Settings.java` whitelist for world/module toggles and numeric configs.
- Added GUI settings for world features, KillAura, Scaffold, Stealer, InvManager and generic Bridge publishing.
- Added Settings consumption to KillAura/Scaffold/Stealer/InvManager/WorldOverlay/HudOverlay.
- Added singleplayer guards to module overlays.
- Review Agent global audit completed; first product-path runtime test PASS (GUI request/ack + module toggles + nameScale; no env module flags).
- Targeted Review Agent follow-up found no P0; fixed bridge timeout/hello resync, F8 fixture gating, HUD target/F10 product mode, config migration, dead GUI control filtering, singleplayer guards.
- Follow-up compile/unit PASS: GUI 29 tests, probe javac, SettingsTest.
- Delayed-start/restart/F8/`client.sh` runtime recheck PASS (Test Agent).
- HUD keybind component now reads real `overlay-key` + F7/F9; notifications now emit on real module toggles.
- Follow-up compile/unit PASS: GUI 29 tests, probe javac, SettingsTest (`/tmp/gui-test4.log`, `/tmp/javac-probe4.log`, `/tmp/settingstest-run4.log`).
- Potion HUD runtime PASS via Forge 1.8.9 reflection (`func_76456_a` id, `func_76459_b` duration, `func_76458_c` amplifier, `func_76453_d` name); active Speed effect rendered.
- HUD toggles/world real entities/KillAura real damage verified by Test Agent (historical `/tmp/nocturne-product/` evidence expired).
- Scaffold/Stealer/InvManager GUI -> effect verified on real device 2026-12-25 (`evidence/integration-2026-12-25/`); restart replay verified; pause state not separately indicated.
- Product-mode `worldTraj` real-device PASS (`evidence/integration-2026-12-25/traj-*` and `sameframe-*`): predicts held throwables (bow/snowball/egg/ender pearl) from real yaw/pitch with 160-step preview.
- ±180 yaw interpolation, clipped-box label suppression, tick START settings consumption, and cached collision/product preview real-device regression PASS (`evidence/integration-2026-12-25/sameframe-game.log`).
- Formal launch path implemented: `./client.sh` uses persistent `~/.nocturne/state` and `~/.nocturne/game`, imports saves via `--import-save`, builds/caches `mods/nocturne-probe.jar`, and tees game logs to `$NOCTURNE_STATE/game.log`; `run.sh --markers` remains the temporary test path. `README.md` documents usage.
- Runtime status semantics implemented and real-device verified PASS 2026-12-25: after applied, module/HUD toggles report `active`/`idle`/`paused-screen`/`paused-inactive`/`paused-world`/`no-material`; parameters and disabled modules remain applied; `leaveWorld` clears runtime while keeping sticky `labelFailed`. Compatibility: GUI writes `runtime` marker with Bridge session UUID; Java emits new tokens only when marker matches request session, otherwise legacy statuses. Unit PASS: GUI 34, probe javac, SettingsTest runtime cases, pure Java suites (WorldFeatures 89, Hud 109, KillAura 26, Scaffold 31, Stealer 40, InvManager 86, ReferenceProjection 5, Markers, HistoryGuards 14).
- Formal launch path, runtime status tokens, third-person camera, and bridge unknown-token fix real-device PASS 2026-12-25 (`evidence/launch-status-2026-12-25/`). Evidence and unit logs: `evidence/integration-2026-12-25/` and `evidence/launch-status-2026-12-25/unit/`.

## Next

1. P14.1 remaining state baseline / P14.2 latency.
2. HUD runtime data gaps (Target HUD target source, `hud-keybinds.conf` product-mode loading).
3. Product parsed-projection P00 re-test and camera collision 8-sample completion.
4. P12.3 feasible items and external blockers list (Windows/macOS, 11.2 assets, vanilla, NeoForge).
