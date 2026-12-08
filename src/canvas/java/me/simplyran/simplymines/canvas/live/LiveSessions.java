package me.simplyran.simplymines.canvas.live;

import me.chubbyduck.canvas.session.Session;
import org.bukkit.Bukkit;
import org.bukkit.plugin.Plugin;
import org.bukkit.scheduler.BukkitTask;

import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;

public final class LiveSessions {

    private final Plugin plugin;
    private final Map<LiveScreen, Session> sessions = new IdentityHashMap<>();
    private BukkitTask task;

    public LiveSessions(Plugin plugin) {
        this.plugin = plugin;
    }

    public void track(LiveScreen screen, Session session) {
        sessions.put(screen, session);
    }

    public void untrack(LiveScreen screen) {
        sessions.remove(screen);
    }

    public void start(int periodTicks) {
        cancel();
        if (periodTicks > 0) task = Bukkit.getScheduler().runTaskTimer(plugin, this::tick, periodTicks, periodTicks);
    }

    public void stop() {
        cancel();
        List<Session> open = new ArrayList<>(sessions.values());
        sessions.clear();
        open.forEach(Session::close);
    }

    private void cancel() {
        if (task != null) {
            task.cancel();
            task = null;
        }
    }

    private void tick() {
        if (sessions.isEmpty()) return;
        sessions.values().removeIf(session -> !session.isOpen());
        for (LiveScreen screen : List.copyOf(sessions.keySet())) {
            screen.pulse();
        }
    }
}
