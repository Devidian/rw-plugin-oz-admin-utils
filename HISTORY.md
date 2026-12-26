# History / Changelog / Commitlog

<https://www.conventionalcommits.org/en/v1.0.0/>

## [0.20.0] - 2026-12-26

- Expose capture settings through the map setup assistant. New installations keep raw map export off.
- Keep inferred native URLs separate from manual Manager sources.

## [0.19.0] - 2026-12-25

- Add the optional world-local map source provider with independent version-specific progress for terrain and satellite.

## [0.18.0] - 2026-12-18

- Sleep follows seasonal nightfall. Unchanged satellite images are no longer captured every minute. The admin shortcut is hidden by default.
- The satellite index adds two compatible timestamp columns. Set satelliteRefreshIntervalSeconds to 60 to opt back into periodic refresh. The default is 0. Live position and area exports now use double precision.
- Requires Rising World 0.9.4.5 and OZ Tools 0.37.0.

## [0.17.2] - 2026-12-11 | Player information layout

- Fix long player information with mixed Rich Text font sizes so its final lines remain accessible. Preserve the full configured text when editing.

## [0.17.1] - 2026-12-01 | Rising World 0.9.4

- Build for Rising World Plugin API 0.9.4.
- Skip the night to the seasonal wake-up time when enough players sleep.
- Use the admin satellite resolution, retry eligible captures, and prevent Land Claim frames from appearing in satellite images.
- Include the game-provided blueprint bounds and signatures in provenance reporting.

## [0.17.0] - 2026-11-28 | OZ Events integration

- Administrative events for players, world changes, blueprints and theft are available through OZ Events. Each event type can be enabled individually. Existing Discord event routing settings are ignored. Dedicated Discord restart integration remains available.
- Requires OZ Tools 0.31.0 or later. OZ Events is optional.

## [0.16.1] - 2026-11-27 | OZ Admin Utils sleep and cache reliability

- Sleep restores the original clock speed only when the active sleep session still owns it. Waking one of several sleeping players keeps the session active when appropriate.
- Shutdown reports failed prison-cache writes and continues other cleanup. The bundled prison permission template uses the shared Tools copier, preserving local files by default.

Requires OZ Tools 0.30.0.

## [0.15.2] - 2026-11-06 | Optional map source retention

- feat: acknowledge rendered map chunks per version and remove confirmed source data seven days after its last scan, in bounded background batches when explicitly enabled.
- fix: provide complete German and English labels and descriptions for the cleanup setting and export-route group.

## [0.15.1] - 2026-10-16 | Blueprint API compatibility

- fix: check for blueprint count and hash methods at startup before enabling provenance and blueprint Discord reports; retain the play-hour rule on older PluginAPI builds.

## [0.15.0] - 2026-10-16 | Server blueprint provenance

- feat: record server-created blueprint signatures and optionally block external blueprints above a configurable construction count.
- feat: let admins bypass both blueprint placement rules by default and report blueprint creation and placement attempts to optional Discord channels.

## [0.14.1] - 2026-10-15 | Discord event threads

- feat: Route Admin Utils Discord event reports into configurable per-route threads.

## [0.14.0] - 2026-10-13 | Prison management outside zones

- feat: let administrators open the prison management overlay outside a prison zone and edit existing prison records.

## [0.13.1] - 2026-10-06 | Restart ownership and read-only player export

- fix: announce scheduled restarts 10 and 5 minutes beforehand and repeat the forced-restart countdown in localized chat and on-screen messages.
- feat: own scheduled and manual server restarts, including Discord command delegation.
- fix: support an explicit restart time zone while preserving server-local schedules by default.
- fix: use a read-only SQLite connection for persisted player export fallback
  so Manager queries cannot remove the game-owned player WAL.

## [0.13.0] - 2026-09-25 | Blueprint and NPC protection

- feat: restrict blueprint placement by total world play hours when configured.
- fix: apply the blueprint play-hour requirement to administrators too.
- feat: protect NPCs against leashing and escalate repeated protected-animal theft to prison.
- change: group Discord channel IDs and use ID 0 to disable event reports.

## [0.12.0] - 2026-09-23 | JSON-only settings and prison timer

- change: use JSON-only world settings; legacy `settings.properties` values must be transferred manually.
- fix: show a prisoner-only sentence countdown below the Land Claim zone overlay and advance game-time sentences while the inmate is online.
- fix: remove an inmate record after successful release restoration.

## [0.11.2] - 2026-09-18 | Release pipeline compatibility

- fix: install PluginAPI 0.9.3.2 in release validation and publishing workflows.

