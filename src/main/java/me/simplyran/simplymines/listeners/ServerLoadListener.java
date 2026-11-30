package me.simplyran.simplymines.listeners;

import me.simplyran.simplymines.SimplyMines;
import me.simplyran.simplymines.managers.MineManager;
import me.simplyran.simplymines.smelting.SmeltRegistry;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.server.ServerLoadEvent;
import org.bukkit.event.world.WorldLoadEvent;
import org.jetbrains.annotations.NotNull;

/**
 * Finishes loading once the server and other plugins are ready: rebuilds the smelting table and loads
 * mines whose world was created after SimplyMines enabled (Multiverse and similar world managers).
 */
public class ServerLoadListener implements Listener {

    private final SimplyMines plugin;
    private final MineManager mineManager;
    private boolean loadScheduled = false;

    public ServerLoadListener(@NotNull SimplyMines plugin, @NotNull MineManager mineManager) {
        this.plugin = plugin;
        this.mineManager = mineManager;
    }

    @EventHandler
    public void onServerLoad(ServerLoadEvent event) {
        SmeltRegistry.rebuild();
        scheduleMissingMinesLoad();
    }

    @EventHandler
    public void onWorldLoad(WorldLoadEvent event) {
        scheduleMissingMinesLoad();
    }

    /** Several worlds often load at once, so they share a single load on the next tick. */
    private void scheduleMissingMinesLoad() {
        if (loadScheduled || !plugin.isEnabled()) return;
        loadScheduled = true;
        plugin.getServer().getScheduler().runTask(plugin, () -> {
            loadScheduled = false;
            mineManager.loadMissingMines();
        });
    }
}
