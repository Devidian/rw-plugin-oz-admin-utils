package de.omegazirkel.risingworld.adminutils.render;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.StandardCopyOption;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.List;
import java.util.Optional;

import de.omegazirkel.risingworld.tools.bridge.MapDataBridge;
import de.omegazirkel.risingworld.tools.bridge.MapDataBridge.SatelliteVersion;
import javax.imageio.ImageIO;

/** Stores uploaded client world renders for the satellite layer. */
public final class SatelliteImageStore implements AutoCloseable {
    public static final int PAGE_SIZE = 100;
    private static final int MAX_IMAGE_BYTES = 8 * 1024 * 1024;
    private final Connection connection;
    private final Path root;

    public record Change(int x, int z, int res, long updatedAtMs, long revision) {}
    public record Changes(int schemaVersion, boolean full, long nextChange, boolean partial,
            Integer nextOffset, List<Change> chunks) {}
    private record StoredImage(int res, String hash, long capturedAt, long invalidatedAt) {}
    private record LocalSource(SatelliteVersion version, String hash) {}

    public SatelliteImageStore(Connection connection, Path pluginPath) throws SQLException {
        this.connection = connection;
        this.root = pluginPath.resolve("satellite").resolve("source");
        try (var statement = connection.createStatement()) {
            statement.execute("""
                    CREATE TABLE IF NOT EXISTS satellite_chunks_v1 (
                        chunk_x INTEGER NOT NULL, chunk_z INTEGER NOT NULL,
                        resolution INTEGER NOT NULL, updated_at_ms INTEGER NOT NULL,
                        revision INTEGER NOT NULL, content_hash TEXT,
                        captured_at_ms INTEGER, invalidated_at_ms INTEGER NOT NULL DEFAULT 0,
                        PRIMARY KEY (chunk_x, chunk_z)
                    )
                    """);
            statement.execute("CREATE INDEX IF NOT EXISTS idx_satellite_chunks_revision ON satellite_chunks_v1(revision)");
        }
        addColumnIfMissing("content_hash", "TEXT");
        addColumnIfMissing("captured_at_ms", "INTEGER");
        addColumnIfMissing("invalidated_at_ms", "INTEGER NOT NULL DEFAULT 0");
        addColumnIfMissing("local_acknowledged_revision", "INTEGER");
        try (var statement = connection.createStatement()) {
            statement.execute("""
                    CREATE TEMP TABLE IF NOT EXISTS satellite_retry(
                        revision INTEGER PRIMARY KEY, retry_at INTEGER NOT NULL)
                    """);
            statement.execute("""
                    CREATE INDEX IF NOT EXISTS idx_satellite_chunks_local_pending
                    ON satellite_chunks_v1(revision, chunk_x, chunk_z) WHERE local_acknowledged_revision IS NULL
                    """);
        }
    }

    private void addColumnIfMissing(String name, String definition) throws SQLException {
        try (var statement = connection.createStatement();
                var result = statement.executeQuery("PRAGMA table_info(satellite_chunks_v1)")) {
            while (result.next()) if (name.equals(result.getString("name"))) return;
        }
        try (var statement = connection.createStatement()) {
            statement.execute("ALTER TABLE satellite_chunks_v1 ADD COLUMN " + name + " " + definition);
        }
    }

    /** Called after a complete PNG has arrived from a client world render. */
    public synchronized boolean putImage(int x, int z, int res, byte[] png) throws IOException, SQLException {
        return putImage(x, z, res, png, System.currentTimeMillis());
    }

