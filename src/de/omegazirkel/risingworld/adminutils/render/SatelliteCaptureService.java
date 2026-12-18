package de.omegazirkel.risingworld.adminutils.render;

import de.omegazirkel.risingworld.tools.OZLogger;
import de.omegazirkel.risingworld.tools.privacy.PlayerErasureService;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.sql.SQLException;
import java.util.HashMap;
import java.util.Map;
import java.util.function.BooleanSupplier;
import javax.imageio.ImageIO;
import net.risingworld.api.Internals;
import net.risingworld.api.objects.Player;
import net.risingworld.api.utils.Utils.ChunkUtils;
import net.risingworld.api.utils.Vector3d;
import net.risingworld.api.utils.Vector3i;

/** Captures a single client-rendered world chunk for the satellite tile store. */
public final class SatelliteCaptureService {
    private static final long CAPTURE_TIMEOUT_MS = 30_000L;
    private final SatelliteImageStore images;
    private final RenderWorldService renderState;
    private final OZLogger logger;
    private final LandClaimFrameGuard frameGuard;
    private final Map<Integer, PendingCapture> pendingPlayers = new HashMap<>();
    private final Map<ChunkKey, PendingCapture> pendingChunks = new HashMap<>();

    private record ChunkKey(int x, int z) {}
    private static final class PendingCapture {
        private final int playerId;
        private final ChunkKey chunk;
        private final long requestedAt;
        private boolean invalidated;

        private PendingCapture(int playerId, ChunkKey chunk, long requestedAt) {
            this.playerId = playerId;
            this.chunk = chunk;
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

    public void captureIfChanged(Player player, Vector3i chunk, int resolution, long refreshInterval, BooleanSupplier eligible) {
        if (player == null || chunk == null) return;
        SatelliteImageStore.validateResolution(resolution);
        int playerId = player.getDbID();
        if (PlayerErasureService.isPending(playerId)) return;
        long now = System.currentTimeMillis();
        PendingCapture request = new PendingCapture(playerId, new ChunkKey(chunk.x, chunk.z), now);
        if (!reserve(request)) return;
        try {
            if (!images.needsCapture(chunk.x, chunk.z, resolution, now, refreshInterval,
                    renderState.terrainChangedAt(chunk.x, chunk.z))) {
                release(request);
                return;
            }
            LandClaimFrameGuard.Snapshot snapshot = cameraInChunk(player, chunk) ? frameGuard.snapshot(player) : null;
            if (snapshot == null) {
                release(request);
                return;
            }
            Internals.renderImage(player, "world", "resolution=" + resolution + " chunks=0 format=png alpha=true", image -> {
                try {
                    if (!isCurrent(request) || PlayerErasureService.isPending(playerId)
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
                        storeIfCurrent(request, resolution, output.toByteArray(), eligible);
                    });
                } catch (IOException | RuntimeException ex) {
                    logger.warn("Failed to store satellite image for chunk " + chunk.x + "," + chunk.z
                            + ": " + ex.getMessage());
                } finally {
                    release(request);
                }
            });
        } catch (SQLException | RuntimeException ex) {
            release(request);
            logger.warn("Failed to request satellite render for chunk " + chunk.x + "," + chunk.z
                    + ": " + ex.getMessage());
        }
    }

    private synchronized boolean reserve(PendingCapture request) {
        PendingCapture playerCapture = pendingPlayers.get(request.playerId);
        PendingCapture chunkCapture = pendingChunks.get(request.chunk);
        if (isActive(playerCapture, request.requestedAt) || isActive(chunkCapture, request.requestedAt)) {
            return false;
        }
        release(playerCapture);
        release(chunkCapture);
        pendingPlayers.put(request.playerId, request);
        pendingChunks.put(request.chunk, request);
        return true;
    }

    private static boolean isActive(PendingCapture pending, long now) {
        return pending != null && now - pending.requestedAt < CAPTURE_TIMEOUT_MS;
    }

    private synchronized void release(PendingCapture request) {
        if (request == null) return;
        pendingPlayers.remove(request.playerId, request);
        pendingChunks.remove(request.chunk, request);
    }

    private synchronized boolean isCurrent(PendingCapture request) {
        return pendingPlayers.get(request.playerId) == request
                && !request.invalidated && isActive(request, System.currentTimeMillis());
    }

    private synchronized void storeIfCurrent(PendingCapture request, int resolution, byte[] png,
            BooleanSupplier eligible) {
        if (!isCurrent(request) || !eligible.getAsBoolean()) return;
        ChunkKey chunk = request.chunk;
        try {
            if (images.putImage(chunk.x(), chunk.z(), resolution, png, request.requestedAt)) {
                logger.info("Stored satellite image for chunk " + chunk.x() + "," + chunk.z()
                        + " at " + resolution + " px");
            }
        } catch (IOException | SQLException ex) {
            throw new IllegalStateException(ex);
        }
    }

    public synchronized void invalidate(int x, int z) {
        PendingCapture pending = pendingChunks.get(new ChunkKey(x, z));
        if (pending != null) pending.invalidated = true;
        try {
            images.invalidate(x, z, System.currentTimeMillis());
        } catch (SQLException ex) {
            logger.warn("Failed to invalidate satellite image for chunk " + x + "," + z + ": " + ex.getMessage());
        }
    }

    public synchronized boolean hasPendingCapture(int playerDbId) {
        return isActive(pendingPlayers.get(playerDbId), System.currentTimeMillis());
    }

    public synchronized void cancel(int playerDbId) {
        release(pendingPlayers.get(playerDbId));
    }

    public synchronized void close() {
        pendingPlayers.clear();
        pendingChunks.clear();
    }

    private static boolean cameraInChunk(Player player, Vector3i expected) {
        Vector3d view = player.getViewPosition64();
        if (view == null) return false;
        Vector3i observed = ChunkUtils.getChunkPosition(view);
        return observed.x == expected.x && observed.z == expected.z;
    }
}
