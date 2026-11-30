package me.simplyran.simplymines.utils;

import org.bukkit.entity.Player;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;

/**
 * Lets a GUI ask the player to type something in chat and get it back
 * via callback, since inventory GUIs can't take free text input.
 * A prompt expires after {@link #TIMEOUT_MILLIS}, so a forgotten one doesn't swallow later chat.
 */
public final class ChatInputManager {

    private static final long TIMEOUT_MILLIS = 60_000;

    private record Pending(Consumer<String> callback, long expiresAt) {}

    private static final Map<UUID, Pending> PENDING = new ConcurrentHashMap<>();

    private ChatInputManager() {}

    public static void awaitInput(Player player, Consumer<String> callback) {
        PENDING.put(player.getUniqueId(), new Pending(callback, System.currentTimeMillis() + TIMEOUT_MILLIS));
    }

    public static boolean hasPending(Player player) {
        Pending pending = PENDING.get(player.getUniqueId());
        if (pending == null) return false;
        if (pending.expiresAt() < System.currentTimeMillis()) {
            PENDING.remove(player.getUniqueId(), pending);
            return false;
        }
        return true;
    }

    public static void handleInput(Player player, String message) {
        Pending pending = PENDING.remove(player.getUniqueId());
        if (pending != null) pending.callback().accept(message);
    }

    public static void cancel(Player player) {
        PENDING.remove(player.getUniqueId());
    }

    /** Drops every open prompt, e.g. on reload when the mines they edit are replaced. */
    public static void clear() {
        PENDING.clear();
    }
}