    synchronized boolean putImage(int x, int z, int res, byte[] png, long requestedAt) throws IOException, SQLException {
        validateResolution(res);
        if (png == null || png.length == 0 || png.length > MAX_IMAGE_BYTES) throw new IllegalArgumentException("Invalid image size");
        if (png.length < 24 || png[0] != (byte) 0x89 || png[1] != 'P' || png[2] != 'N' || png[3] != 'G') {
            throw new IllegalArgumentException("Only PNG images are supported");
        }
        var image = ImageIO.read(new ByteArrayInputStream(png));
        if (image == null || image.getWidth() != res || image.getHeight() != res) {
            throw new IllegalArgumentException("Image dimensions do not match resolution");
        }
        StoredImage current = storedImage(x, z);
        String hash = sha256(png);
        Path target = imagePath(x, z, res);
        if (current != null && current.res() == res && hash.equals(current.hash()) && Files.isRegularFile(target)) {
            try (var statement = connection.prepareStatement("""
                    UPDATE satellite_chunks_v1 SET captured_at_ms = ? WHERE chunk_x = ? AND chunk_z = ?
                    """)) {
                statement.setLong(1, requestedAt);
                statement.setInt(2, x);
                statement.setInt(3, z);
                statement.executeUpdate();
            }
            return false;
        }
        if (current != null && current.res() == res && !Files.isRegularFile(target)) {
            // Keep a missing tile eligible if the file is restored before the metadata update fails.
            invalidate(x, z, Math.max(requestedAt, current.capturedAt() + 1));
        }
        Files.createDirectories(target.getParent());
        Path temporary = Files.createTempFile(target.getParent(), "capture-", ".tmp");
        try {
            Files.write(temporary, png);
            try {
                Files.move(temporary, target, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
            } catch (AtomicMoveNotSupportedException ex) {
                Files.move(temporary, target, StandardCopyOption.REPLACE_EXISTING);
            }
        } finally {
            Files.deleteIfExists(temporary);
        }
        long revision;
        try (var statement = connection.createStatement();
                var result = statement.executeQuery("SELECT COALESCE(MAX(revision), 0) + 1 FROM satellite_chunks_v1")) {
            revision = result.next() ? result.getLong(1) : 1;
        }
        try (var statement = connection.prepareStatement("""
                INSERT INTO satellite_chunks_v1 (chunk_x, chunk_z, resolution, updated_at_ms, revision, content_hash, captured_at_ms)
                VALUES (?, ?, ?, ?, ?, ?, ?)
                ON CONFLICT(chunk_x, chunk_z) DO UPDATE SET
                  resolution=excluded.resolution, updated_at_ms=excluded.updated_at_ms,
                  revision=excluded.revision, content_hash=excluded.content_hash, captured_at_ms=excluded.captured_at_ms,
                  local_acknowledged_revision=NULL
                """)) {
            statement.setInt(1, x);
            statement.setInt(2, z);
            statement.setInt(3, res);
            statement.setLong(4, System.currentTimeMillis());
            statement.setLong(5, revision);
            statement.setString(6, hash);
            statement.setLong(7, requestedAt);
            statement.executeUpdate();
        }
        return true;
    }

    public synchronized Changes changes(Long lastChange, Integer limit, Integer offset) throws SQLException {
        int pageSize = limit == null ? PAGE_SIZE : limit;
        if (pageSize < 1 || pageSize > PAGE_SIZE) throw new IllegalArgumentException("Invalid limit");
        int pageOffset = offset == null ? 0 : offset;
        if (pageOffset < 0) throw new IllegalArgumentException("Invalid offset");
        long cursor = lastChange == null ? 0 : lastChange;
        List<Change> chunks = new ArrayList<>();
        try (var statement = connection.prepareStatement("""
                SELECT chunk_x, chunk_z, resolution, updated_at_ms, revision
                FROM satellite_chunks_v1 WHERE revision > ? ORDER BY revision, chunk_x, chunk_z
                LIMIT ? OFFSET ?
                """)) {
            statement.setLong(1, cursor);
            statement.setInt(2, pageSize + 1);
            statement.setInt(3, pageOffset);
            try (var result = statement.executeQuery()) {
                while (result.next()) chunks.add(new Change(result.getInt(1), result.getInt(2),
                        result.getInt(3), result.getLong(4), result.getLong(5)));
            }
        }
        boolean partial = chunks.size() > pageSize;
        List<Change> page = partial ? chunks.subList(0, pageSize) : chunks;
        long next = page.isEmpty() ? cursor : page.get(page.size() - 1).revision();
        return new Changes(1, lastChange == null, next, partial,
                partial ? pageOffset + pageSize : null, page);
    }

    public byte[] image(int x, int z, int res) throws IOException, SQLException {
        validateResolution(res);
        StoredImage stored = storedImage(x, z);
        if (stored == null || stored.res() != res) return null;
        Path image = imagePath(x, z, res);
        return Files.isRegularFile(image) && Files.size(image) <= MAX_IMAGE_BYTES ? Files.readAllBytes(image) : null;
    }

    public synchronized List<SatelliteVersion> pendingLocal(int limit) throws SQLException {
        if (limit < 1 || limit > MapDataBridge.MAX_BATCH_SIZE) throw new IllegalArgumentException("Invalid limit");
        try (var statement = connection.prepareStatement("""
                SELECT chunk_x, chunk_z, resolution, updated_at_ms, revision
                FROM satellite_chunks_v1 AS source WHERE local_acknowledged_revision IS NULL
                AND NOT EXISTS (SELECT 1 FROM satellite_retry AS retry
                    WHERE retry.revision=source.revision AND retry.retry_at > ?)
                ORDER BY revision, chunk_x, chunk_z LIMIT ?
                """)) {
            statement.setLong(1, System.currentTimeMillis());
            statement.setInt(2, limit);
            try (var rows = statement.executeQuery()) {
                List<SatelliteVersion> versions = new ArrayList<>();
                while (rows.next()) versions.add(readVersion(rows));
                return versions;
            }
        }
    }

    public Optional<SatelliteVersion> findLocal(int x, int z) throws SQLException {
        return Optional.ofNullable(localSource(x, z)).map(LocalSource::version);
    }

    private synchronized LocalSource localSource(int x, int z) throws SQLException {
        try (var statement = connection.prepareStatement("""
                SELECT chunk_x, chunk_z, resolution, updated_at_ms, revision, content_hash
                FROM satellite_chunks_v1 WHERE chunk_x = ? AND chunk_z = ?
                """)) {
            statement.setInt(1, x);
            statement.setInt(2, z);
            try (var rows = statement.executeQuery()) {
                return rows.next() ? new LocalSource(readVersion(rows), rows.getString("content_hash")) : null;
            }
        }
    }

    private static SatelliteVersion readVersion(ResultSet row) throws SQLException {
        return new SatelliteVersion(row.getInt(1), row.getInt(2), row.getInt(3), row.getLong(4), row.getLong(5));
    }

    // Connection-local cooldown only. A replacement has a new revision and is immediately eligible.
    private synchronized Optional<byte[]> unavailable(SatelliteVersion version) throws SQLException {
        long now = System.currentTimeMillis();
        try (var expire = connection.prepareStatement("DELETE FROM satellite_retry WHERE retry_at <= ?");
             var defer = connection.prepareStatement("INSERT OR REPLACE INTO satellite_retry VALUES(?,?)")) {
            expire.setLong(1, now);
            expire.executeUpdate();
            defer.setLong(1, version.revision());
            defer.setLong(2, now + 60_000L);
            defer.executeUpdate();
        }
        return Optional.empty();
    }

    public Optional<byte[]> readLocal(SatelliteVersion version) throws SQLException, IOException {
        validateResolution(version.resolution());
        int x = version.chunkX();
        int z = version.chunkZ();
        LocalSource source = localSource(x, z);
        if (source == null || !source.version().equals(version)) return Optional.empty();

        Path image = imagePath(x, z, version.resolution());
        if (!Files.isRegularFile(image) || Files.size(image) > MAX_IMAGE_BYTES) return unavailable(version);
        byte[] png;
        try (var input = Files.newInputStream(image)) {
            png = input.readNBytes(MAX_IMAGE_BYTES + 1);
        }
        // Capture writes may replace the file before committing metadata. Keep I/O outside the store lock.
        if (png.length == 0 || png.length > MAX_IMAGE_BYTES
                || source.hash() != null && !source.hash().equals(sha256(png))
                || !source.equals(localSource(x, z))) {
            return unavailable(version);
        }
        return Optional.of(png);
    }

    public synchronized boolean acknowledgeLocal(SatelliteVersion version) throws SQLException {
        try (var statement = connection.prepareStatement("""
                UPDATE satellite_chunks_v1 SET local_acknowledged_revision = revision
                WHERE chunk_x = ? AND chunk_z = ? AND resolution = ? AND updated_at_ms = ? AND revision = ?
                """)) {
            bindVersion(statement, version);
            return statement.executeUpdate() == 1;
        }
    }

    private static void bindVersion(PreparedStatement statement, SatelliteVersion version) throws SQLException {
        statement.setInt(1, version.chunkX());
        statement.setInt(2, version.chunkZ());
        statement.setInt(3, version.resolution());
        statement.setLong(4, version.updatedAtMs());
        statement.setLong(5, version.revision());
    }

    @Override public synchronized void close() throws SQLException {
        connection.close();
    }

    public boolean needsCapture(int x, int z, int res) throws SQLException {
        return needsCapture(x, z, res, 0, 0, 0);
    }

    synchronized boolean needsCapture(int x, int z, int res, long now, long refreshInterval, long terrainChangedAt)
            throws SQLException {
        validateResolution(res);
        StoredImage stored = storedImage(x, z);
        return stored == null || stored.res() != res || !Files.isRegularFile(imagePath(x, z, res))
                || stored.invalidatedAt() > stored.capturedAt() || terrainChangedAt > stored.capturedAt()
                || refreshInterval > 0 && now - stored.capturedAt() >= refreshInterval;
    }

    public synchronized void invalidate(int x, int z, long changedAt) throws SQLException {
        try (var statement = connection.prepareStatement("""
                UPDATE satellite_chunks_v1 SET invalidated_at_ms = MAX(invalidated_at_ms, ?)
                WHERE chunk_x = ? AND chunk_z = ?
                """)) {
            statement.setLong(1, changedAt);
            statement.setInt(2, x);
            statement.setInt(3, z);
            statement.executeUpdate();
        }
    }

    private synchronized StoredImage storedImage(int x, int z) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement("""
                SELECT resolution, content_hash, COALESCE(captured_at_ms, updated_at_ms), invalidated_at_ms
                FROM satellite_chunks_v1 WHERE chunk_x = ? AND chunk_z = ?
                """)) {
            statement.setInt(1, x);
            statement.setInt(2, z);
            try (ResultSet result = statement.executeQuery()) {
                return result.next() ? new StoredImage(
                        result.getInt(1), result.getString(2), result.getLong(3), result.getLong(4)) : null;
            }
        }
    }

    private static String sha256(byte[] data) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(data));
        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException("SHA-256 unavailable", ex);
        }
    }

    private Path imagePath(int x, int z, int res) {
        return root.resolve(Integer.toString(x)).resolve(Integer.toString(z)).resolve(res + ".png");
    }

    public static void validateResolution(int res) {
        if (res < 64 || res > 1024 || (res & (res - 1)) != 0) throw new IllegalArgumentException("Invalid resolution");
    }
}
