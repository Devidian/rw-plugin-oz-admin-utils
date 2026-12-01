package de.omegazirkel.risingworld.adminutils.blueprint;

import java.sql.SQLException;

import de.omegazirkel.risingworld.adminutils.DiscordConnect;
import de.omegazirkel.risingworld.adminutils.PluginSettings;
import de.omegazirkel.risingworld.adminutils.blueprint.BlueprintProvenanceStore.Signature;
import de.omegazirkel.risingworld.tools.I18n;
import de.omegazirkel.risingworld.tools.OZLogger;
import net.risingworld.api.events.player.PlayerCreateBlueprintEvent;
import net.risingworld.api.events.player.world.PlayerPlaceBlueprintEvent;
import net.risingworld.api.objects.Player;

/** Creation audit and placement rules for world-local blueprints. */
public final class BlueprintService {
    private final BlueprintProvenanceStore store;
    private final PluginSettings settings;
    private final I18n i18n;
    private final OZLogger logger;
    private final boolean signaturesAvailable;

    public BlueprintService(BlueprintProvenanceStore store, PluginSettings settings, I18n i18n, OZLogger logger,
                            boolean signaturesAvailable) {
        this.store = store;
        this.settings = settings;
        this.i18n = i18n;
        this.logger = logger;
        this.signaturesAvailable = signaturesAvailable;
    }

    public void onCreate(PlayerCreateBlueprintEvent event) {
        if (!signaturesAvailable) return;
        Player player = event.getPlayer();
        if (player == null || event.isCancelled()) return;
        Signature signature = new Signature(event.getConstructionCount(), event.getObjectCount(),
                event.getPlantCount(), event.getTerrainCount(), event.getConstructionsHash(),
                event.getObjectsHash(), event.getPlantsHash(), event.getTerrainHash());
        try {
            if (store == null) throw new SQLException("Blueprint provenance store unavailable");
            store.save(player.getDbID(), signature);
        } catch (SQLException ex) {
            logger.error("Could not save blueprint provenance for player " + player.getDbID() + ": " + ex.getMessage());
            if (settings.maxConstructionCountInExternalBlueprints >= 0) {
                event.setCancelled(true);
                showError(player, "tc.blueprint.provenance.database");
            }
            return;
        }
        settings.eventLogs.publish("blueprint.created", () -> de.omegazirkel.risingworld.tools.bridge.AuditEvent.create(player,
                de.omegazirkel.risingworld.tools.bridge.EventMessage.localized(i18n, "tc.event.blueprint.created", java.util.Map.of(
                        "PH_PLAYER", player.getName(), "PH_DBID", "-",
                        "PH_DETAILS", details(signature, event.getSize(), event.getPosition(),
                                event.getWorldBounds()))),
                "blueprint.created", "oz-admin-utils", "blueprints"));
    }

    public void onPlace(PlayerPlaceBlueprintEvent event) {
        Player player = event.getPlayer();
        if (player == null || event.isCancelled()) return;
        boolean admin = player.isAdmin();
        if (decide(settings.maxConstructionCountInExternalBlueprints, settings.blueprintMinPlayHours,
                settings.blueprintAdminExempt, admin, player.getTotalPlayTime(), event.getConstructionCount(), true)
                == Decision.PLAYTIME) {
            reject(event, player, Decision.PLAYTIME);
            if (signaturesAvailable) reportPlace(event, player, signature(event), Decision.PLAYTIME);
            return;
        }
        if (!signaturesAvailable) return;
        Signature signature = signature(event);
        boolean known = true;
        Decision decision;
        if (needsLookup(settings.maxConstructionCountInExternalBlueprints, settings.blueprintAdminExempt,
                admin, signature.constructionCount())) {
            try {
                if (store == null) throw new SQLException("Blueprint provenance store unavailable");
                known = store.contains(signature);
            } catch (SQLException ex) {
                logger.error("Could not check blueprint provenance for player " + player.getDbID() + ": " + ex.getMessage());
                decision = Decision.DATABASE;
                reject(event, player, decision);
                reportPlace(event, player, signature, decision);
                return;
            }
        }
        decision = decide(settings.maxConstructionCountInExternalBlueprints, settings.blueprintMinPlayHours,
                settings.blueprintAdminExempt, admin, player.getTotalPlayTime(), signature.constructionCount(), known);
        if (decision != Decision.ALLOWED) reject(event, player, decision);
        reportPlace(event, player, signature, decision);
    }

