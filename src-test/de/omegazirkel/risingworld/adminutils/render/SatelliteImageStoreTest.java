package de.omegazirkel.risingworld.adminutils.render;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

import java.io.ByteArrayOutputStream;
import java.awt.image.BufferedImage;
import java.nio.file.Files;
import java.sql.DriverManager;
import java.sql.SQLException;
import javax.imageio.ImageIO;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

public class SatelliteImageStoreTest {
    @Rule public TemporaryFolder temporaryFolder = new TemporaryFolder();

    @Test
    public void exportsTheConfiguredResolutionAfterAnIncreaseAndDecrease() throws Exception {
        var path = temporaryFolder.newFolder("plugin").toPath();
        try (var connection = DriverManager.getConnection("jdbc:sqlite:" + temporaryFolder.newFile("satellite.db"))) {
            var store = new SatelliteImageStore(connection, path);
            assertTrue(store.changes(null, null, null).chunks().isEmpty());
            assertTrue(store.needsCapture(-2, 3, 64));
            assertNull(store.image(-2, 3, 64));
            byte[] low = image(64);
            byte[] high = image(256);
            assertTrue(store.putImage(-2, 3, 64, low));
            assertFalse(store.needsCapture(-2, 3, 64));
            assertTrue(store.needsCapture(-2, 3, 256));
            assertFalse(store.putImage(-2, 3, 64, image(64)));
            assertTrue(store.putImage(-2, 3, 256, high));
            assertTrue(store.needsCapture(-2, 3, 64));
            assertNull(store.image(-2, 3, 64));
            assertArrayEquals(high, store.image(-2, 3, 256));
            var initial = store.changes(null, 1, 0);
            assertEquals(1, initial.chunks().size());
            assertEquals(256, initial.chunks().get(0).res());
            assertTrue(store.changes(initial.nextChange(), 1, 0).chunks().isEmpty());
            assertTrue(store.putImage(-2, 3, 64, low));
            assertFalse(store.needsCapture(-2, 3, 64));
            assertNull(store.image(-2, 3, 256));
            assertArrayEquals(low, store.image(-2, 3, 64));
            assertEquals(64, store.changes(initial.nextChange(), 1, 0).chunks().get(0).res());
        }
    }

    @Test
    public void addsImageHashToAnExistingExperimentalTable() throws Exception {
        var path = temporaryFolder.newFolder("legacy-plugin").toPath();
        try (var connection = DriverManager.getConnection("jdbc:sqlite:" + temporaryFolder.newFile("legacy.db"))) {
            try (var statement = connection.createStatement()) {
                statement.execute("""
                        CREATE TABLE satellite_chunks_v1 (
                          chunk_x INTEGER NOT NULL, chunk_z INTEGER NOT NULL,
                          resolution INTEGER NOT NULL, updated_at_ms INTEGER NOT NULL,
                          revision INTEGER NOT NULL, PRIMARY KEY (chunk_x, chunk_z))
                        """);
            }
            var store = new SatelliteImageStore(connection, path);
            assertTrue(store.putImage(1, 2, 64, image(64)));
            assertFalse(store.putImage(1, 2, 64, image(64)));
        }
    }

    @Test
    public void refreshesSharedTileOnlyWhenNeededAndKeepsUnchangedExportRevision() throws Exception {
        var path = temporaryFolder.newFolder("shared-plugin").toPath();
        try (var connection = DriverManager.getConnection("jdbc:sqlite::memory:")) {
            var store = new SatelliteImageStore(connection, path);
            byte[] png = image(64);
            assertTrue(store.putImage(-400_000, 500_000, 64, png, 1_000));
            long revision = store.changes(null, null, null).nextChange();
            assertFalse(store.needsCapture(-400_000, 500_000, 64, 61_000, 0, 0));
            assertTrue(store.needsCapture(-400_000, 500_000, 64, 61_000, 60_000, 0));
            assertTrue(store.needsCapture(-400_000, 500_000, 64, 61_000, 0, 1_500));

            store.invalidate(-400_000, 500_000, 62_000);
            assertTrue(store.needsCapture(-400_000, 500_000, 64, 63_000, 0, 0));
            assertFalse(store.putImage(-400_000, 500_000, 64, png, 61_000));
            assertTrue(store.needsCapture(-400_000, 500_000, 64, 63_000, 0, 0));
            assertFalse(store.putImage(-400_000, 500_000, 64, png, 63_000));
            assertFalse(store.needsCapture(-400_000, 500_000, 64, 124_000, 0, 0));
            assertTrue(store.changes(revision, null, null).chunks().isEmpty());

            Files.delete(path.resolve("satellite/source/-400000/500000/64.png"));
            assertTrue(store.needsCapture(-400_000, 500_000, 64, 124_000, 0, 0));
        }
    }

    @Test
    public void retriesWhenRestoringTheMissingFileSucceedsButWritingItsMetadataFails() throws Exception {
        var path = temporaryFolder.newFolder("retry-plugin").toPath();
        try (var connection = DriverManager.getConnection("jdbc:sqlite::memory:");
                var statement = connection.createStatement()) {
            var store = new SatelliteImageStore(connection, path);
            byte[] png = image(64);
            store.putImage(1, -2, 64, png, 1_000);
            Files.delete(path.resolve("satellite/source/1/-2/64.png"));
            statement.execute("""
                    CREATE TRIGGER reject_update BEFORE INSERT ON satellite_chunks_v1
                    BEGIN SELECT RAISE(FAIL, 'test metadata failure'); END
                    """);
            try {
                store.putImage(1, -2, 64, png, 2_000);
                fail("Expected the metadata write to fail");
            } catch (SQLException expected) {
                assertTrue(expected.getMessage().contains("test metadata failure"));
            }
            assertTrue(store.needsCapture(1, -2, 64));
            statement.execute("DROP TRIGGER reject_update");
            store.putImage(1, -2, 64, png, 3_000);
            assertFalse(store.needsCapture(1, -2, 64));
        }
    }

    private static byte[] image(int size) throws Exception {
        var output = new ByteArrayOutputStream();
        ImageIO.write(new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB), "png", output);
        return output.toByteArray();
    }
}
