package de.omegazirkel.risingworld.adminutils.render;

import static org.junit.Assert.assertEquals;

import java.sql.DriverManager;

import org.junit.Test;

public class RenderWorldServiceTest {
    @Test
    public void readsTerrainChangesAndCanEraseLegacyPlayerCaptures() throws Exception {
        try (var connection = DriverManager.getConnection("jdbc:sqlite::memory:");
                var statement = connection.createStatement()) {
            statement.execute("CREATE TABLE map_chunks_v1 (chunk_x INTEGER, chunk_z INTEGER, updated_at_ms INTEGER)");
            var captures = new RenderWorldService(connection);
            assertEquals(0, captures.terrainChangedAt(97, 27));
            statement.execute("INSERT INTO map_chunks_v1 VALUES (97, 27, 1500)");
            assertEquals(1_500, captures.terrainChangedAt(97, 27));

            statement.execute("INSERT INTO render_world_v1 VALUES (1, 97, 27, 1000), (2, 97, 27, 1000)");
            captures.erasePlayer(1);
            try (var remaining = statement.executeQuery("SELECT SUM(player_id) FROM render_world_v1")) {
                assertEquals(2, remaining.getInt(1));
            }
        }
    }
}
