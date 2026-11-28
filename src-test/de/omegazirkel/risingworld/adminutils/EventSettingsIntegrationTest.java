package de.omegazirkel.risingworld.adminutils;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.concurrent.atomic.AtomicInteger;

import org.junit.Test;

import de.omegazirkel.risingworld.tools.bridge.AuditEvent;
import de.omegazirkel.risingworld.tools.bridge.EventBridge;
import de.omegazirkel.risingworld.tools.bridge.EventMessage;

public class EventSettingsIntegrationTest {
    @Test
    public void worldSettingControlsPublicationAndReload() throws Exception {
        Path directory = Files.createTempDirectory("oz-event-settings-");
        Path settingsFile = directory.resolve("settings.world.json");
        PluginSettings settings = PluginSettings.getInstance();
        AtomicInteger received = new AtomicInteger();
        try (AutoCloseable registration = EventBridge.register(event -> received.incrementAndGet())) {
            Files.writeString(settingsFile, "{}");
            settings.initSettings(settingsFile.toString());
            assertTrue(settings.eventLogs.publish("player.death", () -> event()));
            Files.writeString(settingsFile, "{\"eventLogs\":{\"player.death.enabled\":false}}");
            settings.initSettings(settingsFile.toString());
            assertFalse(settings.eventLogs.publish("player.death", () -> event()));
            assertEquals(1, received.get());
        }
    }

    private static AuditEvent event() {
        return new AuditEvent(null, null, EventMessage.literal("test"), Instant.now(),
                "player.death", "test", "default");
    }
}
