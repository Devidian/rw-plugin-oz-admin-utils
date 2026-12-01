package de.omegazirkel.risingworld.adminutils.render;

import de.omegazirkel.risingworld.tools.OZLogger;
import de.omegazirkel.risingworld.tools.privacy.PlayerErasureService;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.sql.SQLException;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.BooleanSupplier;
import javax.imageio.ImageIO;
import net.risingworld.api.Internals;
import net.risingworld.api.objects.Player;
import net.risingworld.api.utils.Utils.ChunkUtils;
import net.risingworld.api.utils.Vector3f;
import net.risingworld.api.utils.Vector3i;

/** Captures a single client-rendered world chunk for the satellite tile store. */
public final class SatelliteCaptureService {
    private static final long CAPTURE_TIMEOUT_MS = 30_000L;
    private final SatelliteImageStore images;
    private final RenderWorldService renderState;
    private final OZLogger logger;
    private final LandClaimFrameGuard frameGuard;
    private final ConcurrentHashMap<Integer, PendingCapture> pendingPlayers = new ConcurrentHashMap<>();

    private static final class PendingCapture {
        private final long requestedAt;

        private PendingCapture(long requestedAt) {
            this.requestedAt = requestedAt;
        }
    }

    public SatelliteCaptureService(SatelliteImageStore images, RenderWorldService renderState, OZLogger logger,
            LandClaimFrameGuard frameGuard) {
        this.images = images;
        this.renderState = renderState;
        this.logger = logger;
        this.frameGuard = frameGuard;
    }

    public void captureIfChanged(Player player, Vector3i chunk, int resolution, BooleanSupplier eligible) {
        if (player == null || chunk == null) return;
        SatelliteImageStore.validateResolution(resolution);
        int playerId = player.getDbID();
        if (PlayerErasureService.isPending(playerId)) return;
        long now = System.currentTimeMillis();
        PendingCapture request = new PendingCapture(now);
        if (pendingPlayers.compute(playerId, (id, current) ->
                current == null || now - current.requestedAt >= CAPTURE_TIMEOUT_MS ? request : current) != request) {
            return;
        }
        try {
            if (!images.needsCapture(chunk.x, chunk.z, resolution)
                    && !renderState.shouldCapture(playerId, chunk.x, chunk.z, now)) {
                pendingPlayers.remove(playerId, request);
                return;
            }
            LandClaimFrameGuard.Snapshot snapshot = cameraInChunk(player, chunk) ? frameGuard.snapshot(player) : null;
            if (snapshot == null) {
                pendingPlayers.remove(playerId, request);
                return;
            }
            Internals.renderImage(player, "world", "resolution=" + resolution + " chunks=0 format=png alpha=true", image -> {
                try {
                    if (pendingPlayers.get(playerId) != request || PlayerErasureService.isPending(playerId)
                            || !eligible.getAsBoolean()
                            || !cameraInChunk(player, chunk)) return;
                    if (image == null) {
                        logger.warn("Satellite render failed for chunk " + chunk.x + "," + chunk.z);
                        return;
                    }
                    if (image.getWidth() != resolution || image.getHeight() != resolution) {
                        logger.warn("Satellite render returned unexpected image dimensions for chunk "
                                + chunk.x + "," + chunk.z);
                        return;
                    }
                    var output = new ByteArrayOutputStream();
                    if (!ImageIO.write(image, "png", output)) throw new IOException("PNG encoder unavailable");
                    frameGuard.runIfCurrent(player, snapshot, () -> {
                        if (pendingPlayers.get(playerId) != request || !eligible.getAsBoolean()) return;
                        try {
                            boolean stored = images.putImage(chunk.x, chunk.z, resolution, output.toByteArray());
                            renderState.recordRender(playerId, chunk.x, chunk.z, request.requestedAt);
                            if (stored) logger.info("Stored satellite image for chunk " + chunk.x + "," + chunk.z
                                    + " at " + resolution + " px");
                        } catch (IOException | SQLException ex) {
                            throw new IllegalStateException(ex);
                        }
                    });
                } catch (IOException | RuntimeException ex) {
                    logger.warn("Failed to store satellite image for chunk " + chunk.x + "," + chunk.z
                            + ": " + ex.getMessage());
                } finally {
                    pendingPlayers.remove(playerId, request);
                }
            });
        } catch (SQLException | RuntimeException ex) {
            pendingPlayers.remove(playerId, request);
            logger.warn("Failed to request satellite render for chunk " + chunk.x + "," + chunk.z
                    + ": " + ex.getMessage());
        }
    }

    public boolean hasPendingCapture(int playerDbId) {
        return pendingPlayers.containsKey(playerDbId);
    }

    public void cancel(int playerDbId) {
        pendingPlayers.remove(playerDbId);
    }

    public void close() {
        pendingPlayers.clear();
    }

    private static boolean cameraInChunk(Player player, Vector3i expected) {
        Vector3f view = player.getViewPosition();
        if (view == null) return false;
        Vector3i observed = ChunkUtils.getChunkPosition(view);
        return observed.x == expected.x && observed.z == expected.z;
    }
}
