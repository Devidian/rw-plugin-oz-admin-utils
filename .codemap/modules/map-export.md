# Map export and acknowledgement
<!-- codemap-id: rw-plugin-oz-admin-utils/map-export -->

## Responsibility

Capture, retain and serve map source chunks, and acknowledge renderer consumption. The external renderer consumes the native HTTP export and acknowledges terrain through map-ack.
Admin Utils can select a local renderer per world and expose the same stores through OZ Tools.
Local mode disables HTTP acknowledgements and retains separate progress for each source version.
Admin Utils owns capture, source versions and cleanup.

## Source and tests

- [`LocalMapDataProvider`](../../src/de/omegazirkel/risingworld/adminutils/mapsource/LocalMapDataProvider.java) and [SQLite integration tests](../../src-test/de/omegazirkel/risingworld/adminutils/mapsource/LocalMapDataProviderTest.java)
- [`MapChunkCaptureCoordinator`](../../src/de/omegazirkel/risingworld/adminutils/mapsource/MapChunkCaptureCoordinator.java)
- [`MapChunkSourceStore`](../../src/de/omegazirkel/risingworld/adminutils/mapsource/MapChunkSourceStore.java)
- [`SatelliteCaptureService`](../../src/de/omegazirkel/risingworld/adminutils/render/SatelliteCaptureService.java) checks eligible outdoor camera chunks on a timer, uses the admin resolution, and consults the optional Land Claim frame-status contract before render and storage.
- [`AdminUtilsMapExportService`](../../src/de/omegazirkel/risingworld/adminutils/exports/AdminUtilsMapExportService.java)
- [`MapChunkAcknowledgeRoute`](../../src/de/omegazirkel/risingworld/adminutils/web/MapChunkAcknowledgeRoute.java)
- [`MapChunkSourceStoreTest`](../../src-test/de/omegazirkel/risingworld/adminutils/mapsource/MapChunkSourceStoreTest.java)

## Dependencies

- `rw-plugin-oz-tools/shared-api` — `MapDataBridge` supplies the worker session and shared DTOs. [Call site](../../src/de/omegazirkel/risingworld/AdminUtilsRuntime.java)

- `rw-plugin-oz-land-claim/claims` — optional versioned frame status for satellite capture. [Call site](../../src/de/omegazirkel/risingworld/adminutils/render/LandClaimFrameGuard.java)

## See also

See the [repository index](../README.md) for lifecycle, build and cross-repository dependencies.

MapSetupBridge exposes owner-validated capture, local provider, satellite and raw export controls. Local ownership changes require reload.

The optional legacy info route marks inferred URLs as automaticMap to preserve the stored manual Manager source.
