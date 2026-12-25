package de.omegazirkel.risingworld.adminutils.mapsource;

import static org.junit.Assert.*;

import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.DriverManager;
import java.util.List;
import javax.imageio.ImageIO;

import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import de.omegazirkel.risingworld.adminutils.exports.AdminUtilsMapExportService;
import de.omegazirkel.risingworld.adminutils.mapsource.MapChunkSourceStore.Acknowledgement;
import de.omegazirkel.risingworld.adminutils.render.SatelliteImageStore;
import de.omegazirkel.risingworld.tools.bridge.MapDataBridge;

public class LocalMapDataProviderTest {
    @Rule public TemporaryFolder folder = new TemporaryFolder();

    @Test public void terrainAcknowledgementsAreIsolatedAndUpdatesInvalidateSameTimestampVersions() throws Exception {
        Path path = folder.getRoot().toPath();
        try (var terrain = new MapChunkSourceStore(DriverManager.getConnection("jdbc:sqlite:" + path.resolve("world.db")));
                var satellite = new SatelliteImageStore(DriverManager.getConnection("jdbc:sqlite:" + path.resolve("world.db")), path);
                var http = DriverManager.getConnection("jdbc:sqlite:" + path.resolve("world.db"));
                var registration = MapDataBridge.register(new LocalMapDataProvider(terrain, satellite), () -> false);
                var session = MapDataBridge.acquire().orElseThrow()) {
            terrain.upsert(terrainData(-2, 3, 5));
            terrain.upsert(terrainData(-1, 0, 7));
            var first = session.pollTerrain(1).getFirst();
            assertEquals(-2, first.version().chunkX());
            assertEquals(3, first.version().chunkZ());
            assertEquals(10.5f, first.heights().getFloat(), 0f);
            assertEquals(5, first.biome().intValue());
            assertNull(first.region());

            var version = first.version();
            assertEquals(1, terrain.acknowledge(List.of(
                    new Acknowledgement(version.chunkX(), version.chunkZ(), version.updatedAtMs(), version.contentHash())), 2000));
            assertEquals(2, session.pollTerrain(2).size());
            assertEquals(0, terrain.cleanup(3000, 100, true));

            var other = session.readTerrain(-1, 0).orElseThrow();
            assertTrue(session.acknowledgeTerrain(other.version()));
            assertTrue(session.acknowledgeTerrain(other.version()));
            assertEquals(1, session.pollTerrain(2).size());
            assertEquals(2, new AdminUtilsMapExportService(http).exportMapData(null).chunks().size());

            terrain.upsert(terrainData(-2, 3, 6));
            var updated = session.pollTerrain(2).getFirst();
            assertEquals(version.contentHash(), updated.version().contentHash());
            assertTrue(updated.version().updatedAtMs() > version.updatedAtMs());
            assertFalse(session.acknowledgeTerrain(version));
            assertEquals(0, terrain.cleanup(3000, 100));
            assertEquals(1, terrain.cleanup(3000, 100, true));
            assertEquals(updated.version(), session.pollTerrain(1).getFirst().version());
        }
    }

