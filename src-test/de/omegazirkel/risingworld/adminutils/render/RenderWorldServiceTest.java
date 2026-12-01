package de.omegazirkel.risingworld.adminutils.render;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.sql.DriverManager;

import org.junit.Test;

public class RenderWorldServiceTest {
    @Test
    public void refreshesAStandingPlayersTileEvenWithoutATerrainChange() throws Exception {
        try (var connection = DriverManager.getConnection("jdbc:sqlite::memory:");
                var statement = connection.createStatement()) {
            statement.execute("CREATE TABLE map_chunks_v1 (chunk_x INTEGER, chunk_z INTEGER, updated_at_ms INTEGER)");
            var captures = new RenderWorldService(connection);

            assertTrue(captures.shouldCapture(1, 97, 27, 1_000));
            captures.recordRender(1, 97, 27, 1_000);
            assertFalse(captures.shouldCapture(1, 97, 27, 60_999));
            assertTrue(captures.shouldCapture(1, 97, 27, 61_000));
        }
    }

    @Test
    public void givesPriorityToATerrainChangeAfterTheRequestStarted() throws Exception {
        try (var connection = DriverManager.getConnection("jdbc:sqlite::memory:");
                var statement = connection.createStatement()) {
            statement.execute("CREATE TABLE map_chunks_v1 (chunk_x INTEGER, chunk_z INTEGER, updated_at_ms INTEGER)");
            var captures = new RenderWorldService(connection);

            statement.execute("INSERT INTO map_chunks_v1 VALUES (97, 27, 1500)");
            captures.recordRender(1, 97, 27, 1_000);
            assertTrue(captures.shouldCapture(1, 97, 27, 2_000));
            captures.recordRender(1, 97, 27, 2_000);
            assertFalse(captures.shouldCapture(1, 97, 27, 3_000));
        }
    }
}
