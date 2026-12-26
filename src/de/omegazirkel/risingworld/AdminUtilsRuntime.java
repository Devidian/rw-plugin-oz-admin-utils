package de.omegazirkel.risingworld;

import java.nio.file.Path;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.Arrays;

import com.google.gson.Gson;

import de.omegazirkel.risingworld.adminutils.DiscordConnect;
import de.omegazirkel.risingworld.adminutils.AdminUtilsPluginInfoStatusProvider;
import de.omegazirkel.risingworld.adminutils.PermissionFileUtil;
import de.omegazirkel.risingworld.adminutils.PluginGUI;
import de.omegazirkel.risingworld.adminutils.PrisonIncarcerationService;
import de.omegazirkel.risingworld.adminutils.PrisonReleaseService;
import de.omegazirkel.risingworld.adminutils.PluginSettings;
import de.omegazirkel.risingworld.adminutils.SleepTimeController;
import de.omegazirkel.risingworld.adminutils.blueprint.BlueprintProvenanceStore;
import de.omegazirkel.risingworld.adminutils.blueprint.BlueprintApiSupport;
import de.omegazirkel.risingworld.adminutils.blueprint.BlueprintService;
import de.omegazirkel.risingworld.adminutils.mapsource.LocalMapDataProvider;
import de.omegazirkel.risingworld.adminutils.mapsource.MapChunkSourceStore;
import de.omegazirkel.risingworld.tools.bridge.MapDataBridge;
import de.omegazirkel.risingworld.tools.bridge.MapSetupBridge;
import de.omegazirkel.risingworld.adminutils.mapsource.MapChunkCleanupService;
import de.omegazirkel.risingworld.adminutils.mapsource.RisingWorldMapChunkCapture;
import de.omegazirkel.risingworld.adminutils.render.RenderWorldService;
import de.omegazirkel.risingworld.adminutils.render.SatelliteCaptureService;
import de.omegazirkel.risingworld.adminutils.render.SatelliteImageStore;
import de.omegazirkel.risingworld.adminutils.live.LivePlayerPositionCapture;
import de.omegazirkel.risingworld.adminutils.live.LivePlayerPositionStore;
import de.omegazirkel.risingworld.adminutils.db.PrisonService;
import de.omegazirkel.risingworld.adminutils.db.PrisonStore;
import de.omegazirkel.risingworld.adminutils.db.PrisonerService;
import de.omegazirkel.risingworld.adminutils.db.PrisonerStore;
import de.omegazirkel.risingworld.adminutils.db.ProtectedNpcTheftStore;
import de.omegazirkel.risingworld.adminutils.db.entities.Prison;
import de.omegazirkel.risingworld.adminutils.db.entities.Prisoner;
import de.omegazirkel.risingworld.adminutils.ui.AdminUtilsPlayerPluginData;
import de.omegazirkel.risingworld.adminutils.ui.AdminUtilsPlayerPluginSettings;
import de.omegazirkel.risingworld.adminutils.ui.NewPlayerInfoOverlay;
import de.omegazirkel.risingworld.adminutils.ui.PrisonSentenceOverlay;
import de.omegazirkel.risingworld.adminutils.ui.PrisonZoneIndicatorProvider;
import de.omegazirkel.risingworld.adminutils.restart.ServerRestartService;
import de.omegazirkel.risingworld.adminutils.web.WebserverTestRoute;
import de.omegazirkel.risingworld.adminutils.web.AdminUtilsInfoExport;
import de.omegazirkel.risingworld.adminutils.web.AdminUtilsInfoRoute;
import de.omegazirkel.risingworld.adminutils.web.NativeJsonExportRoute;
import de.omegazirkel.risingworld.adminutils.web.MapChunkAcknowledgeRoute;
import de.omegazirkel.risingworld.adminutils.web.SatelliteTileRoute;
import de.omegazirkel.risingworld.adminutils.exports.AdminUtilsMapExportService;
import de.omegazirkel.risingworld.adminutils.exports.AdminUtilsPlayerExportService;
import de.omegazirkel.risingworld.adminutils.exports.AdminUtilsWorldAreaExportService;
import de.omegazirkel.risingworld.adminutils.exports.AdminUtilsServerConfigExportService;
import de.omegazirkel.risingworld.tools.AreaUtils;
import de.omegazirkel.risingworld.tools.Colors;
import de.omegazirkel.risingworld.tools.I18n;
import de.omegazirkel.risingworld.tools.bridge.AuditEvent;
import de.omegazirkel.risingworld.tools.bridge.EventBridge;
import de.omegazirkel.risingworld.tools.bridge.EventMessage;
import de.omegazirkel.risingworld.tools.OZLogger;
import de.omegazirkel.risingworld.tools.PlayerSettings;
import de.omegazirkel.risingworld.tools.db.SQLiteConnectionFactory;
import de.omegazirkel.risingworld.tools.settings.PlayerPluginAdminSettings;
import de.omegazirkel.risingworld.tools.ui.AssetManager;
import de.omegazirkel.risingworld.tools.ui.MenuItem;
import de.omegazirkel.risingworld.tools.ui.PlayerPluginSettingsOverlay;
import de.omegazirkel.risingworld.tools.ui.PluginInfoStatusProviders;
import de.omegazirkel.risingworld.tools.ui.PluginMenuManager;
import de.omegazirkel.risingworld.tools.ui.PluginShortcutVisibility;
import de.omegazirkel.risingworld.tools.ui.SharedIndicators;
import net.risingworld.api.Plugin;
import net.risingworld.api.Server;
import net.risingworld.api.database.WorldDatabase.Target;
import net.risingworld.api.database.WorldDatabase;
import net.risingworld.api.definitions.Npcs;
import net.risingworld.api.definitions.Npcs.Behaviour;
import net.risingworld.api.definitions.WeatherDefs;
import net.risingworld.api.events.npc.NpcAddSaddleEvent;
import net.risingworld.api.events.npc.NpcDamageEvent;
import net.risingworld.api.events.npc.NpcDamageEvent.Cause;
import net.risingworld.api.events.npc.NpcDeathEvent;
import net.risingworld.api.events.npc.NpcRemoveSaddleBagEvent;
import net.risingworld.api.events.npc.NpcRemoveSaddleEvent;
import net.risingworld.api.events.player.PlayerChangeStateEvent;
import net.risingworld.api.events.player.PlayerCreateBlueprintEvent;
import net.risingworld.api.events.player.PlayerCommandEvent;
import net.risingworld.api.events.player.PlayerConnectEvent;
import net.risingworld.api.events.player.PlayerDeathEvent;
import net.risingworld.api.events.player.PlayerDisconnectEvent;
import net.risingworld.api.events.player.PlayerHitNpcEvent;
import net.risingworld.api.events.player.PlayerEnterChunkEvent;
import net.risingworld.api.events.player.PlayerMountNpcEvent;
import net.risingworld.api.events.player.PlayerNpcInteractionEvent;
import net.risingworld.api.events.player.PlayerNpcLeashEvent;
import net.risingworld.api.events.player.world.PlayerPlaceBlueprintEvent;
import net.risingworld.api.events.player.PlayerSpawnEvent;
import net.risingworld.api.events.player.PlayerTeleportEvent;
import net.risingworld.api.events.player.world.PlayerDestroyObjectEvent;
import net.risingworld.api.events.player.world.PlayerRemoveObjectEvent;
import net.risingworld.api.events.world.SeasonChangeEvent;
import net.risingworld.api.events.world.WeatherChangeEvent;
import net.risingworld.api.objects.Area;
import net.risingworld.api.objects.Npc;
import net.risingworld.api.objects.Player;
import net.risingworld.api.objects.Player.State;
import net.risingworld.api.utils.GameDate;
import net.risingworld.api.utils.Quaternion;
import net.risingworld.api.utils.SpawnPointType;
import net.risingworld.api.utils.Vector3i;
import net.risingworld.api.utils.Utils.ChunkUtils;
import net.risingworld.api.utils.Vector3d;
import net.risingworld.api.utils.Vector3f;

