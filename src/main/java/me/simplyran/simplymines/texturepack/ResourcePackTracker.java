package me.simplyran.simplymines.texturepack;

import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerResourcePackStatusEvent;
import org.bukkit.event.player.PlayerResourcePackStatusEvent.Status;
import org.bukkit.plugin.Plugin;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.net.SocketAddress;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public final class ResourcePackTracker implements Listener, PackStatusSniffer.Sink {

    private static final Set<Status> FAILED = Set.of(Status.DECLINED, Status.FAILED_DOWNLOAD, Status.INVALID_URL, Status.FAILED_RELOAD);
    private static final Set<Status> REPORTED = Set.of(Status.FAILED_DOWNLOAD, Status.INVALID_URL, Status.FAILED_RELOAD);

    private final Plugin plugin;
    private final PackStatusSniffer sniffer;
    private final Map<UUID, Map<UUID, Status>> byPlayer = new ConcurrentHashMap<>();
    private final Map<SocketAddress, Map<UUID, Status>> byConnection = new ConcurrentHashMap<>();
    private final Map<SocketAddress, Status> pendingReports = new ConcurrentHashMap<>();

    public ResourcePackTracker(@NotNull Plugin plugin) {
        this.plugin = plugin;
        this.sniffer = new PackStatusSniffer(this, plugin.getLogger());
    }

    public void start() {
        Bukkit.getPluginManager().registerEvents(this, plugin);
        sniffer.install();
    }

    public void stop() {
        sniffer.uninstall();
    }

    public boolean refusedPack(@NotNull Player player) {
        return failed(byPlayer.get(player.getUniqueId())) || failed(connectionOf(player));
    }

    private static boolean failed(@Nullable Map<UUID, Status> statuses) {
        return statuses != null && statuses.values().stream().anyMatch(FAILED::contains);
    }

    @Nullable
    private Map<UUID, Status> connectionOf(Player player) {
        SocketAddress address = player.getAddress();
        return address == null ? null : byConnection.get(address);
    }

    @Override
    public void status(@NotNull SocketAddress address, @NotNull UUID pack, @NotNull Status status) {
        record(byConnection.computeIfAbsent(address, key -> new ConcurrentHashMap<>()), pack, status);
        if (!REPORTED.contains(status)) return;
        pendingReports.put(address, status);
        if (plugin.isEnabled()) Bukkit.getScheduler().runTask(plugin, () -> reportOnline(address));
    }

    @Override
    public void closed(@NotNull SocketAddress address) {
        byConnection.remove(address);
        pendingReports.remove(address);
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onStatus(PlayerResourcePackStatusEvent event) {
        record(byPlayer.computeIfAbsent(event.getPlayer().getUniqueId(), id -> new ConcurrentHashMap<>()), event.getID(), event.getStatus());
        SocketAddress address = event.getPlayer().getAddress();
        if (REPORTED.contains(event.getStatus()) && address != null && !pendingReports.containsKey(address)) {
            report(event.getPlayer(), event.getStatus());
        }
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onJoin(PlayerJoinEvent event) {
        SocketAddress address = event.getPlayer().getAddress();
        if (address != null) reportOnline(address);
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        byPlayer.remove(event.getPlayer().getUniqueId());
        SocketAddress address = event.getPlayer().getAddress();
        if (address != null) closed(address);
    }

    private static void record(Map<UUID, Status> statuses, UUID pack, Status status) {
        if (status == Status.DISCARDED) statuses.remove(pack);
        else statuses.put(pack, status);
    }

    private void reportOnline(SocketAddress address) {
        for (Player player : Bukkit.getOnlinePlayers()) {
            if (!address.equals(player.getAddress())) continue;
            Status status = pendingReports.remove(address);
            if (status != null) report(player, status);
            return;
        }
    }

    private void report(Player player, Status status) {
        String hint = Bukkit.getPluginManager().isPluginEnabled("CraftEngine")
                ? " CraftEngine hosts the pack itself: check resource-pack.self-host (ip, port, url) in plugins/CraftEngine/config.yml, then /ce reload all."
                : " Check the resource pack hosting of your texture plugin.";
        plugin.getLogger().warning(player.getName() + " could not download the resource pack (" + status + "), so they get the classic menus." + hint);
    }
}