    private static Signature signature(PlayerPlaceBlueprintEvent event) {
        return new Signature(event.getConstructionCount(), event.getObjectCount(), event.getPlantCount(),
                event.getTerrainCount(), event.getConstructionsHash(), event.getObjectsHash(),
                event.getPlantsHash(), event.getTerrainHash());
    }

    private void reject(PlayerPlaceBlueprintEvent event, Player player, Decision decision) {
        event.setCancelled(true);
        String key = switch (decision) {
            case PLAYTIME -> "tc.blueprint.playtime.required";
            case EXTERNAL -> "tc.blueprint.provenance.external";
            case DATABASE -> "tc.blueprint.provenance.database";
            case ALLOWED -> throw new IllegalArgumentException("Cannot reject an allowed placement");
        };
        showError(player, key);
    }

    private void showError(Player player, String key) {
        player.showErrorMessageBox(i18n.get("tc.blueprint.error.title", player),
                i18n.get(key, player).replace("PH_HOURS", Integer.toString(settings.blueprintMinPlayHours)));
    }

    private void reportPlace(PlayerPlaceBlueprintEvent event, Player player, Signature signature, Decision decision) {
        settings.eventLogs.publish("blueprint.placed", () -> de.omegazirkel.risingworld.tools.bridge.AuditEvent.create(player,
                de.omegazirkel.risingworld.tools.bridge.EventMessage.localized(i18n, "tc.event.blueprint.placed", java.util.Map.of(
                        "PH_PLAYER", player.getName(), "PH_DBID", "-", "PH_RESULT", decision.name(),
                        "PH_BLUEPRINT_ID", Long.toString(event.getBlueprintID()), "PH_CREATOR", "-",
                        "PH_DETAILS", details(signature, event.getSize(), event.getPosition(),
                                event.getWorldBounds()))),
                "blueprint.placed", "oz-admin-utils", "blueprints"));
    }

    private static String details(Signature signature, Object size, Object position, Object worldBounds) {
        return "C/O/P/T=" + signature.constructionCount() + "/" + signature.objectCount() + "/"
                + signature.plantCount() + "/" + signature.terrainCount()
                + ", hashes=" + signature.constructionsHash() + "/" + signature.objectsHash() + "/"
                + signature.plantsHash() + "/" + signature.terrainHash()
                + ", size=" + size + ", position=" + position + ", world bounds=" + worldBounds;
    }

    private static String discordPlayerLabel(Player player) {
        return de.omegazirkel.risingworld.tools.ExternalDataConsent.isGranted(player,
                de.omegazirkel.risingworld.tools.ExternalDataConsent.Purpose.DISCORD)
                ? player.getName() : "Spieler #" + player.getDbID();
    }

    static boolean needsLookup(int maximum, boolean adminExempt, boolean admin, int constructions) {
        return !(adminExempt && admin) && maximum >= 0 && (maximum == 0 || constructions > maximum);
    }

    static Decision decide(int maximum, int minimumHours, boolean adminExempt, boolean admin,
                           long playSeconds, int constructions, boolean known) {
        if (adminExempt && admin) return Decision.ALLOWED;
        if (minimumHours > 0 && playSeconds < minimumHours * 3600L) return Decision.PLAYTIME;
        if (needsLookup(maximum, adminExempt, admin, constructions) && !known) return Decision.EXTERNAL;
        return Decision.ALLOWED;
    }

    enum Decision { ALLOWED, PLAYTIME, EXTERNAL, DATABASE }
}