class AdminUtilsRuntime extends Plugin {
	static final String pluginCMD = "au";
	static final String PRISONER_AREA_PERMISSION_FILE = "ozau-prisoner.json";
	static final String PRISONER_AREA_PERMISSION = "ozau-prisoner";
	private static final String WEBSERVER_TEST_ROUTE = "oz-admin-utils-test";
	private static final String WEBSERVER_INFO_ROUTE = "info";
	private static final String WEBSERVER_MAP_ROUTE = "map";
	private static final String WEBSERVER_MAP_ACK_ROUTE = "map-ack";
	private static final String WEBSERVER_SAT_CHANGES_ROUTE = "sat-changes";
	private static final String WEBSERVER_SAT_TILE_ROUTE = "sat-tile";
	private static final String WEBSERVER_PLAYERLIST_ROUTE = "playerlist";
	private static final String WEBSERVER_WORLD_AREAS_ROUTE = "world-areas";
	private static final String WEBSERVER_SERVER_CONFIG_ROUTE = "server-config";
	private static final int MAP_EXPORT_PAGE_SIZE = 100;
	static final Colors c = Colors.getInstance();
	private static I18n t = null;
	private static PluginSettings s = null;
	private ProtectedNpcTheftStore protectedNpcTheftStore;
	private de.omegazirkel.risingworld.tools.privacy.PlayerErasureService.Registration erasureRegistration;
	private BlueprintService blueprintService;
	private final java.util.Map<Integer, Long> recentProtectedNpcAttempts = new java.util.HashMap<>();
	private static PluginGUI gui;
	public static String name;
	public static Connection sqliteCon;
	public static PlayerSettings ps;
	private static PrisonStore prisonStore;
	private static PrisonerStore prisonerStore;
	private static PrisonService prisonService;
	private static PrisonerService prisonerService;
	private static PrisonIncarcerationService prisonIncarcerationService;
	private static PrisonReleaseService prisonReleaseService;
	private MapChunkSourceStore mapChunkSourceStore;
	private boolean localMapConsumer;
	private Runnable removeSetup = () -> {};
    private MapDataBridge.Registration mapDataRegistration;
	private MapChunkCleanupService mapChunkCleanupService;
	private MapChunkAcknowledgeRoute webserverMapAckRoute;
	private RisingWorldMapChunkCapture mapChunkCapture;
	private RenderWorldService renderWorldService;
	private SatelliteCaptureService satelliteCaptureService;
	private LivePlayerPositionCapture livePlayerPositionCapture;
	private LivePlayerPositionStore livePlayerPositionStore;
	private WebserverTestRoute webserverTestRoute;
	private AdminUtilsInfoRoute webserverInfoRoute;
	private NativeJsonExportRoute webserverMapRoute;
	private NativeJsonExportRoute webserverSatChangesRoute;
	private SatelliteTileRoute webserverSatTileRoute;
	private SatelliteImageStore satelliteImageStore;
	private NativeJsonExportRoute webserverPlayerlistRoute;
	private NativeJsonExportRoute webserverWorldAreasRoute;
	private NativeJsonExportRoute webserverServerConfigRoute;
	private WorldDatabase playerDatabase;
	private AutoCloseable playerStatusConnectorFeature;
	private AutoCloseable playerConsentRevokedConnectorFeature;
	private AutoCloseable managerConsentRegistration;
	private AutoCloseable mapConsentRegistration;
	private AutoCloseable managerDecisionRegistration;
	private AutoCloseable mapDecisionRegistration;
	private boolean sleepCallbacksEnabled;
	private boolean sleepCheckQueued;
	private int lastNightWakeUp = -1;
	private volatile boolean prisonGameTimeTickerActive;
	private ServerRestartService restartService;
	private long lastPrisonGameTimeTickMs;

	public static OZLogger logger() {
		return OZLogger.getInstance("OZ.AdminUtils");
	}

	public static OZLogger eventLogger() {
		return logger();
	}

	public static PrisonService prisonService() {
		return prisonService;
	}

	public static PrisonerService prisonerService() {
		return prisonerService;
	}

	public static PrisonIncarcerationService prisonIncarcerationService() {
		return prisonIncarcerationService;
	}

	public static PrisonReleaseService prisonReleaseService() {
		return prisonReleaseService;
	}

	private final I18n t() {
		return I18n.getInstance(name);
	}

	@Override
	public void onEnable() {
		sleepCallbacksEnabled = true;
		name = this.getDescription("name");
			s = PluginSettings.getInstance((AdminUtils) this);
		t = I18n.getInstance(this);
		s.initSettings();
		localMapConsumer = s.localMapDataConsumerEnabled;
		managerConsentRegistration = de.omegazirkel.risingworld.tools.ExternalDataConsent.registerPurpose(
				de.omegazirkel.risingworld.tools.ExternalDataConsent.Purpose.MANAGER,
				() -> de.omegazirkel.risingworld.OZTools.getSettings().webUseWebsockets
						|| (de.omegazirkel.risingworld.OZTools.getSettings().webAllowRoutes && s.exposePlayerData));
		mapConsentRegistration = de.omegazirkel.risingworld.tools.ExternalDataConsent.registerPurpose(
				de.omegazirkel.risingworld.tools.ExternalDataConsent.Purpose.MAP,
				() -> de.omegazirkel.risingworld.OZTools.getSettings().webAllowRoutes && s.exposeMapData);
		managerDecisionRegistration = de.omegazirkel.risingworld.tools.ExternalDataConsent.registerDecisionListener(
				de.omegazirkel.risingworld.tools.ExternalDataConsent.Purpose.MANAGER,
				(dbId, status) -> {
					if (status != de.omegazirkel.risingworld.tools.ExternalDataConsent.Status.ACCEPTED)
						publishPlayerConsentRevoked(dbId, "manager");
					publishPlayerStatus();
				});
		mapDecisionRegistration = de.omegazirkel.risingworld.tools.ExternalDataConsent.registerDecisionListener(
				de.omegazirkel.risingworld.tools.ExternalDataConsent.Purpose.MAP,
				(dbId, status) -> {
					if (status != de.omegazirkel.risingworld.tools.ExternalDataConsent.Status.ACCEPTED
							&& livePlayerPositionStore != null) {
						Player player = Server.getPlayerByDbID(dbId);
						if (player != null) {
							try { livePlayerPositionStore.erasePlayer(player.getUID()); }
							catch (java.sql.SQLException ex) { logger().warn("Map-position erasure failed: " + ex.getMessage()); }
						}
					}
					if (status != de.omegazirkel.risingworld.tools.ExternalDataConsent.Status.ACCEPTED)
						publishPlayerConsentRevoked(dbId, "map");
					publishPlayerStatus();
				});
		restartService = new ServerRestartService((AdminUtils) this);
		restartService.configure(s);
		playerDatabase = getWorldDatabase(Target.Players);
		registerWebserverTestRoute();
		registerWebserverInfoRoute();
		ensureDefaultPermissionFiles();
		initMapChunkSourcePersistence();
		sqliteCon = SQLiteConnectionFactory.open(this);
		initRenderWorldService();
		registerWebserverExportRoutes();
		registerLocalMapDataProvider();
        removeSetup = MapSetupBridge.register("admin", () -> java.util.Map.of(
            "version", getDescription("version"),
            "capture", Boolean.toString(s.enableMapGen),
            "captureActive", Boolean.toString(s.enableMapGen && mapChunkCapture != null),
            "provider", Boolean.toString(s.localMapDataConsumerEnabled),
            "raw", Boolean.toString(s.exposeMapData),
            "rawActive", Boolean.toString(s.exposeMapData && webserverMapRoute != null && OZTools.getSettings().webAllowRoutes),
            "satellite", Boolean.toString(s.allowRenderWorld),
            "admins", Boolean.toString(s.onlyAdminMapGen),
            "radius", Integer.toString(s.mapGenChunkScanRadius),
            "cleanup", Boolean.toString(s.mapSourceCleanupEnabled)),
            (player, action) -> player.isAdmin() && s.configureMap(action));
		try {
			protectedNpcTheftStore = new ProtectedNpcTheftStore(sqliteCon);
		} catch (SQLException ex) {
			logger().error("Failed to initialize protected NPC theft state: " + ex.getMessage());
		}
		boolean blueprintSignaturesAvailable = BlueprintApiSupport.hasSignatures();
		BlueprintProvenanceStore blueprintStore = null;
		try {
			blueprintStore = new BlueprintProvenanceStore(sqliteCon);
		} catch (SQLException ex) {
			logger().error("Failed to initialize blueprint provenance: " + ex.getMessage());
		}
		if (!blueprintSignaturesAvailable) {
			logger().warn("Blueprint provenance reporting disabled: runtime PluginAPI lacks blueprint signature methods; play-hour rule remains active");
		}
		blueprintService = new BlueprintService(blueprintStore, s, t, logger(), blueprintSignaturesAvailable);
		initLivePlayerPositionCapture();
		registerPlayerStatusConnector();
		ps = new PlayerSettings(sqliteCon);
		initPrisonPersistence();
		BlueprintProvenanceStore provenance = blueprintStore;
		erasureRegistration = de.omegazirkel.risingworld.tools.privacy.PlayerErasureService.register(
				"admin-utils", this::playerErasureReady, request -> {
					int dbId = request.playerDbId();
					if (!playerErasureReady(dbId)) return false;
					String uid = Server.getPlayerUID(dbId);
					if (uid == null || uid.isBlank() || livePlayerPositionStore == null
							|| protectedNpcTheftStore == null || provenance == null) return false;
					livePlayerPositionStore.erasePlayer(uid);
					protectedNpcTheftStore.erasePlayer(dbId);
					provenance.erasePlayer(dbId);
					renderWorldService.erasePlayer(dbId);
					Prisoner prisoner = prisonerService.get(dbId);
					if (prisoner != null) prisonerService.release(prisoner);
					ps.erasePlayer(dbId);
					return true;
				});
		startPrisonGameTimeTicker();
		gui = PluginGUI.getInstance(this);
		// Load Plugin Menu into Main Plugin Menu
		PluginMenuManager
				.registerPluginMenu(
						new MenuItem(name, "oz-admin-utils", "Admin Utils", (Player p) -> {
							gui.openMainMenu(p);
						}));
		PluginShortcutVisibility.register(name, AdminUtilsPlayerPluginSettings::shortcutVisible);
		// connect plugins
		DiscordConnect.init(this);
		// register plugin settings
		PlayerPluginSettingsOverlay
				.registerPlayerPluginSettings(new AdminUtilsPlayerPluginSettings(getDescription("version")));
		PlayerPluginSettingsOverlay.registerPlayerPluginData(new AdminUtilsPlayerPluginData(getDescription("version")));
		PlayerPluginSettingsOverlay.registerPlayerPluginAdminSettings(
				new PlayerPluginAdminSettings(name, getDescription("version"), () -> s.adminSettingsEntries(),
						() -> {
							s.initSettings();
							if (restartService != null) restartService.configure(s);
						}));
		PluginInfoStatusProviders
					.registerProvider(new AdminUtilsPluginInfoStatusProvider(
							(AdminUtils) this, getDescription("version")));
		SharedIndicators.registerProvider(name, new PrisonZoneIndicatorProvider());
		logger().info("✅ " + this.getName() + " Plugin is enabled version:" + this.getDescription("version"));
	}

