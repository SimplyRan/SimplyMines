package me.simplyran.simplymines.events;

import lombok.Getter;
import lombok.Setter;
import me.simplyran.simplymines.objects.BasicMine;
import me.simplyran.simplymines.stats.MiningStats;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.event.Cancellable;
import org.bukkit.event.Event;
import org.bukkit.event.HandlerList;
import org.jetbrains.annotations.NotNull;

/**
 * Fired when a player starts mining a block in a Custom Mining mine. The stats can be changed
 * (they are used for the whole break) and so can the block's strength. Cancel to prevent mining.
 */
public class MineBlockBreakStartEvent extends Event implements Cancellable {

    private static final HandlerList HANDLERS = new HandlerList();

    @Getter private final Player player;
    @Getter private final BasicMine mine;
    @Getter private final Block block;
    @Getter private final String blockId;
    @Getter private final MiningStats stats;
    @Getter @Setter private double strength;
    @Getter @Setter private boolean cancelled;

    public MineBlockBreakStartEvent(@NotNull Player player, @NotNull BasicMine mine, @NotNull Block block,
                                    @NotNull String blockId, @NotNull MiningStats stats, double strength) {
        this.player = player;
        this.mine = mine;
        this.block = block;
        this.blockId = blockId;
        this.stats = stats;
        this.strength = strength;
    }

    @Override
    public @NotNull HandlerList getHandlers() {
        return HANDLERS;
    }

    public static HandlerList getHandlerList() {
        return HANDLERS;
    }
}
