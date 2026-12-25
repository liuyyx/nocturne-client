# Nocturne Decisions

- Product priority: connect existing features through formal GUI/config/IPC/runtime/game adapter before adding features or versions.
- Settings protocol remains `1 <session> <id> <revision> <value>`; Java accepts a fixed whitelist of boolean/integer IDs with range validation.
- `Settings.applied` is the single runtime source for module toggles/config; GUI `Store` is the single persisted source.
- Legacy module-config env vars/key toggles remain only for existing regression harnesses and are disabled when `NOCTURNE_STATE` is active; HUD scenario/target/lang/disable and Probe fault-injection env vars are only for the regression harness.
- Module actions are singleplayer-only; overlays enforce the guard and reset transient state on leave/unsupported.
- Ack `applied` only means the setting intent was consumed by a client frame; it does not mean the module is executing. Protocol fields stay unchanged; running/paused status reporting is deferred to later review.
- `Settings.receive` updating `request` only on accepted revisions is a defect fix within the frozen contract; protocol fields and thread ownership are unchanged. P04 `common.sha256` is refreshed; P02 regression (`HistoryGuardsTest` 14, `SettingsTest`, `MarkersTest`, `ReferenceProjectionTest` 5) passed on 2026-12-25.
- Tests are delegated to Test Agent; integration review to Review Agent; main agent owns source and architecture.