	@Override
	public void onDisable() {
		sleepCallbacksEnabled = false;
		removeSetup.run();
        if (mapDataRegistration != null) {
			mapDataRegistration.close();
			mapDataRegistration = null;
		}
		if (satelliteCaptureService != null) {
			satelliteCaptureService.close();
			satelliteCaptureService = null;
		}
		if (erasureRegistration != null) erasureRegistration.close();
		if (restartService != null) {
			restartService.close();
			restartService = null;
		}
		prisonGameTimeTickerActive = false;
		closePlayerStatusConnector();
		try { if (managerConsentRegistration != null) managerConsentRegistration.close(); }
		catch (Exception ex) { logger().warn("Manager consent registration cleanup failed: " + ex.getMessage()); }
		try { if (mapConsentRegistration != null) mapConsentRegistration.close(); }
		catch (Exception ex) { logger().warn("Map consent registration cleanup failed: " + ex.getMessage()); }
		try { if (managerDecisionRegistration != null) managerDecisionRegistration.close(); }
		catch (Exception ex) { logger().warn("Manager consent listener cleanup failed: " + ex.getMessage()); }
		try { if (mapDecisionRegistration != null) mapDecisionRegistration.close(); }
		catch (Exception ex) { logger().warn("Map consent listener cleanup failed: " + ex.getMessage()); }
		if (webserverTestRoute != null) {
			unregisterWebserverHandler(WEBSERVER_TEST_ROUTE);
			webserverTestRoute = null;
		}
		if (webserverInfoRoute != null) {
			unregisterWebserverHandler(WEBSERVER_INFO_ROUTE);
			webserverInfoRoute = null;
		}
		unregisterWebserverExportRoutes();
		if (name != null) {
			PluginShortcutVisibility.unregister(name);
			PluginInfoStatusProviders.unregisterProvider(name);
			SharedIndicators.unregisterProvider(name);
		}
		try {
			if (prisonerStore != null) prisonerStore.shutdown();
		} catch (RuntimeException ex) {
			logger().error("Failed to persist cached prisoners during shutdown: " + ex.getMessage());
		}
		try {
			if (prisonStore != null) prisonStore.shutdown();
		} catch (RuntimeException ex) {
			logger().error("Failed to persist cached prisons during shutdown: " + ex.getMessage());
		}
		if (mapChunkCapture != null)
			mapChunkCapture.shutdown();
		if (mapChunkCleanupService != null) mapChunkCleanupService.close();
		if (livePlayerPositionCapture != null)
			livePlayerPositionCapture.shutdown();
		if (mapChunkSourceStore != null) {
			try {
				mapChunkSourceStore.close();
			} catch (SQLException ex) {
				logger().warn("Failed to close map source database connection: " + ex.getMessage());
			}
		}
		if (satelliteImageStore != null) {
			try {
				satelliteImageStore.close();
			} catch (SQLException ex) {
				logger().warn("Failed to close satellite database connection: " + ex.getMessage());
			}
			satelliteImageStore = null;
		}
		if (sqliteCon != null) {
			try {
				sqliteCon.close();
			} catch (SQLException ex) {
				logger().warn("Failed to close Admin Utils database connection: " + ex.getMessage());
			}
		}
	}

	private void startPrisonGameTimeTicker() {
		prisonGameTimeTickerActive = true;
		lastPrisonGameTimeTickMs = System.currentTimeMillis();
		queuePrisonGameTimeTick();
	}

	private void queuePrisonGameTimeTick() {
		executeDelayed(1, () -> {
			if (!prisonGameTimeTickerActive) return;
			long now = System.currentTimeMillis();
			long realElapsedMs = Math.max(0, now - lastPrisonGameTimeTickMs);
			lastPrisonGameTimeTickMs = now;
			long gameElapsedMs = Math.round(realElapsedMs * Math.max(0f, Server.getGameTimeSpeed()));
			if (prisonReleaseService != null) {
				for (Player player : Server.getAllPlayers()) {
					if (gameElapsedMs > 0) {
						prisonReleaseService.advanceGameTime(player, gameElapsedMs);
					}
					prisonReleaseService.releaseIfDue(player);
					refreshPrisonSentenceOverlay(player);
				}
			}
			queuePrisonGameTimeTick();
		});
	}

	private void registerWebserverTestRoute() {
		webserverTestRoute = new WebserverTestRoute(() -> s.enableWebserverTestRoute);
		registerWebserverHandler(WEBSERVER_TEST_ROUTE, webserverTestRoute);
		logger().info("Native webserver test route registered at /" + WEBSERVER_TEST_ROUTE);
	}

	private void registerWebserverInfoRoute() {
		webserverInfoRoute = new AdminUtilsInfoRoute(() -> {
			if (!s.exposeNativeInfo) return null;
			String manualUrl = s.nativeMapUrl;
            return AdminUtilsInfoExport.configured(manualUrl.isBlank()
                    ? MapSetupBridge.state("renderer").getOrDefault("managerUrl", "") : manualUrl, s.nativeAdminUid,
					Arrays.stream(s.nativeAdmins.split(","))
							.map(String::trim)
							.filter(value -> !value.isEmpty())
							.toList(), manualUrl.isBlank());
		});
		registerWebserverHandler(WEBSERVER_INFO_ROUTE, webserverInfoRoute);
		logger().info("Native Admin Utils info route registered at /" + WEBSERVER_INFO_ROUTE);
	}

	private void initSatelliteImageStore() {
		Connection connection = SQLiteConnectionFactory.open(this);
		try {
			satelliteImageStore = new SatelliteImageStore(connection, Path.of(getPath()));
		} catch (SQLException ex) {
			logger().warn("Failed to initialize satellite image store: " + ex.getMessage());
			try {
				connection.close();
			} catch (SQLException closeEx) {
				logger().warn("Failed to close unusable satellite database connection: " + closeEx.getMessage());
			}
		}
	}

	private void registerLocalMapDataProvider() {
		if (!localMapConsumer) return;
		if (mapChunkSourceStore == null || satelliteImageStore == null) {
			logger().warn("Local map source provider unavailable: map stores did not initialize");
			return;
		}
		try {
			mapDataRegistration = MapDataBridge.register(
					new LocalMapDataProvider(mapChunkSourceStore, satelliteImageStore), this::isMainThread);
		} catch (IllegalStateException ex) {
			logger().warn("Local map source provider unavailable: " + ex.getMessage());
		}
	}

	private void registerWebserverExportRoutes() {
		initSatelliteImageStore();
		webserverMapRoute = NativeJsonExportRoute.publicMap(() -> s.exposeMapData, query ->
				new AdminUtilsMapExportService(sqliteCon).exportMapData(
						NativeJsonExportRoute.optionalNonNegativeLong(query, "lastChange"),
						NativeJsonExportRoute.optionalBoundedInteger(query, "limit", 1, MAP_EXPORT_PAGE_SIZE),
						NativeJsonExportRoute.optionalBoundedInteger(query, "offset", 0, Integer.MAX_VALUE)));
		if (!localMapConsumer && mapChunkSourceStore != null) {
			webserverMapAckRoute = new MapChunkAcknowledgeRoute(() -> s.exposeMapData,
					() -> s.mapRendererAckToken, mapChunkSourceStore);
			registerWebserverHandler(WEBSERVER_MAP_ACK_ROUTE, webserverMapAckRoute);
		}
		if (satelliteImageStore != null) {
			if (renderWorldService != null) {
				satelliteCaptureService = new SatelliteCaptureService(satelliteImageStore, renderWorldService, logger(),
						new de.omegazirkel.risingworld.adminutils.render.LandClaimFrameGuard(this));
				queueSatelliteCaptureCheck();
			}
			webserverSatChangesRoute = NativeJsonExportRoute.publicMap(() -> s.exposeMapData, query ->
					satelliteImageStore.changes(
							NativeJsonExportRoute.optionalNonNegativeLong(query, "lastChange"),
							NativeJsonExportRoute.optionalBoundedInteger(query, "limit", 1, SatelliteImageStore.PAGE_SIZE),
							NativeJsonExportRoute.optionalBoundedInteger(query, "offset", 0, Integer.MAX_VALUE)));
			webserverSatTileRoute = new SatelliteTileRoute(() -> s.exposeMapData, satelliteImageStore);
			registerWebserverHandler(WEBSERVER_SAT_CHANGES_ROUTE, webserverSatChangesRoute);
			registerWebserverHandler(WEBSERVER_SAT_TILE_ROUTE, webserverSatTileRoute);
		}
		webserverPlayerlistRoute = new NativeJsonExportRoute(() -> s.exposePlayerData,
				query -> exportPlayers(),
				"playerlist_unavailable");
		webserverWorldAreasRoute = new NativeJsonExportRoute(() -> s.exposeWorldAreas,
				query -> new AdminUtilsWorldAreaExportService().exportRuntimeAreas(Server.getAllAreas()),
				"world_areas_unavailable");
		webserverServerConfigRoute = new NativeJsonExportRoute(() -> s.exposeServerConfig,
				query -> new AdminUtilsServerConfigExportService().exportConfig(
						AdminUtilsServerConfigExportService.serverPropertiesFromPluginPath(getPath())),
				"server_config_unavailable");
		registerWebserverHandler(WEBSERVER_MAP_ROUTE, webserverMapRoute);
		registerWebserverHandler(WEBSERVER_PLAYERLIST_ROUTE, webserverPlayerlistRoute);
		registerWebserverHandler(WEBSERVER_WORLD_AREAS_ROUTE, webserverWorldAreasRoute);
		registerWebserverHandler(WEBSERVER_SERVER_CONFIG_ROUTE, webserverServerConfigRoute);
		logger().info("Native Admin Utils export routes registered: /map, /playerlist, /world-areas, /server-config");
	}

	private Object exportPlayers() throws Exception {
		try {
			return filterConsentedPlayers(new AdminUtilsPlayerExportService().exportPlayers(
					this,
					playerDatabase,
					livePlayerPositionStore == null ? java.util.Map.of() : livePlayerPositionStore.list(),
					Server.getAllPlayers()));
		} catch (Exception ex) {
			logger().warn("Native player export failed: " + ex.getMessage());
			throw ex;
		}
	}

