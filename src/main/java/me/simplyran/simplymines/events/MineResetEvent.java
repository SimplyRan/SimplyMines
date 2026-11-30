package me.simplyran.simplymines.events;

import lombok.Getter;
import me.simplyran.simplymines.objects.BasicMine;
import org.bukkit.event.Event;
import org.bukkit.event.HandlerList;
import org.jetbrains.annotations.NotNull;

/** Fired once a mine's reset has been queued (blocks are placed over the next ticks). */
public class MineResetEvent extends Event {

    private static final HandlerList HANDLERS = new HandlerList();

    @Getter private final BasicMine mine;
    @Getter private final boolean forced;

    public MineResetEvent(@NotNull BasicMine mine, boolean forced) {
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
