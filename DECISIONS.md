# Nocturne Decisions

- Product priority: connect existing features through formal GUI/config/IPC/runtime/game adapter before adding features or versions.
- Settings protocol remains `1 <session> <id> <revision> <value>`; Java accepts a fixed whitelist of boolean/integer IDs with range validation.
- `Settings.applied` is the single runtime source for module toggles/config; GUI `Store` is the single persisted source.
- Legacy env/key paths remain only for existing regression harnesses and are disabled when `NOCTURNE_STATE` is active.
- Module actions are singleplayer-only; overlays enforce the guard and reset transient state on leave/unsupported.
- Tests are delegated to Test Agent; integration review to Review Agent; main agent owns source and architecture.