	private void registerPlayerStatusConnector() {
		playerStatusConnectorFeature = OZTools.registerGameConnectorFeature("playerStatus", this::publishPlayerStatus);
		playerConsentRevokedConnectorFeature = OZTools.registerGameConnectorFeature("playerConsentRevoked");
	}

	private void publishPlayerConsentRevoked(int dbId, String purpose) {
		Player player = Server.getPlayerByDbID(dbId);
		if (player == null) return;
		com.google.gson.JsonObject data = new com.google.gson.JsonObject();
		data.addProperty("uid", player.getUID());
		data.addProperty("dbId", dbId);
		data.addProperty("purpose", purpose);
		OZTools.publishGameConnectorEvent("playerConsentRevoked", data);
	}

	private void closePlayerStatusConnector() {
		if (playerConsentRevokedConnectorFeature != null) {
			try { playerConsentRevokedConnectorFeature.close(); }
			catch (Exception ex) { logger().warn("Failed to unregister consent connector feature: " + ex.getMessage()); }
			finally { playerConsentRevokedConnectorFeature = null; }
		}
		if (playerStatusConnectorFeature == null) return;
		try {
			playerStatusConnectorFeature.close();
		} catch (Exception ex) {
			logger().warn("Failed to unregister player-status connector feature: " + ex.getMessage());
		} finally {
			playerStatusConnectorFeature = null;
		}
	}

	/** Sends a complete runtime snapshot; the backend owns its server-scoped cache. */
	private void publishPlayerStatus() {
		try {
			Object payload = filterConsentedPlayers(
					new AdminUtilsPlayerExportService().exportRuntimePlayers(Server.getAllPlayers()));
			OZTools.publishGameConnectorEvent("playerStatus", new Gson().toJsonTree(payload));
		} catch (RuntimeException ex) {
			logger().warn("Failed to publish player-status connector event: " + ex.getMessage());
		}
	}

	private Object filterConsentedPlayers(
			de.omegazirkel.risingworld.adminutils.exports.PlayerListExport source) {
		java.util.List<de.omegazirkel.risingworld.adminutils.exports.PlayerExport> players = source.players().stream()
				.filter(player -> de.omegazirkel.risingworld.tools.ExternalDataConsent.isGranted(
						player.dbId(), de.omegazirkel.risingworld.tools.ExternalDataConsent.Purpose.MANAGER))
				.map(player -> de.omegazirkel.risingworld.tools.ExternalDataConsent.isGranted(
						player.dbId(), de.omegazirkel.risingworld.tools.ExternalDataConsent.Purpose.MAP)
						? player : new de.omegazirkel.risingworld.adminutils.exports.PlayerExport(
								player.id(), player.uid(), player.dbId(), player.name(), player.permissionGroup(),
								player.admin(), player.connected(), player.lastTimeOnline(), player.currentPlayTime(),
								player.totalPlayTime(), null, null, null, null, player.health(), player.hunger(), player.thirst(),
								player.platform(), player.ping()))
				.toList();
		return java.util.Map.of("schemaVersion", source.schemaVersion(),
				"generatedAtMs", source.generatedAtMs(), "consentVersion", 1, "players", players,
				"mapViewerUids", source.players().stream()
						.filter(player -> de.omegazirkel.risingworld.tools.ExternalDataConsent.isGranted(
								player.dbId(), de.omegazirkel.risingworld.tools.ExternalDataConsent.Purpose.MAP))
						.map(de.omegazirkel.risingworld.adminutils.exports.PlayerExport::uid)
						.filter(java.util.Objects::nonNull)
						.toList());
	}

	private void unregisterWebserverExportRoutes() {
		if (webserverMapAckRoute != null) {
			unregisterWebserverHandler(WEBSERVER_MAP_ACK_ROUTE);
			webserverMapAckRoute = null;
		}
		if (webserverSatChangesRoute != null) {
			unregisterWebserverHandler(WEBSERVER_SAT_CHANGES_ROUTE);
			webserverSatChangesRoute = null;
		}
		if (webserverSatTileRoute != null) {
			unregisterWebserverHandler(WEBSERVER_SAT_TILE_ROUTE);
			webserverSatTileRoute = null;
		}
		if (webserverMapRoute != null) {
			unregisterWebserverHandler(WEBSERVER_MAP_ROUTE);
			webserverMapRoute = null;
		}
		if (webserverPlayerlistRoute != null) {
			unregisterWebserverHandler(WEBSERVER_PLAYERLIST_ROUTE);
			webserverPlayerlistRoute = null;
		}
		if (webserverWorldAreasRoute != null) {
			unregisterWebserverHandler(WEBSERVER_WORLD_AREAS_ROUTE);
			webserverWorldAreasRoute = null;
		}
		if (webserverServerConfigRoute != null) {
			unregisterWebserverHandler(WEBSERVER_SERVER_CONFIG_ROUTE);
			webserverServerConfigRoute = null;
		}
	}

	private void initLivePlayerPositionCapture() {
		try {
			livePlayerPositionStore = new LivePlayerPositionStore(sqliteCon);
			livePlayerPositionCapture = new LivePlayerPositionCapture(
					(AdminUtils) this,
					livePlayerPositionStore,
					() -> s.exposePlayerData,
					() -> s.livePlayerPositionIntervalSeconds);
			livePlayerPositionCapture.start();
		} catch (SQLException ex) {
			logger().warn("Failed to initialize live player position capture: " + ex.getMessage());
		}
	}

	public void onSettingsChanged(Path settingsPath) {
		s.initSettings(settingsPath.toString());
		if (restartService != null) restartService.configure(s);
	}

	public String requestRestartFromDiscord() {
		return restartService == null ? "unavailable" : restartService.requestRestart("Discord /restart");
	}

	public String requestRestartFromPlayer(Player player) {
		return restartService == null ? "unavailable" : restartService.requestRestartFromPlayer(player);
	}

	private void showRestartResult(Player player, String result) {
		player.sendTextMessage(t.get("tc.restart.result." + result, player));
	}

	public void ensureDefaultPermissionFiles() {
		PermissionFileUtil fileUtil = new PermissionFileUtil(this);
		if (fileUtil.copyPermissionFile(PRISONER_AREA_PERMISSION_FILE, false)) {
			Server.sendInputCommand("reloadpermissions");
			logger().info("Permission files reloaded.");
		} else {
			logger().warn("No permission files were copied, skipping reload.");
		}
	}

	private void initPrisonPersistence() {
		try {
			prisonStore = new PrisonStore(sqliteCon);
			prisonerStore = new PrisonerStore(sqliteCon);
			prisonService = new PrisonService(prisonStore);
			prisonerService = new PrisonerService(prisonerStore);
			prisonIncarcerationService = new PrisonIncarcerationService(prisonService, prisonerService);
			prisonReleaseService = new PrisonReleaseService(prisonService, prisonerService);
		} catch (SQLException ex) {
			logger().error("Failed to initialize prison persistence: " + ex.getMessage());
			ex.printStackTrace();
		}
	}

	private boolean playerErasureReady(int dbId) {
		if (prisonerService == null || renderWorldService == null || livePlayerPositionStore == null
				|| (satelliteCaptureService != null && satelliteCaptureService.hasPendingCapture(dbId))) return false;
		Prisoner prisoner = prisonerService.get(dbId);
		return prisoner == null || ("RELEASED".equals(prisoner.status)
				&& !prisoner.restorePending && prisoner.inventoryBlob == null);
	}

	private void initMapChunkSourcePersistence() {
		Connection mapSourceConnection = null;
		try {
			mapSourceConnection = SQLiteConnectionFactory.open(this);
			mapChunkSourceStore = new MapChunkSourceStore(mapSourceConnection);
			mapChunkCapture = new RisingWorldMapChunkCapture((AdminUtils) this, mapChunkSourceStore);
			mapChunkCleanupService = new MapChunkCleanupService(mapChunkSourceStore, localMapConsumer,
					() -> s != null && s.mapSourceCleanupEnabled
							&& (localMapConsumer || s.mapRendererAckToken.length() >= 32),
					(count, bytes) -> logger().debug("Removed " + count
							+ " acknowledged map source chunks; database page size: " + bytes + " bytes"),
					ex -> logger().warn("Map source cleanup failed: " + ex.getMessage()));
		} catch (SQLException ex) {
			if (mapSourceConnection != null) {
				try {
					mapSourceConnection.close();
				} catch (SQLException closeEx) {
					logger().warn("Failed to close unusable map source database connection: " + closeEx.getMessage());
				}
			}
			logger().error("Failed to initialize map source persistence: " + ex.getMessage());
			ex.printStackTrace();
		}
	}

	public void onPlayerCommand(PlayerCommandEvent event) {
		Player player = event.getPlayer();
		// String lang = player.getSystemLanguage();
		String commandLine = event.getCommand();

		String[] cmdParts = commandLine.split(" ", 2);
		String command = cmdParts[0];
		if (command.equalsIgnoreCase("/ozrestart")) {
			showRestartResult(player, requestRestartFromPlayer(player));
			return;
		}

		if (command.equals("/" + pluginCMD)) {
			// Invalid number of arguments (0)
			if (cmdParts.length < 2) {
				gui.openMainMenu(player);
				return;
			}
			String option = cmdParts[1];
			switch (option) {
				case "restart":
					showRestartResult(player, requestRestartFromPlayer(player));
					break;
				case "info":
				case "status":
					PluginInfoStatusProviders.show(player, name);
					break;
				case "help":
					String helpMessage = t.get("tc.cmd.help", player).replaceAll("PH_PLUGIN_CMD", pluginCMD);
					player.sendTextMessage(c.okay + this.getName() + ":> " + c.endTag + helpMessage);
					break;
				case "open":
					gui.openMainMenu(player);
					break;
				default:
					player.sendTextMessage(t.get("tc.err.cmd.unknown").replace("PH_PLUGIN_CMD", pluginCMD));
					break;
			}
		}
	}

