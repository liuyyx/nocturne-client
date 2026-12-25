# Nocturne Architecture (current source truth)

## Runtime layers

1. `gui/` (Rust/egui) — formal external GUI.
   - `settings.rs::Store` owns all GUI setting definitions and values; `ConfigFile` persists `gui.conf` atomically.
   - `bridge.rs::Bridge` publishes changed host settings to `NOCTURNE_STATE/request` as `1 <session> <id> <revision> <value>` and reads `ack`.
   - `app.rs::poll_bridge` publishes all 25 `HOST_SETTINGS`: names/nameScale, world toggles, combat/movement/player module settings, and the 7 HUD toggles (`hudTarget`, `hudArrayList`, `hudKeybinds`, `hudKeystrokes`, `hudPotions`, `hudNotifications`, `hudInventory`).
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

- Module paused/running/failure state is not separately reported by the protocol; ack `applied` only means the setting intent was consumed by a client frame.
- `WorldOverlay` product-mode trajectory predicts the held throwable from real yaw/pitch; real-device evidence is pending Test Agent re-test.
- World overlays project from the first-person player camera; third-person camera offset is not applied yet (follow-up).
- P00 same-frame measurement currently covers the fixture/matrix path; the product parsed-projection path needs a separate P00 re-test.
- Formal launch still uses the temporary probe instance.
- Compatibility remains at Forge 1.8.9.
