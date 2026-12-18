package de.omegazirkel.risingworld;

import java.nio.file.Path;

import de.omegazirkel.risingworld.adminutils.PrisonIncarcerationService;
import de.omegazirkel.risingworld.adminutils.PrisonReleaseService;
import de.omegazirkel.risingworld.adminutils.db.PrisonService;
import de.omegazirkel.risingworld.adminutils.db.PrisonerService;
import de.omegazirkel.risingworld.tools.FileChangeListener;
import de.omegazirkel.risingworld.tools.OZLogger;
import net.risingworld.api.events.EventMethod;
import net.risingworld.api.events.Listener;
import net.risingworld.api.events.npc.NpcAddSaddleEvent;
import net.risingworld.api.events.npc.NpcDamageEvent;
import net.risingworld.api.events.npc.NpcDeathEvent;
import net.risingworld.api.events.npc.NpcRemoveSaddleBagEvent;
import net.risingworld.api.events.npc.NpcRemoveSaddleEvent;
import net.risingworld.api.events.player.PlayerChangeStateEvent;
import net.risingworld.api.events.player.PlayerCreateBlueprintEvent;
import net.risingworld.api.events.player.PlayerCommandEvent;
import net.risingworld.api.events.player.PlayerConnectEvent;
import net.risingworld.api.events.player.PlayerDeathEvent;
import net.risingworld.api.events.player.PlayerDisconnectEvent;
import net.risingworld.api.events.player.PlayerEnterChunkEvent;
import net.risingworld.api.events.player.PlayerHitNpcEvent;
import net.risingworld.api.events.player.PlayerMountNpcEvent;
import net.risingworld.api.events.player.PlayerNpcInteractionEvent;
import net.risingworld.api.events.player.PlayerNpcLeashEvent;
import net.risingworld.api.events.player.world.PlayerPlaceBlueprintEvent;
import net.risingworld.api.events.player.world.PlayerPlaceVegetationEvent;
import net.risingworld.api.events.player.world.PlayerRemoveVegetationEvent;
import net.risingworld.api.events.player.world.PlayerDestroyVegetationEvent;
import net.risingworld.api.events.player.world.PlayerCreativePlaceVegetationEvent;
import net.risingworld.api.events.player.world.PlayerCreativeRemoveVegetationEvent;
import net.risingworld.api.events.player.world.PlayerPlaceGrassEvent;
import net.risingworld.api.events.player.world.PlayerRemoveGrassEvent;
import net.risingworld.api.events.player.world.PlayerPlaceWaterEvent;
import net.risingworld.api.events.player.world.PlayerRemoveWaterEvent;
import net.risingworld.api.events.player.world.PlayerPlaceTerrainEvent;
import net.risingworld.api.events.player.world.PlayerDestroyTerrainEvent;
import net.risingworld.api.events.player.world.PlayerPlaceConstructionEvent;
import net.risingworld.api.events.player.world.PlayerRemoveConstructionEvent;
import net.risingworld.api.events.player.world.PlayerDestroyConstructionEvent;
import net.risingworld.api.events.player.world.PlayerEditConstructionEvent;
import net.risingworld.api.events.player.world.PlayerChangeConstructionColorEvent;
import net.risingworld.api.events.player.world.PlayerPlaceObjectEvent;
import net.risingworld.api.events.player.world.PlayerChangeObjectColorEvent;
import net.risingworld.api.events.player.world.PlayerCreativeRemoveConstructionEvent;
import net.risingworld.api.events.player.world.PlayerCreativeRemoveObjectEvent;
import net.risingworld.api.events.player.PlayerSpawnEvent;
import net.risingworld.api.events.player.PlayerTeleportEvent;
import net.risingworld.api.events.player.world.PlayerDestroyObjectEvent;
import net.risingworld.api.events.player.world.PlayerRemoveObjectEvent;
import net.risingworld.api.events.world.SeasonChangeEvent;
import net.risingworld.api.events.world.WeatherChangeEvent;

/** Rising World entry point; administration behavior lives in {@link AdminUtilsRuntime}. */
public final class AdminUtils extends AdminUtilsRuntime implements Listener, FileChangeListener {
    public static final String PRISONER_AREA_PERMISSION_FILE = AdminUtilsRuntime.PRISONER_AREA_PERMISSION_FILE;
    public static final String PRISONER_AREA_PERMISSION = AdminUtilsRuntime.PRISONER_AREA_PERMISSION;