## [0.11.1] - 2026-09-18 | Server-information overlay

- fix: compact the optional server-information overlay and calculate its scroll content from visible Rich Text, preventing scrollable trailing blank space.
- fix: keep the final information lines visible and remove the Admin Utils-only administrator hint from player settings.

## [0.11.0] - 2026-09-14 | Experimental RenderWorld

- feat: add default-off experimental RenderWorld dispatch for opted-in players entering changed outdoor chunks.
- feat: provide server, administrator, and player opt-ins with bounded player-selected resolution.
- fix: localize the experimental PluginSettings in German and English and align the player resolution control with the standard settings card.

## [0.10.3] - 2026-09-11 | Plugin-setting localization

- fix: add German and English labels for native map and player-position settings.

## [0.10.2] - 2026-09-08 | Bounded terrain map export

- fix: bound native terrain-map responses to 100 chunks and reject concurrent exports before they can exhaust game-server memory.

## [0.10.1] - 2026-09-07 | Public renderer map

- fix: make the enabled terrain map export available to standalone renderers while retaining authentication for all other native exports.
- build: ship JSON settings and translations only; retain existing-server migration and backups.

## [0.10.0] - 2026-09-05 | Native Manager exports

- feat: add an opt-in native PluginAPI webserver test route for validating game-managed plugin HTTP routes.
- feat: add the opt-in native Admin Utils `info` route with validated public map and administrator metadata for the Manager migration.
- feat: expose Admin Utils map, player-list, and world-area exports through native PluginAPI handlers.
- feat: expose masked server configuration through the native PluginAPI route.
- change: migrate Admin Utils settings and translations to JSON while retaining existing administration data.

## [0.9.1] - 2026-08-12 | Mount release safeguards

- feat: let mount owners release a mount by unsaddling it outside their own property, with an opt-in player setting for releasing it on their own property.

## [0.9.0] - 2026-08-04 | Live player map positions

- feat: sample connected-player positions into a bounded world-scoped live map snapshot
- feat: add configurable one-to-thirty-second live position sampling

## [0.8.11] - 2026-07-24 | Shared runtime bridges

- refactor: use the synchronized optional Discord bridge for configured bot-language messages
- refactor: keep the plugin entry point limited to lifecycle wiring and event delegation
- change: update the shared OZ Tools dependency to version 0.23.8

## [0.8.9] - 2026-07-21 | Standalone Discord bridge

- fix: remove the Discord Connect build dependency while preserving optional bridge behavior

## [0.8.8] - 2026-07-20 | Prison-zone administration

- feat: manage the current and other prison zones from one tabbed overlay
- feat: restore prison dissolution with mandatory confirmation in both the overlay and radial menu
- fix: keep prison tables and action labels within their available space

## [0.8.7] - 2026-07-20 | Advanced button controls

- change: use the shared OZ Tools button controls in administration overlays

## [0.8.6] - 2026-07-20 | Discord channel settings

- change: theft reports use their configured Discord channel ID directly

## [0.8.5] - 2026-07-20 | Update metadata

- change: publish the canonical GitHub release source for OZ Tools update management

## [0.8.4] - 2026-07-14 | Icon set and admin UI polish

- change: reuse the shared OZTools info-status icon and remove the obsolete Admin Utils info asset
- change: rename Admin Utils icon keys to their final semantic names
- feat: add route-ready Admin Utils map export DTOs/services with `lastChange` filtering
- feat: add route-ready Admin Utils plugin-list, player-data, server-config, and world-area export services
- feat: add future native route exposure flags for map data, plugin list, player data, server config, and world areas
- docs: record Admin Utils ownership of future world-area geometry exports

## [0.8.2] - 2026-06-21 | Player info panel sizing

- fix: keep long new-player information text inside a vertically scrollable panel
- feat: add admin-configurable centered panel width and height percentages

## [0.8.1] - 2026-06-14 | Worker diagnostics

- feat: log map source persistence worker lifecycle through Tools diagnostics

## [0.8.0] - 2026-06-13 | Map chunk scan radius

- feat: add configurable square map chunk scan radius with center-first tick-distributed capture
- change: increase the default per-chunk map capture cooldown from 30 to 60 seconds

## [0.7.0] - 2026-06-13 | Raw map source capture

- feat: replace command-driven plugin PNG generation with settings-controlled departed-chunk source capture
- feat: add the V2 map source schema, deterministic blob/hash contract, dedicated SQLite lifecycle, and idempotent upsert
- feat: add per-chunk map capture cooldown and debug timing logs for successful source updates
- change: remove `/au mapgen` and all plugin-side PNG, metadata, and tile-pyramid generation

