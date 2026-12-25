# Nocturne Architecture (current source truth)

## Runtime layers

1. `gui/` (Rust/egui) — formal external GUI.
   - `settings.rs::Store` owns all GUI setting definitions and values; `ConfigFile` persists `gui.conf` atomically.
   - `bridge.rs::Bridge` publishes changed host settings to `NOCTURNE_STATE/request` as `1 <session> <id> <revision> <value>`, reads `ack`, parses `HostStatus`, and atomically writes the `runtime` compatibility marker containing its session UUID.
   - `app.rs::poll_bridge` publishes all 25 `HOST_SETTINGS`: names/nameScale, world toggles, combat/movement/player module settings, and the 7 HUD toggles (`hudTarget`, `hudArrayList`, `hudKeybinds`, `hudKeystrokes`, `hudPotions`, `hudNotifications`, `hudInventory`).
2. Java game host (`probe/forge189/` compiled into `$NOCTURNE_GAME_DIR/mods/nocturne-probe.jar` by `run.sh --product`) — Forge 1.8.9 client mod `Probe`.
   - `Settings.java` owns worker file sync, applied/desired intent maps, and lock-free runtime tokens; only client thread calls `apply()`/`runtime()`. New runtime tokens are emitted only when the `runtime` marker equals the current request session; otherwise legacy statuses are emitted.
   - `Probe` registers `HudOverlay`, `WorldOverlay`, `KillAuraOverlay`, `ScaffoldOverlay`, `StealerOverlay`, `InvManagerOverlay` when `NOCTURNE_STATE` is set (legacy env flags retained for tests).
   - Overlays read module toggles/config through `Settings.flag/number` when settings exist; legacy key toggles only when settings are absent.
3. Pure models (`probe/combat`, `probe/movement`, `probe/player`, `probe/world`, `probe/hud`, `probe/config`) contain deterministic logic reused by hosts/tests.

## State ownership

- Persisted user intent: `gui.conf` via `Store`.
- In-flight IPC: `request` / `ack` in `NOCTURNE_STATE`; one in-flight request at a time.
- Applied runtime state: `Settings.applied` on Java client thread; overlays read only this state.
- World/session state: cleared on leave/unsupported via `Settings.leaveWorld`; overlays reset targets/plans on world change.
- Runtime status: client thread reports per-module/HUD tokens through `Settings.runtime`; ack may report `active`/`idle`/`paused-screen`/`paused-inactive`/`paused-world`/`no-material` only when the marker matches the request session. `leaveWorld` clears applied and runtime state while keeping sticky `labelFailed`; parameters and disabled modules remain applied.

## Current gaps

- Runtime status semantics are implemented and real-device verified PASS 2026-12-25 for open-screen/window-inactive/no-material/container/leave-world tokens (`evidence/launch-status-2026-12-25/`). Ack empty/applied still means the intent was consumed, not that a module is executing.
- `WorldOverlay` product-mode trajectory is real-device verified (2026-12-25); still simplified as full-charge arrow.
- World overlays project from the interpolated player camera, including third-person back/front offset with block-collision clipping; third-person real-device PASS 2026-12-25 (`evidence/launch-status-2026-12-25/c-*`).
- Third-person collision clipping uses one center ray instead of vanilla's 8 offset samples; product world overlay still returns early when the render view entity is not the player.
- P00 same-frame measurement currently covers the fixture/matrix path; the product parsed-projection path needs a separate P00 re-test.
- Formal launch uses `./client.sh` with persistent `$NOCTURNE_STATE` and `$NOCTURNE_GAME_DIR`; real-device PASS 2026-12-25 (`evidence/launch-status-2026-12-25/`). `run.sh --markers` remains the temporary test instance.
- Compatibility remains at Forge 1.8.9.