    public static OZLogger logger() { return AdminUtilsRuntime.logger(); }
    public static OZLogger eventLogger() { return AdminUtilsRuntime.eventLogger(); }
    public static PrisonService prisonService() { return AdminUtilsRuntime.prisonService(); }
    public static PrisonerService prisonerService() { return AdminUtilsRuntime.prisonerService(); }
    public static PrisonIncarcerationService prisonIncarcerationService() {
        return AdminUtilsRuntime.prisonIncarcerationService();
    }
    public static PrisonReleaseService prisonReleaseService() {
        return AdminUtilsRuntime.prisonReleaseService();
    }
    public String requestRestartFromDiscord() { return super.requestRestartFromDiscord(); }
    public String requestRestartFromPlayer(net.risingworld.api.objects.Player player) {
        return super.requestRestartFromPlayer(player);
    }

    @Override
    public void onEnable() {
        super.onEnable();
        registerEventListener(this);
    }

    @Override public void onDisable() { super.onDisable(); }
    @Override public void onSettingsChanged(Path settingsPath) { super.onSettingsChanged(settingsPath); }

    @Override @EventMethod public void onPlayerCommand(PlayerCommandEvent e) { super.onPlayerCommand(e); }
    @Override @EventMethod public void onPlayerSpawnEvent(PlayerSpawnEvent e) { super.onPlayerSpawnEvent(e); }
    @Override @EventMethod public void onPlayerEnterChunk(PlayerEnterChunkEvent e) { super.onPlayerEnterChunk(e); }
    @Override @EventMethod public void onPlayerChangeStateEvent(PlayerChangeStateEvent e) { super.onPlayerChangeStateEvent(e); }
    @Override @EventMethod public void onNpcDamageEvent(NpcDamageEvent e) { super.onNpcDamageEvent(e); }
    @Override @EventMethod public void onPlayerHitNpcEvent(PlayerHitNpcEvent e) { super.onPlayerHitNpcEvent(e); }
    @Override @EventMethod public void onPlayerNpcInteractionEvent(PlayerNpcInteractionEvent e) { super.onPlayerNpcInteractionEvent(e); }
    @EventMethod public void onPlayerNpcLeashEvent(PlayerNpcLeashEvent e) { super.onPlayerNpcLeashEvent(e); }
    @EventMethod public void onPlayerCreateBlueprintEvent(PlayerCreateBlueprintEvent e) { super.onPlayerCreateBlueprintEvent(e); }
    @EventMethod public void onPlayerPlaceBlueprintEvent(PlayerPlaceBlueprintEvent e) { super.onPlayerPlaceBlueprintEvent(e); }
    @Override @EventMethod public void onPlayerMountNpcEvent(PlayerMountNpcEvent e) { super.onPlayerMountNpcEvent(e); }
    @Override @EventMethod public void onNpcAddSaddleEvent(NpcAddSaddleEvent e) { super.onNpcAddSaddleEvent(e); }
    @Override @EventMethod public void onNpcRemoveSaddleEvent(NpcRemoveSaddleEvent e) { super.onNpcRemoveSaddleEvent(e); }
    @Override @EventMethod public void onNpcRemoveSaddleBagEvent(NpcRemoveSaddleBagEvent e) { super.onNpcRemoveSaddleBagEvent(e); }
    @Override @EventMethod public void onPlayerDeath(PlayerDeathEvent e) { super.onPlayerDeath(e); }
    @Override @EventMethod public void onPlayerConnect(PlayerConnectEvent e) { super.onPlayerConnect(e); }
    @Override @EventMethod public void onPlayerDisconnect(PlayerDisconnectEvent e) { super.onPlayerDisconnect(e); }
    @Override @EventMethod public void onPlayerRemoveObject(PlayerRemoveObjectEvent e) { super.onPlayerRemoveObject(e); invalidateSatelliteChunk(e.getChunkPositionX(), e.getChunkPositionZ(), e); }
    @Override @EventMethod public void onPlayerDestroyObject(PlayerDestroyObjectEvent e) { super.onPlayerDestroyObject(e); invalidateSatelliteChunk(e.getChunkPositionX(), e.getChunkPositionZ(), e); }
    @EventMethod public void onPlayerPlaceTerrainSatellite(PlayerPlaceTerrainEvent e) {
        invalidateSatelliteChunk(e.getChunkPositionX(), e.getChunkPositionZ(), e);
    }
    @EventMethod public void onPlayerDestroyTerrainSatellite(PlayerDestroyTerrainEvent e) {
        invalidateSatelliteChunk(e.getChunkPositionX(), e.getChunkPositionZ(), e);
    }
    @EventMethod public void onPlayerPlaceConstructionSatellite(PlayerPlaceConstructionEvent e) {
        invalidateSatelliteChunk(e.getChunkPositionX(), e.getChunkPositionZ(), e);
    }
    @EventMethod public void onPlayerRemoveConstructionSatellite(PlayerRemoveConstructionEvent e) {
        invalidateSatelliteChunk(e.getChunkPositionX(), e.getChunkPositionZ(), e);
    }
    @EventMethod public void onPlayerDestroyConstructionSatellite(PlayerDestroyConstructionEvent e) {
        invalidateSatelliteChunk(e.getChunkPositionX(), e.getChunkPositionZ(), e);
    }
    @EventMethod public void onPlayerEditConstructionSatellite(PlayerEditConstructionEvent e) {
        invalidateSatelliteChunk(e.getChunkPositionX(), e.getChunkPositionZ(), e);
    }
    @EventMethod public void onPlayerChangeConstructionColorSatellite(PlayerChangeConstructionColorEvent e) {
        invalidateSatelliteChunk(e.getChunkPositionX(), e.getChunkPositionZ(), e);
    }
    @EventMethod public void onPlayerPlaceObjectSatellite(PlayerPlaceObjectEvent e) {
        invalidateSatelliteChunk(e.getChunkPositionX(), e.getChunkPositionZ(), e);
    }
    @EventMethod public void onPlayerChangeObjectColorSatellite(PlayerChangeObjectColorEvent e) {
        invalidateSatelliteChunk(e.getChunkPositionX(), e.getChunkPositionZ(), e);
    }
    @EventMethod public void onPlayerCreativeRemoveConstructionSatellite(PlayerCreativeRemoveConstructionEvent e) {
        invalidateSatelliteChunk(e.getChunkPositionX(), e.getChunkPositionZ(), e);
    }
    @EventMethod public void onPlayerCreativeRemoveObjectSatellite(PlayerCreativeRemoveObjectEvent e) {
        invalidateSatelliteChunk(e.getChunkPositionX(), e.getChunkPositionZ(), e);
    }
    @EventMethod public void onPlayerPlaceVegetationSatellite(PlayerPlaceVegetationEvent e) {
        invalidateSatelliteChunk(e.getChunkPositionX(), e.getChunkPositionZ(), e);
    }
    @EventMethod public void onPlayerRemoveVegetationSatellite(PlayerRemoveVegetationEvent e) {
        invalidateSatelliteChunk(e.getChunkPositionX(), e.getChunkPositionZ(), e);
    }
    @EventMethod public void onPlayerDestroyVegetationSatellite(PlayerDestroyVegetationEvent e) {
        invalidateSatelliteChunk(e.getChunkPositionX(), e.getChunkPositionZ(), e);
    }
    @EventMethod public void onPlayerCreativePlaceVegetationSatellite(PlayerCreativePlaceVegetationEvent e) {
        invalidateSatelliteChunk(e.getChunkPositionX(), e.getChunkPositionZ(), e);
    }
    @EventMethod public void onPlayerCreativeRemoveVegetationSatellite(PlayerCreativeRemoveVegetationEvent e) {
        invalidateSatelliteChunk(e.getChunkPositionX(), e.getChunkPositionZ(), e);
    }
    @EventMethod public void onPlayerPlaceGrassSatellite(PlayerPlaceGrassEvent e) {
        invalidateSatelliteChunk(e.getChunkPositionX(), e.getChunkPositionZ(), e);
    }
    @EventMethod public void onPlayerRemoveGrassSatellite(PlayerRemoveGrassEvent e) {
        invalidateSatelliteChunk(e.getChunkPositionX(), e.getChunkPositionZ(), e);
    }
    @EventMethod public void onPlayerPlaceWaterSatellite(PlayerPlaceWaterEvent e) {
        invalidateSatelliteChunk(e.getChunkPositionX(), e.getChunkPositionZ(), e);
    }
    @EventMethod public void onPlayerRemoveWaterSatellite(PlayerRemoveWaterEvent e) {
        invalidateSatelliteChunk(e.getChunkPositionX(), e.getChunkPositionZ(), e);
    }
    @Override @EventMethod public void onNpcDeath(NpcDeathEvent e) { super.onNpcDeath(e); }
    @Override @EventMethod public void onSeasonChange(SeasonChangeEvent e) { super.onSeasonChange(e); }
    @Override @EventMethod public void onWeatherChange(WeatherChangeEvent e) { super.onWeatherChange(e); }
    @Override @EventMethod public void onPlayerTeleport(PlayerTeleportEvent e) { super.onPlayerTeleport(e); }
}