    @Test public void satellitePollUsesExactRevisionsAndSurvivesReopening() throws Exception {
        Path path = folder.getRoot().toPath();
        String jdbc = "jdbc:sqlite:" + path.resolve("world.db");
        var firstImage = png(0xffcc0000);
        var nextImage = png(0xff0011cc);
        try (var terrain = new MapChunkSourceStore(DriverManager.getConnection(jdbc));
                var satellite = new SatelliteImageStore(DriverManager.getConnection(jdbc), path);
                var registration = MapDataBridge.register(new LocalMapDataProvider(terrain, satellite), () -> false);
                var session = MapDataBridge.acquire().orElseThrow()) {
            satellite.putImage(-2, 3, 64, firstImage);
            var first = session.pollSatellite(1).getFirst();
            assertEquals(-2, first.chunkX());
            var buffer = session.readSatellite(first).orElseThrow();
            assertTrue(buffer.isReadOnly());
            byte[] bytes = new byte[buffer.remaining()];
            buffer.get(bytes);
            assertArrayEquals(firstImage, bytes);

            satellite.putImage(-2, 3, 64, nextImage);
            var updated = session.findSatellite(-2, 3).orElseThrow();
            assertTrue(updated.revision() > first.revision());
            assertFalse(session.acknowledgeSatellite(first));
            assertTrue(session.readSatellite(first).isEmpty());

            Path source = path.resolve("satellite/source/-2/3/64.png");
            Files.write(source, firstImage);
            assertTrue(session.readSatellite(updated).isEmpty());
            assertTrue(session.pollSatellite(1).isEmpty());
            assertEquals(updated, session.findSatellite(-2, 3).orElseThrow());
            Files.write(source, nextImage);
            assertTrue(session.readSatellite(updated).isPresent());
            assertTrue(session.acknowledgeSatellite(updated));
            assertTrue(session.pollSatellite(1).isEmpty());
            assertEquals(1, satellite.changes(null, 1, 0).chunks().size());

            terrain.upsert(terrainData(1, 0, 5));
            assertTrue(session.acknowledgeTerrain(session.pollTerrain(1).getFirst().version()));
        }

        try (var terrain = new MapChunkSourceStore(DriverManager.getConnection(jdbc));
                var satellite = new SatelliteImageStore(DriverManager.getConnection(jdbc), path);
                var registration = MapDataBridge.register(new LocalMapDataProvider(terrain, satellite), () -> false);
                var session = MapDataBridge.acquire().orElseThrow()) {
            assertTrue(session.pollTerrain(1).isEmpty());
            assertTrue(session.pollSatellite(1).isEmpty());
            var version = session.findSatellite(-2, 3).orElseThrow();
            assertTrue(session.readSatellite(version).isPresent());
            assertFalse(satellite.putImage(-2, 3, 64, nextImage));
            assertTrue(session.pollSatellite(1).isEmpty());
            assertTrue(satellite.putImage(-2, 3, 64, firstImage));
            assertEquals(1, session.pollSatellite(1).size());
        }
    }

    @Test public void missingImagesNeverBlockLaterRevisionsOrReceiveAcknowledgements() throws Exception {
        Path path = folder.getRoot().toPath();
        try (var db = DriverManager.getConnection("jdbc:sqlite::memory:");
             var store = new SatelliteImageStore(db, path)) {
            for (int i=0; i<18; i++) store.putImage(i, 0, 64, png(0xff002211));
            for (int i=0; i<17; i++) {
                Files.delete(path.resolve("satellite/source/" + i + "/0/64.png"));
                var first = store.pendingLocal(1).getFirst();
                assertEquals(i, first.chunkX());
                assertTrue(store.readLocal(first).isEmpty());
            }
            assertEquals(17, store.pendingLocal(1).getFirst().chunkX());
            store.putImage(0, 0, 64, png(0xff112233));
            assertEquals(2, store.pendingLocal(20).size());
            try (var s = db.createStatement()) {
                s.execute("UPDATE satellite_retry SET retry_at=0");
            }
            assertEquals(18, store.pendingLocal(20).size());
        }
    }

    private static MapChunkSourceData terrainData(int x, int z, int biome) {
        float[] elevation = new float[MapChunkSourceData.VALUE_COUNT];
        elevation[0] = 10.5f;
        byte[] heights = MapChunkSourceEncoder.encodeHeights(elevation);
        byte[] textures = new byte[MapChunkSourceData.TEXTURES_BYTE_COUNT];
        return new MapChunkSourceData(x, z, heights, textures, 1000,
                MapChunkSourceEncoder.contentHash(heights, textures), biome, null);
    }

    private static byte[] png(int color) throws Exception {
        var image = new BufferedImage(64, 64, BufferedImage.TYPE_INT_ARGB);
        image.setRGB(0, 0, color);
        var bytes = new ByteArrayOutputStream();
        assertTrue(ImageIO.write(image, "png", bytes));
        return bytes.toByteArray();
    }
}
