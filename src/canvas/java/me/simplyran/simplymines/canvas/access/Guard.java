package me.simplyran.simplymines.canvas.access;

import me.simplyran.simplymines.canvas.CanvasText;
import me.simplyran.simplymines.utils.MessageUtils;
import org.bukkit.entity.Player;

import java.util.function.Predicate;

public final class Guard {

    private Guard() {
    }

    public static boolean can(Player player, String permission) {
        return player.isOnline() && player.hasPermission(permission);
    }

    public static Runnable require(Player player, String permission, Runnable action) {
        return require(player, viewer -> viewer.hasPermission(permission), action);
    }

    public static Runnable require(Player player, Predicate<Player> check, Runnable action) {
        return () -> {
            if (!player.isOnline()) return;
            if (!check.test(player)) {
                player.sendMessage(MessageUtils.format(player, CanvasText.NO_PERMISSION));
                return;
            }
            action.run();
        };
    }
}
