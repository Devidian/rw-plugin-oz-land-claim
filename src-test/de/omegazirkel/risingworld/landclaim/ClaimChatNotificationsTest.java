package de.omegazirkel.risingworld.landclaim;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import de.omegazirkel.risingworld.tools.settings.AdminSettingsType;
import de.omegazirkel.risingworld.tools.settings.JsonSettingsFile;
import net.risingworld.api.Plugin;

public class ClaimChatNotificationsTest {
    @Rule
    public TemporaryFolder folder = new TemporaryFolder();

    @Test
    public void publicChatAudienceUsesAdministratorStatus() {
        assertTrue(ClaimChatNotifications.ON.includes(false));
        assertTrue(ClaimChatNotifications.ON.includes(true));
        assertFalse(ClaimChatNotifications.ADMINS.includes(false));
        assertTrue(ClaimChatNotifications.ADMINS.includes(true));
        assertFalse(ClaimChatNotifications.OFF.includes(false));
        assertFalse(ClaimChatNotifications.OFF.includes(true));
    }

    @Test
    public void settingsLoadDefaultsAndExposeTheSelectedAudience() throws Exception {
        String pluginPath = folder.getRoot().getPath();
        Path file = JsonSettingsFile.worldSettingsFile(pluginPath);
        PluginSettings settings = PluginSettings.getInstance(new Plugin() {
            @Override
            public String getPath() {
                return pluginPath;
            }

            @Override
            public String getName() {
                return "OZLandClaim";
            }

            @Override
            public void onEnable() { }

            @Override
            public void onDisable() { }
        });
        try {
            Files.writeString(file, "{}");
            settings.initSettings(file.toString());
            assertEquals(ClaimChatNotifications.ON, settings.claimChatNotifications);

            Files.writeString(file, "{\"claimChatNotifications\":\" admins \"}");
            settings.initSettings(file.toString());
            assertEquals(ClaimChatNotifications.ADMINS, settings.claimChatNotifications);
            var entry = settings.adminSettingsEntries().stream()
                    .filter(candidate -> candidate.getKey().equals("claimChatNotifications"))
                    .findFirst().orElseThrow();
            assertEquals(AdminSettingsType.SELECT, entry.getType());
            assertEquals("ADMINS", entry.getValue());
            assertEquals("ON", entry.getDefaultValue());
            assertEquals(List.of("ON", "ADMINS", "OFF"), entry.getOptions());

            assertTrue(entry.write("OFF"));
            assertEquals(ClaimChatNotifications.OFF, settings.claimChatNotifications);
            settings.initSettings();
            assertEquals(ClaimChatNotifications.OFF, settings.claimChatNotifications);

            Files.writeString(file, "{\"claimChatNotifications\":\"unknown\"}");
            settings.initSettings(file.toString());
            assertEquals(ClaimChatNotifications.ON, settings.claimChatNotifications);
        } finally {
            PluginSettings.getInstance(null);
            Files.writeString(file, "{}");
            settings.initSettings(file.toString());
        }
    }
}
