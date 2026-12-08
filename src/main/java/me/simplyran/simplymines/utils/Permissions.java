package me.simplyran.simplymines.utils;

import org.bukkit.permissions.Permissible;

import java.util.Locale;

public final class Permissions {

    public static final String USE_AUTO_PICKUP = "sm.use.autopickup";
    public static final String USE_AUTO_SMELT = "sm.use.autosmelt";

    public static final String SEE_ACTIONBAR = "sm.use.actionbar";

    public static final String ADMIN = "simplymines.admin";
    public static final String RESET = "simplymines.reset";
    public static final String ENABLE = "simplymines.enable";
    public static final String DISABLE = "simplymines.disable";
    public static final String TELEPORT = "simplymines.teleport";
    public static final String STATS = "simplymines.stats";
    public static final String STATS_OTHERS = "simplymines.stats.others";
    public static final String GUI = "simplymines.gui";

    private Permissions() {}

    public static String teleport(String mineName) {
        return TELEPORT + "." + mineName;
    }

    public static boolean canTeleport(Permissible permissible, String mineName) {
        return permissible.hasPermission(teleport(mineName))
                || permissible.hasPermission(teleport(mineName.toLowerCase(Locale.ROOT)));
    }
}
