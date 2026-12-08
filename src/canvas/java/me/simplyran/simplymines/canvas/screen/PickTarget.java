package me.simplyran.simplymines.canvas.screen;

import me.simplyran.simplymines.blocks.BlockEntry;
import net.kyori.adventure.text.Component;
import org.bukkit.entity.Player;

public interface PickTarget {

    Component title(Player viewer);

    boolean available(Player viewer);

    boolean contains(String blockId);

    void pick(Player viewer, BlockEntry entry);

    void back(Player viewer);

    default Runnable existing(Player viewer, String blockId) {
        return null;
    }
}
