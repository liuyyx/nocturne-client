# Nocturne Progress

## Current task

Forge 1.8.9 product integration: GUI settings -> persisted `gui.conf` -> Bridge IPC -> Java `Settings` -> module adapters -> game effect -> ack/status.

## Done in this integration pass

- Extended `Settings.java` whitelist for world/module toggles and numeric configs.
- Added GUI settings for world features, KillAura, Scaffold, Stealer, InvManager and generic Bridge publishing.
- Added Settings consumption to KillAura/Scaffold/Stealer/InvManager/WorldOverlay/HudOverlay (work in progress).
- Added singleplayer guards to module overlays.
- Review Agent global audit completed; first product-path runtime test PASS (GUI request/ack + module toggles + nameScale; no env module flags).
- Targeted Review Agent follow-up found no P0; fixed bridge timeout/hello resync, F8 fixture gating, HUD target/F10 product mode, config migration, dead GUI control filtering, singleplayer guards.
- Follow-up compile/unit PASS: GUI 28 tests, probe javac, SettingsTest.
- Delayed-start/restart/F8/`client.sh` runtime recheck PASS (Test Agent).
- HUD keybind component now reads real `overlay-key` + F7/F9; notifications now emit on real module toggles; potion runtime remains hidden.
- Follow-up compile/unit PASS: GUI 28 tests, probe javac, SettingsTest (`/tmp/gui-test4.log`, `/tmp/javac-probe4.log`, `/tmp/settingstest-run4.log`).
- Potion HUD runtime PASS via Forge 1.8.9 reflection (`func_76456_a` id, `func_76459_b` duration, `func_76458_c` amplifier, `func_76453_d` name); active Speed effect rendered.
- HUD toggles/world real entities/KillAura real damage verified by Test Agent (`/tmp/nocturne-product/`).
- Remaining integration work: Stealer/InvManager/Scaffold actual-action verification, final review/regression.

## Next

1. Fix compile/test failures reported by Test Agent.
2. Verify GUI -> request/ack -> in-game effect for each module (Test Agent, real Niri/Forge 1.8.9).
3. Address remaining HUD runtime data gaps and formal launch path.
4. Update INTEGRATION.md/PROGRESS.md with evidence; commit.