	public void onPlayerSpawnEvent(PlayerSpawnEvent event) {
		Player player = event.getPlayer();

		if (s.enableWelcomeMessage) {
			// Player player = event.getPlayer();
			String lang = de.omegazirkel.risingworld.OZTools.getPlayerLanguage(player);
			player.sendTextMessage(t.get("tc.msg.plugin.welcome", lang)
					.replace("PH_PLUGIN_NAME", getDescription("name"))
					.replace("PH_PLUGIN_CMD", pluginCMD)
					.replace("PH_PLUGIN_VERSION", getDescription("version")));
		}
		this.executeDelayed(1, () -> showNewPlayerInfo(player));
		this.executeDelayed(1, () -> handlePrisonerSpawn(player));
		this.executeDelayed(1, () -> refreshPrisonSentenceOverlay(player));
	}

	public void onPlayerEnterChunk(PlayerEnterChunkEvent event) {
		Player player = event.getPlayer();
		if (event.isCancelled()) return;
		if (mapChunkCapture != null && eligibleForMapCapture(player)) {
			mapChunkCapture.request(
					player,
					event.getOldChunkCoordinates(),
					event.getNewChunkCoordinates(),
					s.mapGenChunkScanRadius,
					s.mapGenChunkCooldownSeconds * 1000L,
					() -> eligibleForMapCapture(player));
		}
	}

	private boolean eligibleForMapCapture(Player player) {
		return s.enableMapGen && player != null && (!s.onlyAdminMapGen || player.isAdmin());
	}

	private void initRenderWorldService() {
		try {
			renderWorldService = new RenderWorldService(sqliteCon);
		} catch (SQLException ex) {
			logger().warn("Failed to initialize RenderWorld state: " + ex.getMessage());
		}
	}

	private void queueSatelliteCaptureCheck() {
		executeDelayed(3f, () -> {
			SatelliteCaptureService capture = satelliteCaptureService;
			if (capture == null) return;
			queueSatelliteCaptureCheck();
			if (!s.allowRenderWorld) return;
			for (Player player : Server.getAllPlayers()) {
				if (!canCaptureSatellite(player)) continue;
				Vector3d cameraPosition = player.getViewPosition64();
				if (cameraPosition == null) continue;
				int resolution = s.maxRenderWorldResolution;
				capture.captureIfChanged(player, ChunkUtils.getChunkPosition(cameraPosition), resolution,
						s.satelliteRefreshIntervalSeconds * 1000L,
						() -> s.maxRenderWorldResolution == resolution && canCaptureSatellite(player));
			}
		});
	}

	protected void invalidateSatelliteChunk(int x, int z, net.risingworld.api.events.Cancellable event) {
		SatelliteCaptureService capture = satelliteCaptureService;
		if (capture != null && !event.isCancelled()) capture.invalidate(x, z);
	}

	private boolean canCaptureSatellite(Player player) {
		return player.isConnected() && s.allowRenderWorld && AdminUtilsPlayerPluginSettings.renderWorldEnabled(player)
				&& !player.isIndoor() && !player.isInCave();
	}

	private void showNewPlayerInfo(Player player) {
		if (player == null || s == null || ps == null || !s.newPlayerInfoEnabled || s.newPlayerInfoText.isBlank()) {
			return;
		}
		if (!AdminUtilsPlayerPluginSettings.newPlayerInfoVisible(player)
				|| player.getAttribute(NewPlayerInfoOverlay.PLAYER_ATTRIBUTE) != null) {
			return;
		}
		NewPlayerInfoOverlay overlay = new NewPlayerInfoOverlay(
				player,
				s.newPlayerInfoText,
				s.newPlayerInfoWidthPercent,
				s.newPlayerInfoHeightPercent);
		player.setAttribute(NewPlayerInfoOverlay.PLAYER_ATTRIBUTE, overlay);
		player.addUIElement(overlay, net.risingworld.api.ui.UITarget.Modal);
	}

	private void handlePrisonerSpawn(Player player) {
		if (player == null || prisonReleaseService == null) {
			return;
		}
		if (prisonReleaseService.releaseIfDue(player).success()) {
			return;
		}
		enforceActivePrisonSpawn(player);
	}

	private void refreshPrisonSentenceOverlay(Player player) {
		PrisonSentenceOverlay.refresh(player,
				prisonerService == null || player == null ? null : prisonerService.get(player.getDbID()));
	}

	private void enforceActivePrisonSpawn(Player player) {
		if (!s.enablePrison || prisonService == null || prisonerService == null) {
			return;
		}
		Prisoner prisoner = prisonerService.get(player.getDbID());
		if (prisoner == null || prisoner.restorePending
				|| !PrisonIncarcerationService.STATUS_INCARCERATED.equalsIgnoreCase(prisoner.status)) {
			return;
		}
		Prison prison = prisonService.get(prisoner.prisonAreaId);
		if (prison == null || prison.spawnPosition == null) {
			return;
		}
		Area prisonArea = Server.getArea(prison.areaId);
		if (prisonArea != null) {
			prisonArea.setPlayerPermission(player, PRISONER_AREA_PERMISSION);
		}
		Vector3f prisonSpawn = new Vector3f(prison.spawnPosition.x, prison.spawnPosition.y, prison.spawnPosition.z);
		player.setSpawnPoint(SpawnPointType.Primary, prisonSpawn, Quaternion.IDENTITY, prison.name);
		player.setPosition(prisonSpawn);
	}

	public void onPlayerChangeStateEvent(PlayerChangeStateEvent event) {
		State fromState = event.getOldState();
		State toState = event.getNewState();
		Player player = event.getPlayer();
		if (fromState == State.Sleeping || toState == State.Sleeping) {
			handleSleepState(player, fromState, toState);
		}
	}

	private void skipNightIfEnoughPlayersAreSleeping() {
		if (!sleepCallbacksEnabled || !s.enableSpeedUpTime) return;

		Player[] players = Server.getAllPlayers();
		int sleepingPlayers = 0;
		for (Player player : players) {
			if (player.getState() == State.Sleeping) sleepingPlayers++;
		}
		GameDate now = Server.getGameDate();
		int minutesToWakeUp = SleepTimeController.minutesToWakeUp(
				now, players.length, sleepingPlayers);
		if (minutesToWakeUp == 0) return;

		int wakeUp = now.getTotalMinutes() + minutesToWakeUp;
		if (wakeUp == lastNightWakeUp) return;
		Server.advanceGameTime(minutesToWakeUp);
		lastNightWakeUp = wakeUp;
		if (s.enableSleepAnnouncement) {
			for (Player player : players) {
				player.sendTextMessage(t().get("tc.sleep.time.speed.up", player));
			}
		}
		s.eventLogs.publish("sleep.accelerated", () -> AuditEvent.create(null,
				EventMessage.localized(t(), "tc.sleep.time.speed.up", java.util.Map.of()),
				"sleep.accelerated", "oz-admin-utils", "world"));
	}

	private void handleSleepState(Player player, State fromState, State toState) {
		if (toState == State.Sleeping && s.enableSpeedUpTime && !sleepCheckQueued) {
			// The game exposes the new player state after the event returns.
			sleepCheckQueued = true;
			executeDelayed(1, () -> {
				sleepCheckQueued = false;
				skipNightIfEnoughPlayersAreSleeping();
			});
		}
		if (!s.enableSleepAnnouncement) return;

		GameDate now = Server.getGameDate();
		if (toState == State.Sleeping && SleepTimeController.minutesUntilWakeUp(now) == 0) {
			player.sendTextMessage(t().get("tc.sleep.daytime", player)
					.replace("PH_SUNSET", "%02d:%02d".formatted(now.getSeason().getNightfallHour(), now.getSeason().getNightfallMinute()))
					.replace("PH_WAKE_UP", "%02d:%02d".formatted(now.getSeason().getWakeUpHour(), now.getSeason().getWakeUpMinute())));
			return;
		}
		String translateKey = fromState == State.Sleeping ? "tc.player.state.awake" : "tc.player.state.sleeping";
		for (Player online : Server.getAllPlayers()) {
			online.sendTextMessage(t().get(translateKey, online).replace("PH_PLAYER_NAME", player.getName()));
			if (toState == State.Sleeping) checkPlayerIdleTime(online);
		}
	}

	private void checkPlayerIdleTime(Player player) {
		int idleTime = player.getIdleTime();
		if (!s.enableSleepKickAFKPlayer)
			return;
		if (player.getState() == State.Sleeping)
			return;
		if (idleTime > 30) {
			player.sendTextMessage(t().get("tc.idle.warn", player));
		}
		if (idleTime > s.afkPlayerSleepTimeoutSeconds) {
			player.kick(t().get("tc.idle.kick", player));
			for (Player p : Server.getAllPlayers()) {

				p.sendTextMessage(t().get("tc.player.state.idle", p)
						.replace("PH_PLAYER_NAME", player.getName())
						.replace("PH_IDLE_TIME", idleTime + ""));

			}

		}
	}

	private boolean verifyPlayerMountInteraction(Player player, Npc mount) {
		return verifyPlayerMountInteraction(player, mount, false);
	}

