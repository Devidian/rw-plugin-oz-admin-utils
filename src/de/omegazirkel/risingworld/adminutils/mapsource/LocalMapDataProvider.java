package de.omegazirkel.risingworld.adminutils.mapsource;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

import de.omegazirkel.risingworld.adminutils.render.SatelliteImageStore;
import de.omegazirkel.risingworld.tools.bridge.MapDataBridge.Provider;
import de.omegazirkel.risingworld.tools.bridge.MapDataBridge.SatelliteVersion;
import de.omegazirkel.risingworld.tools.bridge.MapDataBridge.TerrainChunk;
import de.omegazirkel.risingworld.tools.bridge.MapDataBridge.TerrainVersion;

/** Offers the current world's native map stores to the local renderer. */
public final class LocalMapDataProvider implements Provider {
    private final MapChunkSourceStore terrain;
    private final SatelliteImageStore satellite;

    public LocalMapDataProvider(MapChunkSourceStore terrain, SatelliteImageStore satellite) {
        this.terrain = terrain;
        this.satellite = satellite;
    }

    @Override public List<TerrainChunk> pollTerrain(int limit) throws SQLException {
        return terrain.pendingTerrain(limit);
    }

    @Override public Optional<TerrainChunk> readTerrain(int chunkX, int chunkZ) throws SQLException {
        return terrain.readTerrain(chunkX, chunkZ);
    }

    @Override public List<SatelliteVersion> pollSatellite(int limit) throws SQLException {
        return satellite.pendingLocal(limit);
    }

    @Override public Optional<SatelliteVersion> findSatellite(int chunkX, int chunkZ) throws SQLException {
        return satellite.findLocal(chunkX, chunkZ);
    }

    @Override public Optional<ByteBuffer> readSatellite(SatelliteVersion version) throws SQLException, IOException {
        return satellite.readLocal(version).map(ByteBuffer::wrap);
    }

    @Override public boolean acknowledgeTerrain(TerrainVersion version) throws SQLException {
        return terrain.acknowledgeLocal(version, System.currentTimeMillis());
    }

    @Override public boolean acknowledgeSatellite(SatelliteVersion version) throws SQLException {
        return satellite.acknowledgeLocal(version);
    }
}
