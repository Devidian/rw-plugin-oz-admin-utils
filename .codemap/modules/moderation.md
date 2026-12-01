# Prison, theft protection, operational restart and runtime event handling
<!-- codemap-id: rw-plugin-oz-admin-utils/moderation -->

## Responsibility

Prison, theft protection, operational restart and runtime event handling. Prison data is owned by this plugin. Discord Connect invokes the restart facade when available.

## Source and tests

- [Sleep time controller](../../src/de/omegazirkel/risingworld/adminutils/SleepTimeController.java) computes the next seasonal wake-up time without changing the configured time speed. [Sleep state tests](../../src-test/de/omegazirkel/risingworld/adminutils/SleepTimeControllerTest.java) cover the sleep threshold and midnight, season, and year rollover.
- [`AdminUtilsRuntime`](../../src/de/omegazirkel/risingworld/AdminUtilsRuntime.java)
- [`PrisonIncarcerationService`](../../src/de/omegazirkel/risingworld/adminutils/PrisonIncarcerationService.java)
- [`PrisonReleaseService`](../../src/de/omegazirkel/risingworld/adminutils/PrisonReleaseService.java)
- [`PrisonerStore`](../../src/de/omegazirkel/risingworld/adminutils/db/PrisonerStore.java)
- [`ServerRestartService`](../../src/de/omegazirkel/risingworld/adminutils/restart/ServerRestartService.java)

See the [repository index](../README.md) for lifecycle, build and cross-repository dependencies.

## Dependencies

- `rw-plugin-oz-tools/shared-api` — optional administrative audit events through EventBridge. [Call site](../../src/de/omegazirkel/risingworld/AdminUtilsRuntime.java)
- `rw-plugin-oz-discord-connect/discord` — optional restart status notifications through the Tools bridge. [Call site](../../src/de/omegazirkel/risingworld/adminutils/restart/RestartDiscordNotifier.java)
- `rw-plugin-oz-tools/persistence` — cached prison and prisoner storage with final flush. [Call site](../../src/de/omegazirkel/risingworld/AdminUtilsRuntime.java)
