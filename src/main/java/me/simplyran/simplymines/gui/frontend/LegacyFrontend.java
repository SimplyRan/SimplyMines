package me.simplyran.simplymines.gui.frontend;

import me.simplyran.simplymines.managers.GuiManager;
import me.simplyran.simplymines.objects.BasicMine;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

public final class LegacyFrontend implements MenuFrontend {

    private final GuiManager guis;

    public LegacyFrontend(@NotNull GuiManager guis) {
        this.guis = guis;
    }

    @Override
    public boolean accepts(@NotNull Player player) {
        return true;
    }

    @Override
    public void openMainMenu(@NotNull Player player) {
        guis.getMainMenuGUI().open(player);
    }

    @Override
    public void openMineEditor(@NotNull Player player, @NotNull BasicMine mine) {
        guis.getMineEditorGUI().open(player, mine.getName());
    }

    @Override
    public void openTeleport(@NotNull Player player) {
        guis.getMineTeleportGUI().open(player);
    }

    @Override
    public void openPlayerStats(@NotNull Player viewer, @NotNull Player target) {
        guis.getPlayerStatsGUI().open(viewer, target);
    }
}
