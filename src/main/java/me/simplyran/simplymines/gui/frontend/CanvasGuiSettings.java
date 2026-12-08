package me.simplyran.simplymines.gui.frontend;

import lombok.Getter;
import me.simplyran.simplymines.factories.ConfigFactory;
import me.simplyran.simplymines.managers.ConfigManager;
import me.simplyran.simplymines.objects.ConfigData;
import org.jetbrains.annotations.NotNull;

import java.util.Locale;

public final class CanvasGuiSettings {

    private static final String PATH = "canvas-gui.";

    private final ConfigData<?> enabledConfig = ConfigFactory.newConfigData(PATH + "enabled", true);
    private final ConfigData<?> requireLoadedPackConfig = ConfigFactory.newConfigData(PATH + "require-loaded-pack", true);
    private final ConfigData<?> themeConfig = ConfigFactory.newConfigData(PATH + "theme", "dark");
    private final ConfigData<?> refreshTicksConfig = ConfigFactory.newConfigData(PATH + "refresh-ticks", 20);
    private final ConfigData<?> focusShaderConfig = ConfigFactory.newConfigData(PATH + "pack.focus-shader", true);
    private final ConfigData<?> previewEnabledConfig = ConfigFactory.newConfigData(PATH + "preview.enabled", true);
    private final ConfigData<?> previewResolutionConfig = ConfigFactory.newConfigData(PATH + "preview.resolution", 12);
    private final ConfigData<?> previewHeightConfig = ConfigFactory.newConfigData(PATH + "preview.max-height", 10);
    private final ConfigData<?> previewRotateConfig = ConfigFactory.newConfigData(PATH + "preview.auto-rotate-seconds", 4);
    private final ConfigData<?> iconSpritesConfig = ConfigFactory.newConfigData(PATH + "icons.block-sprites", true);
    private final ConfigData<?> pageSizeConfig = ConfigFactory.newConfigData(PATH + "icons.rows-per-page", 7);

    @Getter private boolean enabled;
    @Getter private boolean requireLoadedPack;
    @Getter private boolean darkTheme;
    @Getter private int refreshTicks;
    @Getter private boolean focusShader;
    @Getter private boolean previewEnabled;
    @Getter private int previewResolution;
    @Getter private int previewHeight;
    @Getter private int previewRotateSeconds;
    @Getter private boolean iconSprites;
    @Getter private int rowsPerPage;

    public CanvasGuiSettings(@NotNull ConfigManager configManager) {
        for (ConfigData<?> data : new ConfigData<?>[]{enabledConfig, requireLoadedPackConfig, themeConfig, refreshTicksConfig,
                focusShaderConfig, previewEnabledConfig, previewResolutionConfig, previewHeightConfig, previewRotateConfig, iconSpritesConfig, pageSizeConfig}) {
            configManager.register(data);
        }
        read();
    }

    public void read() {
        enabled = bool(enabledConfig, true);
        requireLoadedPack = bool(requireLoadedPackConfig, true);
        darkTheme = !"light".equals(String.valueOf(themeConfig.getValue()).toLowerCase(Locale.ROOT));
        refreshTicks = clamp(integer(refreshTicksConfig, 20), 0, 1200);
        focusShader = bool(focusShaderConfig, true);
        previewEnabled = bool(previewEnabledConfig, true);
        previewResolution = clamp(integer(previewResolutionConfig, 12), 4, 16);
        previewHeight = clamp(integer(previewHeightConfig, 10), 2, 14);
        previewRotateSeconds = clamp(integer(previewRotateConfig, 4), 0, 3600);
        iconSprites = bool(iconSpritesConfig, true);
        rowsPerPage = clamp(integer(pageSizeConfig, 7), 3, 12);
    }

    private static boolean bool(ConfigData<?> data, boolean fallback) {
        return data.getValue() instanceof Boolean value ? value : fallback;
    }

    private static int integer(ConfigData<?> data, int fallback) {
        return data.getValue() instanceof Number number ? number.intValue() : fallback;
    }

    private static int clamp(int value, int min, int max) {
        return Math.max(min, Math.min(max, value));
    }
}
