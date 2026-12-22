# Nocturne Integration Status

## Forge 1.8.9 (priority)

| Module | GUI settings | Persist | IPC | Runtime consumer | Game effect | Status |
|---|---|---|---|---|---|---|
| NameTags (`names`, `nameScale`) | yes | yes | yes | `Settings` -> `Markers`/`WorldOverlay` | real living entities + fixture harness | PARTIAL (real entities added) |
| World features (`worldNames/worldEsp/worldTraj/worldOre`) | yes | yes | yes | `WorldOverlay` | real living entities/players + ores/traj | ACTIVE (verify in game) |
| KillAura | yes (toggle/range/cps/targets/esp) | yes | yes | `KillAuraOverlay` | real attack adapter | ACTIVE (verify in game) |
| Scaffold | yes (toggle/delay) | yes | yes | `ScaffoldOverlay` | real place adapter | ACTIVE (verify in game) |
| Stealer | yes (toggle/ender chest) | yes | yes | `StealerOverlay` | real chest screen adapter | ACTIVE (verify in game) |
| InvManager | yes (toggle/delay) | yes | yes | `InvManagerOverlay` | real inventory screen adapter | ACTIVE (verify in game) |
| HUD | yes (7 component toggles; dead demo controls hidden) | yes | yes | `HudOverlay` | real player/inventory/module list/keystrokes/keybinds/notifications/active potion effects (Forge 1.8.9 reflection verified) | ACTIVE |

## Verified product path (Forge 1.8.9)

Test Agent run 2026-12-22 (no env module flags; only `NOCTURNE_STATE`):
- GUI Rust tests 29 passed; probe javac compiled; SettingsTest passed.
- Product registration logs: `hud enabled`, `world overlay registered`, `killaura registered`, `scaffold registered`, `stealer registered`, `invmanager registered`.
- GUI initial queue sent all 25 `HOST_SETTINGS`; final request/ack `hudInventory 25 true`, status `Saved · applied in game`.
- Toggling Name tags / Kill Aura / Scaffold / Chest stealer / Inventory manager / Name size produced request/ack and runtime logs (`world feature names=false/true`, `killaura enabled=true`, etc.); nameScale 185→135 moved label top 333→341.
- Evidence: `/tmp/nocturne-int-test2/{request,ack,game.log,gui.log,frames.jsonl,gui-final.png}` (ephemeral test evidence).
- Follow-up fixes: Bridge requeues timed-out requests and resets on Java `hello` (delayed start/restart); F8 fixture teleport gated; HUD target stays real player across world change/F10 gated; old `gui.conf` ignores removed IDs; unused GUI controls filtered; singleplayer guards; `client.sh` added.
- Follow-up compile/unit: GUI 28 passed; probe javac OK; SettingsTest OK (`/tmp/gui-test2.log`, `/tmp/javac-probe2.log`, `/tmp/settingstest-run2.log`).
- Focused runtime recheck PASS: delayed game start (GUI first 5s) applied all 22 host settings; product-mode F8 no teleport; game restart while GUI open re-applied all settings via hello/requeue; `client.sh` smoke started both windows and bridge files. Evidence `/tmp/nocturne-recheck/`, `/tmp/nocturne-client-smoke/`.
- Bridge hello reset now clears stale queue too (duplicate pre-game requests removed).
- Potion HUD runtime PASS: `/effect NocturneTest 1 30 1` produced `hud potions active=1` and HUD panel rendered real Speed effect; evidence `/tmp/nocturne-potion2/{game.log,hud-effect.png}`.
- HUD toggle/world/entity/KillAura verification PASS: all 7 HUD component toggles request/ack applied; visible HUD change verified for target/array/keystrokes; real Pig/Zombie ESP box + named Pig name tag rendered; KillAura enabled through GUI produced real damage events (`health=10.0 -> 9.0 -> 1.0`, 19 damage events). Evidence `/tmp/nocturne-product/`.

## Guardrails

- Singleplayer guard: module overlays check `Minecraft.isSingleplayer()` and pause/reset otherwise.
- Legacy env flags/key toggles are ignored when `NOCTURNE_STATE` settings path is active.
- No new compatibility matrix work until Forge 1.8.9 product path is verified.
