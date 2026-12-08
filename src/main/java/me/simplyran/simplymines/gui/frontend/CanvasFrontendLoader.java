package me.simplyran.simplymines.gui.frontend;

import org.bukkit.Bukkit;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ServiceConfigurationError;
import java.util.ServiceLoader;
import java.util.logging.Level;
import java.util.logging.Logger;

final class CanvasFrontendLoader {

    private static final int CANVAS_JAVA = 25;
    private static final int[] CANVAS_MINECRAFT = {26, 3};

    private CanvasFrontendLoader() {
    }

    @Nullable
    static MenuFrontend load(@NotNull FrontendContext context) {
        Logger logger = context.services().plugin().getLogger();
        String skipped = skipReason(context);
        if (skipped != null) {
            logger.info("Canvas GUI off (" + skipped + "): using the classic menus.");
            return null;
        }

        ClassLoader classLoader = CanvasFrontendLoader.class.getClassLoader();
        try {
            for (MenuFrontendFactory factory : ServiceLoader.load(MenuFrontendFactory.class, classLoader)) {
                MenuFrontend frontend = factory.create(context);
                if (frontend != null) {
                    logger.info("Canvas GUI enabled.");
                    return frontend;
                }
            }
        } catch (ServiceConfigurationError | LinkageError | RuntimeException e) {
            logger.log(Level.WARNING, "Could not start the Canvas GUI, using the classic menus.", e);
        }
        return null;
    }

    @Nullable
    private static String skipReason(@NotNull FrontendContext context) {
        if (!context.settings().isEnabled()) return "canvas-gui.enabled is false";
        if (Runtime.version().feature() < CANVAS_JAVA) return "needs Java " + CANVAS_JAVA + "+, running " + Runtime.version().feature();
        String minecraft = Bukkit.getMinecraftVersion();
        if (!atLeast(minecraft, CANVAS_MINECRAFT)) return "needs Minecraft 26.3+, running " + minecraft;
        if (!context.packs().hasTarget()) return "no ItemsAdder, Nexo or CraftEngine enabled";
        return null;
    }

    static boolean atLeast(@NotNull String version, int @NotNull [] minimum) {
        String[] parts = version.split("[.-]");
        for (int i = 0; i < minimum.length; i++) {
            int part = i < parts.length ? parseOrZero(parts[i]) : 0;
            if (part != minimum[i]) return part > minimum[i];
        }
        return true;
    }

    private static int parseOrZero(String value) {
        try {
            return Integer.parseInt(value);
        } catch (NumberFormatException e) {
            return 0;
        }
    }
}
