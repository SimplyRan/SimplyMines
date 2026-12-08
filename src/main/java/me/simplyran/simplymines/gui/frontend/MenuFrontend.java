package me.simplyran.simplymines.gui.frontend;

import me.simplyran.simplymines.objects.BasicMine;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

public interface MenuFrontend {

    boolean accepts(@NotNull Player player);

    void openMainMenu(@NotNull Player player);

    void openMineEditor(@NotNull Player player, @NotNull BasicMine mine);

    void openTeleport(@NotNull Player player);

    void openPlayerStats(@NotNull Player viewer, @NotNull Player target);

    default void reload() {
    }

    default void shutdown() {
    }
}
