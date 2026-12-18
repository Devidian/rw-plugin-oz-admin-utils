package de.omegazirkel.risingworld.adminutils.render;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

/** Reads terrain changes and removes legacy per-player render history on erasure. */
public final class RenderWorldService {
    private static final String CREATE_TABLE = """
            CREATE TABLE IF NOT EXISTS render_world_v1 (
                player_id INTEGER NOT NULL,
                chunk_x INTEGER NOT NULL,
                chunk_z INTEGER NOT NULL,
                rendered_at_ms INTEGER NOT NULL,
                PRIMARY KEY (player_id, chunk_x, chunk_z)
            );
            """;
    private final Connection connection;

    public RenderWorldService(Connection connection) throws SQLException {
        this.connection = connection;
        try (var statement = connection.createStatement()) {
            statement.execute(CREATE_TABLE);
        }
    }

    public void erasePlayer(int playerDbId) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(
                "DELETE FROM render_world_v1 WHERE player_id = ?")) {
            statement.setInt(1, playerDbId);
            statement.executeUpdate();
        }
    }

    public long terrainChangedAt(int chunkX, int chunkZ) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(
                "SELECT updated_at_ms FROM map_chunks_v1 WHERE chunk_x = ? AND chunk_z = ?")) {
            statement.setInt(1, chunkX);
            statement.setInt(2, chunkZ);
            try (ResultSet result = statement.executeQuery()) {
                return result.next() ? result.getLong(1) : 0L;
            }
        }
    }
}
