# Server administration utilities plugin for rising world

[Local map setup / Karteneinrichtung](https://github.com/Devidian/rw-plugin-oz-renderer/blob/main/SETUP.md)

Requires Rising World 0.9.4.5 and OZ Tools 0.44.0. Sleep follows seasonal nightfall. Unchanged satellite images are no longer captured every minute. The admin shortcut is hidden by default.

Long player information now scrolls correctly with mixed Rich Text font sizes.

**Build baseline:** JDK 25 (`--release 25`) and the bundled Rising World PluginAPI 0.9.4.5 JAR.

Collection of utilities to help server admins to manage their servers (logging, anti griefer, etc)

Manager and map consent changes publish a fresh player-status snapshot to the active OZ Tools connector. Revocations also send a targeted event; revoking map consent removes the online player's stored live position locally.

## Current features

All features can be enabled or disabled in `settings.<world>.json`

`blueprintMinPlayHours` requires that many total world play hours before a player can place a blueprint;
`0` disables that restriction. `maxConstructionCountInExternalBlueprints=-1` disables the
server-origin check (the default), `0` checks every blueprint, and a positive value checks only
blueprints with more construction elements than the limit. Admin Utils records all four blueprint
hashes and element counts with the creator's player DB ID in its world-local SQLite database when
a blueprint is created. A match can be placed by any player on the server. Blueprints made before
this recording began have no matching entry and are treated as external when checked. A database
error blocks a placement that needs an origin check.
At startup, Admin Utils checks that the runtime PluginAPI provides all blueprint count and hash
methods on both events. If any are missing, it logs a warning and disables provenance recording,
origin checks, and blueprint event reports; the existing play-hour rule remains active.

`blueprintAdminExempt=true` lets admins bypass both the play-hour and origin rules; set it to
`false` to enforce both rules for admins too. Rejected placements show a localized native error
dialog. Blueprint creation and placement decisions are available in OZ Events. Attempts to interact with or leash protected NPCs are
cancelled; the first attempt warns, attempts two through five warn and hurt,
and each sixth attempt leads to a real-time prison sentence. The first is ten
minutes, and each later sentence grows by ten minutes. Escalation state is
stored in the Admin Utils database.

### New-player info panel

Admins can enable an optional login info panel with `newPlayerInfo.enabled=true` and configure the text with `newPlayerInfo.text`.
Long text is shown in a vertical scroll view. The centered panel size can be adjusted with
`newPlayerInfo.widthPercent` (20-95, default 42) and `newPlayerInfo.heightPercent` (24-95, default 36).
Players can close it for the current login with `OK` or persistently hide it with `Do not show again` / `Nicht wieder anzeigen`.
The player settings panel lets players re-enable the info panel and hide or show the Admin Utils shortcut in `/ozt` and the inventory shortcut overlay.

### Mount protection

If you interact with a mount the first time, it will be named with [PLAYER_ID]::[NAME] and now its yours.

If anyone else tries to interact with it, they will be warned and for every additional attempt they are punished more until ban.

When `enablePrison=true`, mount theft kick/ban escalation first tries to send the player to the nearest enabled prison.
If no usable prison exists, the existing kick/ban punishment remains the fallback.

### Prison moderation

Admin Utils can manage prison zones for moderation workflows.

- Enable the feature with `enablePrison=true`.
- Stand inside an existing Rising World area and open the Admin Utils menu.
- Use `Manage zone` / `Zone verwalten` to create a prison record for the current area.
- Admins can open `Other zones` / `Andere Zonen` from the radial menu outside any prison zone to edit existing prisons.
- Set the prison spawn to the admin's current position and keep the area enabled.
- Prisoners receive the bundled `ozau-prisoner` area permission, are teleported to the prison spawn, and their inventory is stored for release.
- The transfer stabilizes the player before moving them so prison replacement does not reuse the old theft kill path.
- Active prisoners are returned to the prison spawn on spawn, preventing normal bed spawn from bypassing imprisonment.
- `showPrisonZoneIndicator=true` shows the shared Tools indicator while players stand inside an enabled prison zone.
- Pardon and release restore the saved spawn position and serialized inventory. Offline real-time sentences are restored on next login.

Prison data is stored in the existing SQLite database. Migrations are additive: existing `prisons` and `prisoners` tables are kept, and missing prisoner restore/audit columns are added automatically.
The feature is disabled by default, so updating the plugin does not change mount-theft punishment until `enablePrison=true` and at least one prison zone exists.

### Sleep Announcement

When players go to bed during the seasonal night, all players receive an announcement.
Players that are idle for a while can optionally be kicked.
If `enableSpeedUpTime=true`, the server advances to the seasonal wake-up time when at least two players are online and at least half are sleeping. Only normally elapsed game time counts towards prison sentences.
Sleep and night-skip events are available in OZ Events.

## Commands

- `/au`: open the Admin Utils menu.
- `/au status` or `/au info`: open the shared Tools Info/Status panel.
- `/au restart` or `/ozrestart`: request a server restart when `allowRestart=true`.

### Server restart

Admin Utils owns manual and scheduled server restarts. Set `restartTimed=true`
and configure `restartTimes` as `HH:mm` values separated by `|` in the zone
selected by `restartTimeZone`. The default `system` preserves the server's
local time zone; set an IANA zone such as `Europe/Berlin` to use that wall clock
regardless of the server's time zone. Invalid entries are skipped. A restart
scheduled sufficiently far ahead is announced 10 and 5 minutes beforehand in
each online player's language, in both chat and an on-screen message. A restart
waits for the last player to disconnect; `forceRestartAfter` optionally kicks
remaining players after that many minutes. `0` waits indefinitely. A pending
restart locks new logins. During a forced-restart wait, players receive a
visible minute-by-minute countdown.

The default `useShutdownNotRestart=false` sends the native `restart`
command. Setting it to `true` sends `shutdown`; the host must restart the
process if automatic startup is desired. The Discord Connect `/restart` slash
command and `/dc restart` forward to this service when Discord Connect is installed.

When upgrading, copy `allowRestart`, `restartAdminOnly`, `restartMinimumTime`,
`restartTimed`, `restartTimes`, `forceRestartAfter`, and `useShutdownNotRestart`
manually from Discord Connect's `settings.<world>.json` into Admin Utils' world
JSON settings. Check the new values before enabling `restartTimed`; Discord
Connect no longer reads these keys. Keep a copy of the previous JSON file for
rollback. To roll back, restore the previous plugin builds and settings files.
If the old schedule used the server time zone, leave `restartTimeZone=system`.

## Map source capture

Map source capture is disabled by default with `enableMapGen=false`. When
enabled, Admin Utils records raw height and texture data for the chunk an
eligible player leaves. `onlyAdminMapGen=true` restricts capture triggers to
admins. `mapGenChunkCooldownSeconds=60` prevents the same chunk from being
captured repeatedly when players move back and forth across one boundary.
`mapGenChunkScanRadius=0` preserves departed-chunk-only capture. Values up to
the maximum `5` capture a filled square centered on the departed chunk, with
`(2r + 1)^2` candidate chunks. Accepted chunks are scanned center-first in
ring order at no more than one chunk per plugin tick; cooldown and pending
checks still apply independently to every chunk.
These settings are available through the Admin Utils admin settings UI.

Source records are stored in the world-scoped Admin Utils SQLite database for
the active renderer. Admin Utils does not generate PNG map tiles or a
tile pyramid. A successful database insert/update writes the debug-level log
`chunk <x> <z> updated in <ms>ms`.

Optional terrain retention uses `mapSourceCleanupEnabled=false` by default and
`mapRendererAckToken` (a private random token of at least 32 characters in
`settings.<world>.json`). Give the same token to the renderer as `mapAckToken`
in its server config. After the
renderer has stored a chunk and rendered its tile, it POSTs its coordinates,
content hash and change time to `/plugins/oz---admin-utils/map-ack` with a
`Bearer` token. Only the current matching version is acknowledged. A background
job removes up to 1000 acknowledged chunks per minute once seven days have
passed since their last successful surface scan. An unchanged scan renews that
seven-day period without changing the map export cursor. If the renderer is
unreachable or acknowledgement fails, rows remain. Enable cleanup only after
a complete renderer sync and keep the renderer's persistent tile/cache volume.
Use one authoritative renderer per world while cleanup is enabled; independent
renderers are not tracked separately by the acknowledgement state.
If that volume is lost, chunks older than the retention window cannot be
reconstructed until players visit them again. Deleting rows frees SQLite pages
for reuse, limiting future file growth; physical file size may remain high.
The token and cleanup switch are optional for normal plugin and renderer operation.

### Local renderer

Set `localMapDataConsumerEnabled` to `true` in the world settings and reload
the plugins with the matching OZ Tools build (0.44.0 with `MapDataBridge`).
The default is `false`. Local mode enables the in-process provider and
disables the HTTP acknowledgement route. Existing HTTP reads remain
available under the existing exposure settings.

Local terrain and satellite acknowledgements persist separately from external
ingestion state. Terrain cleanup, when enabled, uses acknowledgements from the
selected consumer. Local mode needs no acknowledgement token. On switching
modes, the newly selected renderer can process only retained sources and new
captures. Keep cleanup off during transitions that require a full rebuild
from source data. See the [bridge integration status](docs/active/map-data-provider.md).


Admin Utils also contains route-ready export DTOs/services for native
plugin routes. Prepared exports cover map source chunks with `lastChange`
cursor filtering, complete persisted player snapshots with current live
positions, masked server configuration, and world area geometry. Route
exposure flags are available in `settings.<world>.json`: `exposeMapData`,
`exposePlayerData`, `exposeServerConfig`, and `exposeWorldAreas`.
While `exposePlayerData=true`, Admin Utils also keeps a bounded runtime
position snapshot in `live_player_positions_v1`. The default
`livePlayerPositionIntervalSeconds=1` may be raised up to 30 seconds. Disabling
player exposure clears the snapshot; the player export continues to use
persisted `Player.db` coordinates through the PluginAPI.
When native player queries are unsupported, the export opens `Player.db` with
the OZ Tools read-only SQLite reader, preserving the game-owned WAL.
World area geometry is intentionally owned by Admin Utils because it comes from
the Rising World world database rather than from LandClaim plugin persistence.

## Native webserver test route

Admin Utils registers the native PluginAPI webserver probe
`/oz-admin-utils-test`. It remains unavailable until an administrator sets
`enableWebserverTestRoute=true`; enable it only on Development while testing
the game API. A `GET` then returns the fixed JSON response
`{"schemaVersion":1,"service":"oz-admin-utils","status":"ok"}`. All other
methods return `405`, and the disabled route returns `404`.

The opt-in `info` route is the first production native data route. Set
`exposeNativeInfo=true` together with an absolute `nativeMapUrl`, the numeric
Steam `nativeAdminUid`, and optional comma-separated `nativeAdmins`. It is
available through the game-managed `/plugins/oz---admin-utils/info` prefix and
returns only those validated public metadata fields; it never exposes server
configuration or passwords. Invalid or incomplete configuration keeps the
route unavailable.

Admin Utils also registers native `map`, `playerlist`, and `world-areas`
handlers. Their existing `exposeMapData`, `exposePlayerData`, and
`exposeWorldAreas` flags independently control availability. The map handler
always paginates: a missing `limit` means 100 chunks, and values outside
`1-100` are rejected. It retains `lastChange` and `offset` cursor semantics
for the map renderer. Exactly one map export may run at a time; concurrent
requests receive `429` with `Retry-After: 1` before any database or JSON work
starts.

`GET /plugins/oz---admin-utils/map` is public when `exposeMapData=true`
(the existing default). Installing this version therefore makes enabled terrain
exports accessible without a connector credential. Set `exposeMapData=false`
in `settings.<world>.json` to return 404 instead. Other native exports continue
through the Tools authorization guard. Only terrain chunk data is published by
this exception, including heights, textures, biome/region and change metadata;
it does not expose player positions or server configuration.

Standalone renderers can point their `baseUrl` at the game HTTP server directly.
No Manager proxy, pairing or private connector credential is required. Existing
GET-only handling and pagination bounds remain in effect.

Satellite capture uses the same `exposeMapData` switch.
`GET /plugins/oz---admin-utils/sat-changes` returns up to 100 stored image
changes per page (`lastChange`, `limit`, `offset`).
`sat-tile?x=<chunkX>&z=<chunkZ>&res=<pixels>` returns PNG bytes. Images are
stored under `satellite/source/` and indexed in `satellite_chunks_v1`.

With `allowRenderWorld=true`, players can enable satellite capture in their
plugin settings. The player setting defaults to off. Admin Utils checks the
current outdoor camera chunk every three seconds. Missing images, resolution
changes and changes in the terrain export are eligible on the next check.
Existing tiles are also eligible for refresh after one minute so construction
and other visual changes are captured independently of terrain export. The
admin setting `maxRenderWorldResolution` sets the capture size in pixels for
all players. Supported sizes are 64, 128, 256, 512 and 1024.

When Land Claim is loaded, all three frame views must be off and their frames
removed. A capture is retried if the camera leaves the chunk, the frame state
changes, or no usable PNG comes back. An older Land Claim without the
frame-status contract prevents capture.

The native `server-config` handler uses the existing `exposeServerConfig` flag
and reads `server.properties` two directory levels above the plugin directory.
Password-bearing keys remain masked as `***`.

## Contributor Workflow

- Review `AGENTS.md`, `PLANS.md`, `.codex/agents.toml`, and `.codex/skills/` before making structural changes.
- Verify Rising World API usage with `scripts/verify-plugin-api.sh` when adding or changing API calls.
- Run `mvn -B -DskipTests package` and `mvn -B test` before release-facing changes are merged.
- Use `RUNTIME_TESTING.md` and `scripts/docker-runtime-smoke.sh <PluginFolderName>` for runtime smoke tests when behavior changes need server validation.
- Keep `README.md` and `HISTORY.md` current and use Conventional Commit titles for commits and PRs.

## JSON-only distribution

Settings defaults (`settings.default.json`) and translations (`i18n/*.json`)
are shipped only as JSON. Legacy default and translation `.properties` files
are no longer included. Runtime settings remain world-scoped as
`settings.<world>.json`; migration of an existing `settings.properties` and
its backup remains supported. Updating the package does not delete old files
already present on the server. Use `mvn clean package` for a fresh local
package; ZIP assembly also excludes stale legacy settings and translations.

## Maintenance

Sleep restores only a speed still owned by its active session. Shutdown logs cached prison write failures and continues other cleanup.

## OZ Events integration

Event reports use the optional OZ Events provider. Install OZ Tools 0.44.0 or later before installing this plugin.
Gameplay continues when OZ Events is absent. Legacy Discord event channel and thread settings in existing world settings files are ignored. Configure the event language, retention and
optional Discord forwarding in OZ Events. Forwarding is disabled by default and
legacy settings do not enable it. Discord Connect 0.25.2 or later provides the optional threaded transport.

The Events settings list lets server administrators enable or disable each event code.
All event codes are enabled when no setting exists. These switches control event
reporting independently of gameplay and local operational logging.

Discord Connect retains its dedicated restart commands and restart-status integration.