## [0.6.0] - 2026-06-08 | New-player information panel

- fix: handle player death causes newer than the bundled PluginAPI without failing the event handler
- fix: prevent theft prison replacements from applying lethal punishment before incarceration
- fix: widen the prison detail pardon action button
- feat: add optional admin-managed new-player info panel with persistent player opt-out
- fix: edit new-player info text as multiline admin text with a larger character limit
- feat: add Admin Utils player settings for info-panel re-enable and shortcut visibility
- change: register Admin Utils with shared player-aware shortcut visibility and close SQLite on shutdown

## [0.5.0] - 2026-05-26 | Player settings text wrapping

- fix: keep Admin Utils PlayerSettings guidance cards within the shared Tools settings width
- fix: increase Admin Utils PlayerSettings guidance card height so long localized text remains visible
- change: use the dedicated prison shared-indicator icon for prison-zone signals
- change: widen Admin Utils player settings guidance cards and remove redundant prison-zone radial info buttons
- fix: route theft prison replacement before the old theft kill path and stabilize players during prison transfer
- fix: return active prisoners to the prison spawn on spawn to block normal bed-spawn bypasses
- feat: add shared Tools prison-zone indicator with `showPrisonZoneIndicator`
- feat: add Admin Utils radial Info/Status menu action with the shared Tools info icon
- feat: add shared Tools Info/Status panel content for Admin Utils and route `/au status` to it
- feat: complete grouped admin settings metadata and i18n labels for Admin Utils settings
- fix: restore colored one-line plugin welcome message
- build: align bundled PluginAPI jar and Maven dependency version
- feat: add additive prison prisoner persistence fields for future release, inventory restore, and audit workflows
- feat: add disabled-by-default prison settings and configurable theft sentence durations
- feat: add Admin Utils prisoner area permission template initialization
- feat: add admin radial prison zone management entry point
- feat: add radial prison creation, name sync, and spawn setup
- feat: add prison detail inmate table with pardon action
- feat: add prison incarceration service with nearest-prison selection, spawn capture, permission assignment, inventory serialization, and teleport
- feat: add prison release service with spawn/inventory restore, permission cleanup, and offline realtime sentence completion on login
- feat: route mount theft kick/ban escalation into prison when enabled, with existing punishment fallback if no prison is available
- docs: add prison setup, migration, and runtime validation guidance
- change: replace Admin Utils player settings placeholder with localized settings guidance
- change: document prison Package 1 persistence audit and migration scope

## [0.4.4] - 2026-03-19 | Sleep time acceleration and release workflow polish

- docs: standardize agent prompts, PR checklist, and runtime smoke-test guidance
- build: add API verification helper and stricter CI/release validation flow
- build: package only `README.md` and `HISTORY.md` into release artifacts

- feat: add optional sleep time acceleration when at least 50% of online players are sleeping
- feat: add optional Discord notifications for sleep speed-up and reset events
- change: disable kicking idle players during sleep by default in `settings.default.properties`

## [0.4.3] - 2026-02-10 | Mount ownership and sleep idle fixes

- feat: added option to disable mount ownership
- feat: added option to force mount ownership only in areas
  - player must be in an area where he has `area_addplayer` permission
- fix: remove on hit debug message broadcast
- fix: theft messages not properly removed for each player
- fix: ignore player idle time if player state is sleeping

## [0.4.0] - 2026-02-05 | Event logging (moved from DiscordConnect)

- feat: event logging implemented (from DiscordConnect)
  - all events can be enabled or disabled:
    - player deaths
    - player connect / disconnect
    - player removes object
    - player destroys object
    - npc death by non player
    - mount death by player
    - (all) animal death by player
    - season changes
    - weather changes
    - player teleport events
  - (optional) logging to discord by setting the channelId
    - can be configured for each event

## [0.3.0] - 2026-02-04 | Custom Mount Names, Sleep-Announcement-Feature

- feat: moved sleep announcement from tools to this plugin
  - announcement now only triggered during sleep time (default 21-7)
  - players can be kicked when afk (optional, default on)
  - afk timeout can be configured in settings
- refactor: allow custom names after ownership-prefix

## [0.2.0] - 2026-02-04 | Discord integration and logging

- feat: DiscordConnect integration (optional, default off)
- feat: log theft attempts (default on)
- fix: missing english translations

## [0.1.0] - 2026-02-04 | Initial commit / mount theft protection

- feat: mount theft protection
