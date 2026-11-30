package me.simplyran.simplymines.events;

import lombok.Getter;
import lombok.Setter;
import me.simplyran.simplymines.objects.BasicMine;
import org.bukkit.event.Cancellable;
import org.bukkit.event.Event;
import org.bukkit.event.HandlerList;
import org.jetbrains.annotations.NotNull;

/** Fired right before a mine starts refilling. Cancel it to skip this reset. */
public class MinePreResetEvent extends Event implements Cancellable {

    private static final HandlerList HANDLERS = new HandlerList();

    @Getter private final BasicMine mine;
    /** True for /sm reset and other forced resets. */
    @Getter private final boolean forced;
    @Getter @Setter private boolean cancelled;

    public MinePreResetEvent(@NotNull BasicMine mine, boolean forced) {
        this.mine = mine;
        this.forced = forced;
    }

    @Override
    public @NotNull HandlerList getHandlers() {
        return HANDLERS;
    }

    public static HandlerList getHandlerList() {
        return HANDLERS;
    }
}
