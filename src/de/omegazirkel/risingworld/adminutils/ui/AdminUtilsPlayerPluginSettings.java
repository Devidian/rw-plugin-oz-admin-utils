package de.omegazirkel.risingworld.adminutils.ui;

import de.omegazirkel.risingworld.AdminUtils;
import de.omegazirkel.risingworld.tools.I18n;
import de.omegazirkel.risingworld.tools.ui.BasePlayerPluginSettingsPanel;
import de.omegazirkel.risingworld.tools.ui.OZUIElement;
import de.omegazirkel.risingworld.tools.ui.InventoryOverlayPanel;
import de.omegazirkel.risingworld.tools.ui.PlayerPluginSettings;
import de.omegazirkel.risingworld.tools.ui.PluginShortcutVisibility;
import net.risingworld.api.objects.Player;

public class AdminUtilsPlayerPluginSettings extends PlayerPluginSettings {
    public static final String NEW_PLAYER_INFO_VISIBLE_KEY = "oz.adminutils.newPlayerInfo.visible";
    public static final String RELEASE_MOUNT_ON_OWN_PROPERTY_KEY = "oz.adminutils.mount.releaseOnOwnProperty";
    public static final String RENDER_WORLD_KEY = "oz.adminutils.renderWorld";

    public AdminUtilsPlayerPluginSettings(String pluginVersion) {
        this.pluginLabel = AdminUtils.name;
        this.pluginVersion = pluginVersion;
    }

    private I18n t() {
        return I18n.getInstance(AdminUtils.name);
    }

    @Override
    public BasePlayerPluginSettingsPanel createPlayerPluginSettingsUIElement(Player uiPlayer) {
        return new BasePlayerPluginSettingsPanel(uiPlayer, pluginLabel) {

            @Override
            protected void redrawContent() {
                flexWrapper.removeAllChilds();
                flexWrapper.addChild(booleanSetting(uiPlayer, shortcutKey(), "tc.label.adminutils.shortcut", false));
                flexWrapper.addChild(booleanSetting(uiPlayer, NEW_PLAYER_INFO_VISIBLE_KEY,
                        "tc.label.new.player.info.visible"));
                flexWrapper.addChild(booleanSetting(uiPlayer, RELEASE_MOUNT_ON_OWN_PROPERTY_KEY,
                        "tc.label.release.mount.on.own.property", false));
                flexWrapper.addChild(booleanSetting(uiPlayer, RENDER_WORLD_KEY,
                        "tc.label.adminutils.renderworld", false));
            }

            protected OZUIElement booleanSetting(Player uiPlayer, String key, String labelKey) {
                return booleanSetting(uiPlayer, key, labelKey, true);
            }

			protected OZUIElement booleanSetting(Player uiPlayer, String key, String labelKey, boolean defaultValue) {
                OZUIElement element = defaultSettingsContainer();
                element.addChild(defaultSettingsLabel(t().get(labelKey, uiPlayer)));
                boolean visible = AdminUtils.ps == null
                        ? defaultValue
                        : AdminUtils.ps.getBoolean(uiPlayer.getDbID(), key).orElse(defaultValue);
                element.addChild(switchButtons(uiPlayer, visible, event -> {
                    if (AdminUtils.ps != null) {
                        AdminUtils.ps.setBoolean(uiPlayer.getDbID(), key, !visible);
                        if (shortcutKey().equals(key)) InventoryOverlayPanel.refreshAllVisible();
                    }
                    redrawContent();
                }));
				return element;
			}

        };
    }

    public static boolean shortcutVisible(Player player) {
        return player != null && AdminUtils.ps != null
                && AdminUtils.ps.getBoolean(player.getDbID(), shortcutKey()).orElse(false);
    }

    public static boolean newPlayerInfoVisible(Player player) {
        return AdminUtils.ps == null
                || AdminUtils.ps.getBoolean(player.getDbID(), NEW_PLAYER_INFO_VISIBLE_KEY).orElse(true);
    }

    public static void setNewPlayerInfoVisible(Player player, boolean visible) {
        if (AdminUtils.ps != null) {
            AdminUtils.ps.setBoolean(player.getDbID(), NEW_PLAYER_INFO_VISIBLE_KEY, visible);
        }
    }

    public static boolean releasesMountOnOwnProperty(Player player) {
        return AdminUtils.ps != null
                && AdminUtils.ps.getBoolean(player.getDbID(), RELEASE_MOUNT_ON_OWN_PROPERTY_KEY).orElse(false);
    }

    public static boolean renderWorldEnabled(Player player) {
        return AdminUtils.ps != null && player != null
                && AdminUtils.ps.getBoolean(player.getDbID(), RENDER_WORLD_KEY).orElse(false);
    }

    private static String shortcutKey() {
        return PluginShortcutVisibility.playerSettingKey(AdminUtils.name);
    }

}
