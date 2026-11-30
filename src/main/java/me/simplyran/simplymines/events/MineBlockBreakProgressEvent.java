package me.simplyran.simplymines.events;

import lombok.Getter;
import lombok.Setter;
import me.simplyran.simplymines.objects.BasicMine;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.event.Cancellable;
import org.bukkit.event.Event;
import org.bukkit.event.HandlerList;
import org.jetbrains.annotations.NotNull;

/**
 * Fired every tick while a block is being mined in a Custom Mining mine.
 * {@code tickProgress} is how much strength is removed this tick (the player's Mining Speed by default).
 * Cancel to skip this tick.
 */
public class MineBlockBreakProgressEvent extends Event implements Cancellable {

    private static final HandlerList HANDLERS = new HandlerList();

    @Getter private final Player player;
    @Getter private final BasicMine mine;
    @Getter private final Block block;
    /** Strength still left before this tick. */
    @Getter private final double remaining;
    @Getter private final double strength;
    @Getter @Setter private double tickProgress;
    @Getter @Setter private boolean cancelled;

    public MineBlockBreakProgressEvent(@NotNull Player player, @NotNull BasicMine mine, @NotNull Block block,
                                       double remaining, double strength, double tickProgress) {
        this.player = player;
        this.mine = mine;
        this.block = block;
        this.remaining = remaining;
        this.strength = strength;
        this.tickProgress = tickProgress;
    }

    @Override
    public @NotNull HandlerList getHandlers() {
        return HANDLERS;
    }

    public static HandlerList getHandlerList() {
        return HANDLERS;
    }
}