	private boolean verifyPlayerMountInteraction(Player player, Npc mount, boolean claimIfPossible) {
		// if feature is disabled always return true
		if (!s.enableMountOwnership)
			return true;

		String mountName = mount.getName();
		String mountOwnershipPrefix = player.getDbID() + "::";

		boolean isInArea = player.getCurrentArea() != null;
		boolean hasPermission = (boolean) player.getPermissionValue("area_addplayer", true);

		// the player is owner if the name matches (attributes will vanish on restart)
		if (mountName != null && mountName.startsWith(mountOwnershipPrefix))
			return true;

		// someone else has ownership
		if (mountName != null && mountName.contains("::"))
			return false;

		if (!claimIfPossible)
			return true;

		// mount has no owner but taking ownership is only allowed in areas
		if (s.forceAreaOwnership && !isInArea)
			return true;

		// mount has no owner but is in an area where the player has no permission
		// area_addplayer
		if (s.forceAreaOwnership && !hasPermission)
			return true;

		// If mount has no name register it to the player
		String playerMountName = mountOwnershipPrefix
				+ ((mountName == null || mountName.length() == 0) ? player.getName() : mountName);

		mount.setName(playerMountName);
		mount.setInvincible(true);
		player.sendTextMessage(t().get("tc.mount.claimed", player));
		logger().info("ℹ️ Player " + player.getName() + " claimed a mount (id:" + mount.getGlobalID() + ")");
		return true;
	}

	private void punishMountTheft(Player player, Npc mount) {
		// if we are still here, we need to punish the player for theft
		mount.playAlertSound();
		Integer playerTheftKicked = ps.getInt(player.getDbID(), "oz.adminutils.theftkick").orElse(0);

		Integer playerTheftAttempt = (Integer) mount.getAttribute("theftCounter");
		if (playerTheftAttempt == null) {
			player.sendTextMessage(t().get("tc.theft.warn.1", player));
			playerTheftAttempt = 1;
		} else
			playerTheftAttempt++;
		mount.setAttribute("theftCounter", playerTheftAttempt);
		if (playerTheftAttempt <= 6) // > 6 is kick
			player.sendTextMessage(t().get("TC_THEFT_WARN_" + playerTheftAttempt.toString(), player));

		if (playerTheftAttempt > 6) {
			playerTheftKicked++;
			ps.setInt(player.getDbID(), "oz.adminutils.theftkick", playerTheftKicked);
			if (playerTheftKicked >= 3) {
				if (tryPrisonTheftBanReplacement(player, mount, playerTheftKicked)) {
					return;
				}

				int durationSeconds = 600; // 10 Minutes

				switch (playerTheftKicked) {
					case 4:
						durationSeconds = 1800; // 30 Minutes
						break;
					case 5:
						durationSeconds = 3600; // 60 Minutes
						break;
					case 6:
						durationSeconds = 3600 * 24; // 1 Day
						break;
					case 7:
						durationSeconds = 3600 * 24 * 7; // 7 Days
						break;
					case 8:
						durationSeconds = 3600 * 24 * 365; // 1 Year
						break;
					case 9:
						durationSeconds = 3600 * 24 * 365 * 10; // 10 Years
						break;
				}

				player.ban(t().get("TC_THEFT_BAN_" + playerTheftKicked.toString(), player), durationSeconds);
                String theftEventKey = "TC_THEFT_BANNED_" + playerTheftKicked;
				s.eventLogs.publish("theft.banned", () -> AuditEvent.create(player,
                EventMessage.localized(t, theftEventKey, java.util.Map.of(
                    "PH_PLAYER_NAME", player.getName(),
                    "PH_MOUNT_NAME", String.valueOf(mount.getName()))),
                "theft.banned", "oz-admin-utils", "theft"));
				for (Player p : Server.getAllPlayers()) {
					p.sendTextMessage(t().get("TC_THEFT_BANNED_" + playerTheftKicked.toString(), p)
							.replace("PH_PLAYER_NAME", player.getName())
							.replace("PH_MOUNT_NAME", mount.getName()));
				}

			} else {
				// the thief has some more tries next login ... reset theft counter
				mount.setAttribute("theftCounter", 0);
				if (tryPrisonTheftKickReplacement(player, mount)) {
					return;
				}

				player.kick(t().get("tc.theft.kick", player));
				s.eventLogs.publish("theft.kicked", () -> AuditEvent.create(player,
                EventMessage.localized(t, "tc.theft.kicked", java.util.Map.of(
                    "PH_PLAYER_NAME", player.getName(),
                    "PH_MOUNT_NAME", String.valueOf(mount.getName()))),
                "theft.kicked", "oz-admin-utils", "theft"));
				for (Player p : Server.getAllPlayers()) {
					p.sendTextMessage(t().get("tc.theft.kicked", p)
							.replace("PH_PLAYER_NAME", player.getName())
							.replace("PH_MOUNT_NAME", mount.getName()));
				}

			}
			return;

		}
		if (playerTheftAttempt > 1)
			player.setBleeding(true);
		if (playerTheftAttempt > 2)
			player.setBrokenBones(true);
		if (playerTheftAttempt > 3)
			player.addDamage(5 * playerTheftAttempt);
		if (playerTheftAttempt > 5) {
			player.kill();
			s.eventLogs.publish("theft.killed", () -> AuditEvent.create(player,
                EventMessage.localized(t, "tc.theft.kill", java.util.Map.of(
                    "PH_PLAYER_NAME", player.getName(),
                    "PH_MOUNT_NAME", String.valueOf(mount.getName()))),
                "theft.killed", "oz-admin-utils", "theft"));
			// loop all player
			for (Player p : Server.getAllPlayers()) {
				p.sendTextMessage(t().get("tc.theft.kill", p)
						.replace("PH_PLAYER_NAME", player.getName())
						.replace("PH_MOUNT_NAME", mount.getName()));
			}
		}
	}

	private boolean tryPrisonTheftKickReplacement(Player player, Npc mount) {
		long sentenceMs = Math.max(1, s.prisonTheftKickSentenceGameMinutes) * 60_000L;
		return tryPrisonTheftReplacement(player, mount, sentenceMs, false, "MOUNT_THEFT_KICK",
				"tc.theft.prisoned.kick");
	}

	private boolean tryPrisonTheftBanReplacement(Player player, Npc mount, int playerTheftKicked) {
		long sentenceMs = Math.max(1, s.prisonTheftBanSentenceRealMinutes(playerTheftKicked)) * 60_000L;
		return tryPrisonTheftReplacement(player, mount, sentenceMs, true, "MOUNT_THEFT_BAN_" + playerTheftKicked,
				"tc.theft.prisoned.ban");
	}

	private boolean tryPrisonTheftReplacement(Player player, Npc mount, long sentenceMs, boolean realtime,
			String reason, String messageKey) {
		if (!s.enablePrison || prisonIncarcerationService == null) {
			return false;
		}

		PrisonIncarcerationService.IncarcerationResult result = prisonIncarcerationService
				.incarcerate(player, sentenceMs, realtime, reason);
		if (!result.success()) {
			if (result.status == PrisonIncarcerationService.Status.NO_PRISON_AVAILABLE
					|| result.status == PrisonIncarcerationService.Status.PRISON_AREA_MISSING) {
				logger().warn("Prison theft punishment fallback for " + player.getName() + ": " + result.status);
				return false;
			}
			if (result.status == PrisonIncarcerationService.Status.ALREADY_INCARCERATED) {
				logger().warn("Prison theft punishment skipped for already incarcerated player " + player.getName());
				return true;
			}
			logger().warn("Prison theft punishment failed for " + player.getName() + ": " + result.status);
			return false;
		}

		String prisonName = result.prison == null ? "-" : result.prison.name;
		s.eventLogs.publish(reason.startsWith("MOUNT_THEFT_BAN_") ? "mount_theft_ban"
                : reason.toLowerCase(java.util.Locale.ROOT), () -> AuditEvent.create(player,
                EventMessage.localized(t, messageKey, java.util.Map.of(
                    "PH_PLAYER_NAME", player.getName(),
                    "PH_MOUNT_NAME", String.valueOf(mount.getName()),
                    "PH_PRISON_NAME", prisonName)),
                reason.toLowerCase(java.util.Locale.ROOT), "oz-admin-utils", "theft"));
		for (Player p : Server.getAllPlayers()) {
			p.sendTextMessage(t().get(messageKey, p)
					.replace("PH_PLAYER_NAME", player.getName())
					.replace("PH_MOUNT_NAME", mount.getName())
					.replace("PH_PRISON_NAME", prisonName));
		}
		return true;
	}

	public void onNpcDamageEvent(NpcDamageEvent event) {
		Npc npc = event.getNpc();
		Cause cause = event.getCause();
		Boolean isAnimal = npc.getDefinition().type == Npcs.Type.Animal;
		// we only want to check for animals
		if (!isAnimal)
			return;
		// we only want to protect player damage
		if (cause != Cause.HitByPlayer && cause != Cause.ShotByPlayer)
			return;
		Vector3i chunkPos = ChunkUtils.getChunkPosition(npc.getPosition64());
		Area vArea = AreaUtils.getVirtualAreaFromChunkVector(chunkPos);
		Area area = AreaUtils.isAreaIntersecting(vArea);
		// we only check in areas not in the public world
		if (area == null) {
			return;
		}

		Player lastAttacker = (Player) npc.getAttribute("lastAttacker");
		if (lastAttacker != null) {
			Boolean canHurt = (Boolean) lastAttacker.getPermissionValue("general_pve", true);
			if (!canHurt) {
				event.setCancelled(true);
			} else {
				logger().warn("Animal in Area " + area.getName() + " was hurt by " + lastAttacker.getName());
			}
		}
	}

	public void onPlayerHitNpcEvent(PlayerHitNpcEvent event) {

		Npc npc = event.getNpc();
		Player player = event.getPlayer();
		npc.setAttribute("lastAttacker", player);
	}

