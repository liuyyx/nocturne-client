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
- Product-mode `worldTraj` now predicts held throwables (bow/snowball/egg/ender pearl) from real yaw/pitch, updated in render with interpolated camera values and 160-step preview; real-device evidence pending Test Agent re-test.
- Fixed ±180 yaw interpolation, clipped-box label suppression, tick START settings consumption (no overlay apply), and cached collision/product preview.
- Remaining integration work: ack/status semantics (applied only means intent consumed, not module executing) and pause indication; formal launch path is the next breakpoint.

## Next

1. Real-device re-test yaw interpolation, settings apply timing, and product-mode trajectory.
2. Handle third-person camera offset and product parsed-projection P00 re-test.
3. Review ack/status semantics and pause indication for modules (needs protocol review).
4. Formal launch path (persistent gameDir / packaged install).
5. HUD runtime data gaps (Target HUD target source, `hud-keybinds.conf` product-mode loading).
6. Update evidence index and commit.
