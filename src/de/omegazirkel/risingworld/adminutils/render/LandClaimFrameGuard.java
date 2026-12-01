package de.omegazirkel.risingworld.adminutils.render;

import java.lang.reflect.InvocationTargetException;

import net.risingworld.api.Plugin;
import net.risingworld.api.objects.Player;

/** Optional Land Claim contract. Unknown or outdated provider state blocks capture. */
public final class LandClaimFrameGuard {
    private static final String LAND_CLAIM = "OZ - Land Claim";
    private final Plugin owner;

    public LandClaimFrameGuard(Plugin owner) {
        this.owner = owner;
    }

    public Snapshot snapshot(Player player) {
        Plugin provider = owner.getPluginByName(LAND_CLAIM);
        if (provider == null) return new Snapshot(null, null);
        try {
            Object result = provider.getClass().getMethod("satelliteFrameVersion", Player.class)
                    .invoke(provider, player);
            return result instanceof Long version ? new Snapshot(provider, version) : null;
        } catch (ReflectiveOperationException | RuntimeException ex) {
            return null;
        }
    }

    public boolean runIfCurrent(Player player, Snapshot snapshot, Runnable action) {
        Plugin provider = owner.getPluginByName(LAND_CLAIM);
        if (provider != snapshot.provider()) return false;
        if (provider == null) {
            action.run();
            return true;
        }
        try {
            Object result = provider.getClass()
                    .getMethod("withSatelliteFrameVersion", Player.class, long.class, Runnable.class)
                    .invoke(provider, player, snapshot.version(), action);
            return Boolean.TRUE.equals(result);
        } catch (InvocationTargetException ex) {
            if (ex.getCause() instanceof RuntimeException cause) throw cause;
            return false;
        } catch (ReflectiveOperationException | RuntimeException ex) {
            return false;
        }
    }

    public record Snapshot(Plugin provider, Long version) { }
}
