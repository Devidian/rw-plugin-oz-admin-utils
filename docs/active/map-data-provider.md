# Local map data provider

Admin Utils owns the world's terrain and satellite sources. OZ Tools exposes
an exclusive worker session. The renderer owns durable rendering progress and
tile output. This work covers the shared API, Admin Utils provider, mode
selection, SQLite progress and compatibility checks.

- [x] Add closeable provider registration and one active consumer session.
- [x] Expose bounded terrain snapshots and satellite metadata with versioned PNG reads.
- [x] Store local acknowledgements and keep external HTTP reads compatible.
- [x] Add lifecycle and SQLite integration tests.
- [x] Verify paired startup, private consumption and the switch back to HTTP mode after server restart.
- [ ] Verify plugin-only reload while consuming data.

Both builds must use the same Tools bridge. Local mode is world-scoped and
takes effect on reload. Return to HTTP acknowledgements by setting
`localMapDataConsumerEnabled` to `false` and reloading the plugins. Local
progress columns can stay in the database. Cleanup is opt-in. Deleted terrain
requires a new capture to become available to another renderer. For runtime
validation, keep cleanup off, confirm the renderer can poll after reload,
compare local source snapshots to the existing HTTP exports, and verify that
only the selected consumer can acknowledge. Existing satellite capture
alignment needs its own acceptance check.

Missing, oversized or inconsistent satellite bytes defer that revision for 60 seconds on the local connection. The row stays unacknowledged, remains individually addressable and returns on expiry or reload. Later revisions and the HTTP export remain available.
