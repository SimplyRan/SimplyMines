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
 * Fired when a Custom Mining break finishes, right before the block is broken as a normal break
 * (so a {@link org.bukkit.event.block.BlockBreakEvent} still follows). Cancel to stop the break.
 */
public class MineBlockBreakCompleteEvent extends Event implements Cancellable {

    private static final HandlerList HANDLERS = new HandlerList();

    @Getter private final Player player;
    @Getter private final BasicMine mine;
    @Getter private final Block block;
    @Getter @Setter private boolean cancelled;

    public MineBlockBreakCompleteEvent(@NotNull Player player, @NotNull BasicMine mine, @NotNull Block block) {
        this.player = player;
        this.mine = mine;
        this.block = block;
    }

    @Override
    public @NotNull HandlerList getHandlers() {
        return HANDLERS;
    }

    public static HandlerList getHandlerList() {
        return HANDLERS;
    }
}