	public void onPlayerNpcInteractionEvent(PlayerNpcInteractionEvent event) {
		Npc npc = event.getNpc();
		Player player = event.getPlayer();
		Boolean isAnimal = npc.getDefinition().type == Npcs.Type.Animal;
		// we only want to check for animals
		if (!isAnimal)
			return;
		Vector3i chunkPos = ChunkUtils.getChunkPosition(npc.getPosition64());
		Area vArea = AreaUtils.getVirtualAreaFromChunkVector(chunkPos);
		Area area = AreaUtils.isAreaIntersecting(vArea);
		// we only check in areas not in the public world
		if (area == null) {
			return;
		}

		Boolean canInteract = (Boolean) player.getPermissionValue("general_pickupitems", true);

		if (!canInteract) {
			logger().info("Player " + player.getName() + " tried to interact with npc:" + npc.getGlobalID()
					+ " in area " + area.getName() + " (id: " + area.getID() + ") (chunk: " + chunkPos.toString()
					+ ")");
			player.sendTextMessage(t().get("tc.animal.protected.interaction", player));
			event.setCancelled(true);
			punishProtectedNpcTheft(player, npc);
		}
	}

	public void onPlayerNpcLeashEvent(PlayerNpcLeashEvent event) {
		Npc npc = event.getNpc();
		Player player = event.getPlayer();
		if (npc == null || player == null) return;
		Area area = AreaUtils.isAreaIntersecting(AreaUtils.getVirtualAreaFromChunkVector(
				ChunkUtils.getChunkPosition(npc.getPosition64())));
		if (area == null || Boolean.TRUE.equals(player.getPermissionValue("general_pickupitems", true))) return;
		event.setCancelled(true);
		punishProtectedNpcTheft(player, npc);
	}

	public void onPlayerCreateBlueprintEvent(PlayerCreateBlueprintEvent event) {
		if (blueprintService != null) blueprintService.onCreate(event);
	}

	public void onPlayerPlaceBlueprintEvent(PlayerPlaceBlueprintEvent event) {
		if (blueprintService != null) blueprintService.onPlace(event);
	}

	private void punishProtectedNpcTheft(Player player, Npc npc) {
		if (protectedNpcTheftStore == null) return;
		int key = player.getDbID();
		long now = System.currentTimeMillis();
		Long previous = recentProtectedNpcAttempts.put(key, now);
		if (previous != null && now - previous < 1000L) return;
		try {
			ProtectedNpcTheftStore.State state = protectedNpcTheftStore.get(player.getDbID());
			int attempt = Math.min(6, state.attempt() + 1);
			logger().warn("Protected NPC theft attempt " + attempt + " by " + player.getName()
					+ " against NPC " + npc.getGlobalID());
			if (attempt < 6) {
				protectedNpcTheftStore.save(player.getDbID(),
						new ProtectedNpcTheftStore.State(attempt, state.incarcerations()));
				if (attempt > 1) player.addDamage(5 * attempt);
				player.sendTextMessage(t().get("tc.animal.protected.theft.warning", player)
						.replace("PH_ATTEMPT", Integer.toString(attempt)));
				return;
			}
			if (!s.enablePrison || prisonIncarcerationService == null) {
				logger().warn("Protected NPC theft: prison unavailable for " + player.getName());
				return;
			}
			long minutes = 10L * (state.incarcerations() + 1L);
			PrisonIncarcerationService.IncarcerationResult result = prisonIncarcerationService.incarcerate(
					player, minutes * 60_000L, true, "PROTECTED_NPC_THEFT");
			if (result.success()) {
				protectedNpcTheftStore.save(player.getDbID(),
						new ProtectedNpcTheftStore.State(0, state.incarcerations() + 1));
				player.sendTextMessage(t().get("tc.animal.protected.theft.prison", player)
							.replace("PH_MINUTES", Long.toString(minutes)));
			} else {
				logger().warn("Protected NPC theft prison failed for " + player.getName() + ": " + result.status);
			}
		} catch (SQLException ex) {
			logger().error("Protected NPC theft persistence failed: " + ex.getMessage());
		}
	}

	public void onPlayerMountNpcEvent(PlayerMountNpcEvent event) {
		Npc npc = event.getNpc();
		Player player = event.getPlayer();
		Boolean isMount = npc.getDefinition().type == Npcs.Type.Mount;
		if (!isMount)
			return;

		Boolean isOwner = verifyPlayerMountInteraction(player, npc, true);

		if (isOwner)
			return;

		if (s.logTheftAttempt) {
			logger().warn("⚠️ Player " + player.getName() + " attempted to steal mount "
					+ npc.getName() + " (id:" + npc.getGlobalID() + ")");
		}

		if (s.punishMountTheft)
			punishMountTheft(player, npc);

		event.setCancelled(true);
	}

	public void onNpcAddSaddleEvent(NpcAddSaddleEvent event) {
		Npc npc = event.getNpc();
		Player player = event.getRelatedPlayer();
		Boolean isMount = npc.getDefinition().type == Npcs.Type.Mount;
		if (!isMount)
			return;
		Boolean isOwner = verifyPlayerMountInteraction(player, npc);
		if (!isOwner)
			event.setCancelled(true);
	}

	public void onNpcRemoveSaddleEvent(NpcRemoveSaddleEvent event) {
		Npc npc = event.getNpc();
		Player player = event.getRelatedPlayer();
		Boolean isMount = npc.getDefinition().type == Npcs.Type.Mount;
		if (!isMount)
			return;
		Boolean isOwner = verifyPlayerMountInteraction(player, npc);

		if (isOwner)
		{
			releaseMountWhenEligible(player, npc);
			return;
		}

		if (s.logTheftAttempt) {
			logger().warn(
					"⚠️ Player " + player.getName() + " attempted to steal saddle of mount "
							+ npc.getName() + " (id:" + npc.getGlobalID() + ")");
		}

		if (s.punishMountTheft)
			punishMountTheft(player, npc);

		event.setCancelled(true);
	}

	private void releaseMountWhenEligible(Player player, Npc mount) {
		if (ownsCurrentProperty(player) && !AdminUtilsPlayerPluginSettings.releasesMountOnOwnProperty(player))
			return;
		mount.setName("");
		player.sendTextMessage(t().get("tc.mount.released", player));
		logger().info("ℹ️ Player " + player.getName() + " released mount (id:" + mount.getGlobalID() + ")");
	}

	private boolean ownsCurrentProperty(Player player) {
		return player.getCurrentArea() != null
				&& (boolean) player.getPermissionValue("area_addplayer", true);
	}

	public void onNpcRemoveSaddleBagEvent(NpcRemoveSaddleBagEvent event) {
		Npc npc = event.getNpc();
		Player player = event.getRelatedPlayer();
		Boolean isMount = npc.getDefinition().type == Npcs.Type.Mount;
		if (!isMount)
			return;
		Boolean isOwner = verifyPlayerMountInteraction(player, npc);

		if (isOwner)
			return;

		if (s.logTheftAttempt) {
			logger().warn(
					"⚠️ Player " + player.getName() + " attempted to steal saddlebag of mount "
							+ npc.getName() + " (id:" + npc.getGlobalID() + ")");
		}

		if (s.punishMountTheft)
			punishMountTheft(player, npc);

		event.setCancelled(true);
	}

	// Event tracking (previously handled in DiscordConnect)

	private String discordEventPlayerLabel(Player player) {
		return de.omegazirkel.risingworld.tools.ExternalDataConsent.isGranted(player,
				de.omegazirkel.risingworld.tools.ExternalDataConsent.Purpose.DISCORD)
				? player.getName() : "Spieler #" + player.getDbID();
	}

	public void onPlayerDeath(PlayerDeathEvent event) {
		Player player = event.getPlayer();
		String message = t.get("tc.event.player.death", DiscordConnect.botLang())
				.replace("PH_PLAYER", discordEventPlayerLabel(player))
				.replace("PH_CAUSE", playerDeathCause(event))
				.replace("PH_LOCATION", event.getDeathPosition().toString().replaceAll("[,()]", ""));

		eventLogger().debug(message);
		s.eventLogs.publish("player.death", () -> AuditEvent.create(player,
                EventMessage.localized(t, "tc.event.player.death", java.util.Map.of("PH_PLAYER", player.getName(), "PH_CAUSE", playerDeathCause(event), "PH_LOCATION", event.getDeathPosition().toString().replaceAll("[,()]", ""))),
                "player.death", "oz-admin-utils", "player"));
	}

	private String playerDeathCause(PlayerDeathEvent event) {
		try {
			return event.getCause().toString();
		} catch (ArrayIndexOutOfBoundsException ex) {
			logger().warn("Unsupported player death cause reported by the server; using Unknown: " + ex.getMessage());
			return PlayerDeathEvent.Cause.Unknown.toString();
		}
	}

	public void onPlayerConnect(PlayerConnectEvent event) {
		Player player = event.getPlayer();
		eventLogger().debug("Player " + player.getName() + " connected at "
					+ player.getPosition().toString().replaceAll("[,()]", ""));

		s.eventLogs.publish("player.connected", () -> AuditEvent.create(player,
                EventMessage.localized(t, "tc.event.player.connected", java.util.Map.of("PH_PLAYER", player.getName())),
                "player.connected", "oz-admin-utils", "player"));

		if (prisonReleaseService != null) {
			this.executeDelayed(1, () -> {
				prisonReleaseService.releaseIfDue(player);
				refreshPrisonSentenceOverlay(player);
			});
		}
		executeDelayed(1, this::publishPlayerStatus);
	}

	public void onPlayerDisconnect(PlayerDisconnectEvent event) {
		if (restartService != null) restartService.onPlayerDisconnect();

		Player player = event.getPlayer();
		recentProtectedNpcAttempts.remove(player.getDbID());
		if (satelliteCaptureService != null) satelliteCaptureService.cancel(player.getDbID());
		PrisonSentenceOverlay.hide(player);
		eventLogger().debug("Player " + player.getName() + " disconnected at "
					+ player.getPosition().toString().replaceAll("[,()]", ""));
		s.eventLogs.publish("player.disconnected", () -> AuditEvent.create(player,
                EventMessage.localized(t, "tc.event.player.disconnected", java.util.Map.of("PH_PLAYER", player.getName())),
                "player.disconnected", "oz-admin-utils", "player"));
		executeDelayed(1, this::publishPlayerStatus);
	}

