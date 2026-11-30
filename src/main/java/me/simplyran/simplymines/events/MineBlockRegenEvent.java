package me.simplyran.simplymines.events;

import lombok.Getter;
import lombok.Setter;
import me.simplyran.simplymines.objects.BasicMine;
import org.bukkit.Location;
import org.bukkit.event.Cancellable;
import org.bukkit.event.Event;
import org.bukkit.event.HandlerList;
import org.jetbrains.annotations.NotNull;

/**
 * Fired when a mined block is about to be scheduled for regeneration.
 * Change {@link #setResultBlock} to bring back a different block, or cancel to not regenerate it.
 */
public class MineBlockRegenEvent extends Event implements Cancellable {

    private static final HandlerList HANDLERS = new HandlerList();

    @Getter private final BasicMine mine;
    @Getter private final Location location;
    @Getter @Setter private String resultBlock;
    @Getter @Setter private String tempBlock;
    @Getter @Setter private int seconds;
    @Getter @Setter private boolean cancelled;

    public MineBlockRegenEvent(@NotNull BasicMine mine, @NotNull Location location,
                               @NotNull String resultBlock, @NotNull String tempBlock, int seconds) {
        this.mine = mine;
        this.location = location;
        this.resultBlock = resultBlock;
        this.tempBlock = tempBlock;
        this.seconds = seconds;
    }

    @Override
    public @NotNull HandlerList getHandlers() {
        return HANDLERS;
    }

    public static HandlerList getHandlerList() {
        return HANDLERS;
    }
}
