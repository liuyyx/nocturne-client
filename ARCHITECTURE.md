# Nocturne Architecture (current source truth)

## Runtime layers

1. `gui/` (Rust/egui) — formal external GUI.
   - `settings.rs::Store` owns all GUI setting definitions and values; `ConfigFile` persists `gui.conf` atomically.
   - `bridge.rs::Bridge` publishes changed host settings to `NOCTURNE_STATE/request` as `1 <session> <id> <revision> <value>` and reads `ack`.
   - `app.rs::poll_bridge` publishes only `HOST_SETTINGS` (currently names/nameScale/world toggles/combat/movement/player module settings).
2. Java game host (`probe/forge189/` compiled by `run.sh --markers`) — Forge 1.8.9 client mod `Probe`.
   - `Settings.java` owns worker file sync and applied/desired intent maps; only client thread calls `apply()`.
   - `Probe` registers `HudOverlay`, `WorldOverlay`, `KillAuraOverlay`, `ScaffoldOverlay`, `StealerOverlay`, `InvManagerOverlay` when `NOCTURNE_STATE` is set (legacy env flags retained for tests).
   - Overlays read module toggles/config through `Settings.flag/number` when settings exist; legacy key toggles only when settings are absent.
3. Pure models (`probe/combat`, `probe/movement`, `probe/player`, `probe/world`, `probe/hud`, `probe/config`) contain deterministic logic reused by hosts/tests.

## State ownership

- Persisted user intent: `gui.conf` via `Store`.
- In-flight IPC: `request` / `ack` in `NOCTURNE_STATE`; one in-flight request at a time.
- Applied runtime state: `Settings.applied` on Java client thread; overlays read only this state.
- World/session state: cleared on leave/unsupported via `Settings.leaveWorld`; overlays reset targets/plans on world change.

## Current gaps

- HUD product mode now uses real player target, real inventory, real module list, and GUI component toggles for target/array/keystrokes/inventory; keybind/potion/notification placeholders were removed from GUI until runtime data exists.
- WorldOverlay renders real `EntityLivingBase` players/mobs plus fixture regression entities.
- `client.sh` is the product entrypoint (shared `NOCTURNE_STATE`/`NOCTURNE_GUI_STATE`, builds GUI if missing).
- Compatibility beyond Forge 1.8.9 remains paused until this product path is verified.