	public void onPlayerRemoveObject(PlayerRemoveObjectEvent event) {
		boolean pickupable = event.getObjectDefinition().pickupable;
		String name = event.getObjectDefinition().name;
		Player player = event.getPlayer();
		int posX = event.getChunkPositionX();
		int posZ = event.getChunkPositionZ();
		String posMap = ((int) posX) + (posX > 0 ? "W" : "E") + " " + ((int) posZ) + (posZ > 0 ? "N" : "S");
		if (!pickupable)
			return;

		String msg = t.get("tc.event.object.remove", DiscordConnect.botLang())
				.replace("PH_PLAYER", discordEventPlayerLabel(player))
				.replace("PH_OBJECT_NAME", name)
				.replace("PH_LOCATION", player.getPosition().toString().replaceAll("[,()]", ""))
				.replace("PH_MAP_COORDINATES", posMap);

		eventLogger().debug(msg);
		s.eventLogs.publish("object.removed", () -> AuditEvent.create(player,
                EventMessage.localized(t, "tc.event.object.remove", java.util.Map.of("PH_PLAYER", player.getName(), "PH_OBJECT_NAME", name, "PH_LOCATION", player.getPosition().toString().replaceAll("[,()]", ""), "PH_MAP_COORDINATES", posMap)),
                "object.removed", "oz-admin-utils", "objects"));
	}

	public void onPlayerDestroyObject(PlayerDestroyObjectEvent event) {
		boolean pickupable = event.getObjectDefinition().pickupable;
		String name = event.getObjectDefinition().name;
		Player player = event.getPlayer();
		int posX = event.getChunkPositionX();
		int posZ = event.getChunkPositionZ();
		String posMap = ((int) posX) + (posX > 0 ? "W" : "E") + " " + ((int) posZ) + (posZ > 0 ? "N" : "S");
		if (!pickupable)
			return;
		String msg = t.get("tc.event.object.destroy", DiscordConnect.botLang())
				.replace("PH_PLAYER", discordEventPlayerLabel(player))
				.replace("PH_OBJECT_NAME", name)
				.replace("PH_LOCATION", player.getPosition().toString().replaceAll("[,()]", ""))
				.replace("PH_MAP_COORDINATES", posMap);
		eventLogger().debug(msg);
		s.eventLogs.publish("object.destroyed", () -> AuditEvent.create(player,
                EventMessage.localized(t, "tc.event.object.destroy", java.util.Map.of("PH_PLAYER", player.getName(), "PH_OBJECT_NAME", name, "PH_LOCATION", player.getPosition().toString().replaceAll("[,()]", ""), "PH_MAP_COORDINATES", posMap)),
                "object.destroyed", "oz-admin-utils", "objects"));
	}

	public void onNpcDeath(NpcDeathEvent event) {
		// Cause.KilledByPlayer);
		Npc npc = event.getNpc();
		if (npc == null)
			return;
		String name = npc.getName();
		String npcClass = npc.getDefinition().name;
		Vector3f pos = event.getDeathPosition();
		String posMap = ((int) pos.x) + (pos.x > 0 ? "W" : "E") + " " + ((int) pos.z) + (pos.z > 0 ? "N" : "S");

		String replacementNPCNameString = (name != null) ? name : "Unnamed NPC";
		String replacementNPCClassString = (npcClass != null) ? npcClass : "Unknown class";
		String replacementLocatioString = (pos != null) ? pos.toString() : "x x x (N/A)";
		String replacementMapCoordinates = (posMap != null) ? posMap : "xW xN";

		boolean isMount = npc.getDefinition().type == Npcs.Type.Mount;
		boolean isAnimal = npc.getDefinition().type == Npcs.Type.Animal;
		boolean isAggressive = npc.getDefinition().behaviour.compareTo(Behaviour.Aggressive) == 0;

		if (event.getCause() != NpcDeathEvent.Cause.KilledByPlayer) {
			s.eventLogs.publish("npc.death", () -> AuditEvent.create(null,
                EventMessage.localized(t, "tc.event.kill.npc", java.util.Map.of(
                    "PH_NPC_NAME", replacementNPCNameString,
                    "PH_CAUSE", event.getCause().toString())),
                "npc.death", "oz-admin-utils", "npc"));
			return;
		}
		Player player = (Player) event.getKiller();

		if (isMount) {
			// a mount was killed
			String msg = t.get("tc.event.kill.mount", DiscordConnect.botLang())
					.replace("PH_PLAYER", discordEventPlayerLabel(player))
					.replace("PH_NPC_NAME", replacementNPCNameString)
					.replace("PH_NPC_CLASS", replacementNPCClassString)
					.replace("PH_LOCATION", replacementLocatioString)
					.replace("PH_MAP_COORDINATES", replacementMapCoordinates);
			eventLogger().debug(msg);
			s.eventLogs.publish("npc.mount.killed", () -> AuditEvent.create(player,
                EventMessage.localized(t, "tc.event.kill.mount", java.util.Map.of("PH_PLAYER", player.getName(), "PH_NPC_NAME", replacementNPCNameString, "PH_NPC_CLASS", replacementNPCClassString, "PH_LOCATION", replacementLocatioString, "PH_MAP_COORDINATES", replacementMapCoordinates)),
                "npc.mount.killed", "oz-admin-utils", "npc"));
			return;
		} else if (isAnimal && !isAggressive) {
			// Non agressive animal was killed
			String msg = t.get("tc.event.kill.animal", DiscordConnect.botLang())
					.replace("PH_PLAYER", discordEventPlayerLabel(player))
					.replace("PH_NPC_NAME", replacementNPCNameString)
					.replace("PH_NPC_CLASS", replacementNPCClassString)
					.replace("PH_LOCATION", replacementLocatioString)
					.replace("PH_MAP_COORDINATES", replacementMapCoordinates);
			eventLogger().debug(msg);
			s.eventLogs.publish("npc.animal.killed", () -> AuditEvent.create(player,
                EventMessage.localized(t, "tc.event.kill.animal", java.util.Map.of("PH_PLAYER", player.getName(), "PH_NPC_NAME", replacementNPCNameString, "PH_NPC_CLASS", replacementNPCClassString, "PH_LOCATION", replacementLocatioString, "PH_MAP_COORDINATES", replacementMapCoordinates)),
                "npc.animal.killed", "oz-admin-utils", "npc"));
			return;
		}

	}

	public void onSeasonChange(SeasonChangeEvent event) {
		String season = t.get("TC_SEASON_" + Server.getCurrentSeason().toString().toUpperCase(),
				DiscordConnect.botLang());
		String seasonTo = t.get("TC_SEASON_" + event.getSeason().toString().toUpperCase(),
				DiscordConnect.botLang());
		String message = t.get("tc.event.season.change", DiscordConnect.botLang())
				.replace("PH_SEASON_FROM", season)
				.replace("PH_SEASON_TO", seasonTo);
		eventLogger().debug(message);

		s.eventLogs.publish("world.season.changed", () -> AuditEvent.create(null,
                EventMessage.localizedWithMessages(t, "tc.event.season.change", java.util.Map.of(
                        "PH_SEASON_FROM", EventMessage.localized(t, "TC_SEASON_" + Server.getCurrentSeason().toString().toUpperCase(), java.util.Map.of()),
                        "PH_SEASON_TO", EventMessage.localized(t, "TC_SEASON_" + event.getSeason().toString().toUpperCase(), java.util.Map.of()))),
                "world.season.changed", "oz-admin-utils", "world"));
	}

	public void onWeatherChange(WeatherChangeEvent event) {
		WeatherDefs.Weather defCurrent = event.getCurrentWeather();
		String currentWeatherName = defCurrent.name;
		WeatherDefs.Weather defNext = event.getNextWeather();
		String nextWeatherName = defNext != null ? defNext.name : "";

		String message = t.get("tc.event.weather.change", DiscordConnect.botLang())
				.replace("PH_WEATHER_FROM",
						t.get("TC_WEATHER_" + currentWeatherName.toUpperCase(), DiscordConnect.botLang()))
				.replace("PH_WEATHER_TO",
						t.get("TC_WEATHER_" + nextWeatherName.toUpperCase(), DiscordConnect.botLang()));

		eventLogger().debug(message);

		s.eventLogs.publish("world.weather.changed", () -> AuditEvent.create(null,
                EventMessage.localizedWithMessages(t, "tc.event.weather.change", java.util.Map.of(
                        "PH_WEATHER_FROM", EventMessage.localized(t, "TC_WEATHER_" + currentWeatherName.toUpperCase(), java.util.Map.of()),
                        "PH_WEATHER_TO", EventMessage.localized(t, "TC_WEATHER_" + nextWeatherName.toUpperCase(), java.util.Map.of()))),
                "world.weather.changed", "oz-admin-utils", "world"));
	}

	public void onPlayerTeleport(PlayerTeleportEvent event) {
		Player player = event.getPlayer();

		String message = t.get("tc.event.player.teleport", DiscordConnect.botLang())
				.replace("PH_PLAYER", discordEventPlayerLabel(player))
				.replace("PH_LOCATION", player.getPosition().toString().replaceAll("[,()]", ""));

		eventLogger().debug(message);
		s.eventLogs.publish("player.teleport", () -> AuditEvent.create(player,
                EventMessage.localized(t, "tc.event.player.teleport", java.util.Map.of("PH_PLAYER", player.getName(), "PH_LOCATION", player.getPosition().toString().replaceAll("[,()]", ""))),
                "player.teleport", "oz-admin-utils", "player"));
	}

}
