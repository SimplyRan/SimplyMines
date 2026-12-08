package me.simplyran.simplymines.texturepack;

import com.nexomc.nexo.api.events.resourcepack.NexoPrePackGenerateEvent;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.plugin.Plugin;
import org.jetbrains.annotations.NotNull;

import java.io.IOException;
import java.util.Map;
import java.util.logging.Level;

final class NexoPackHook implements Listener {

    private final Plugin plugin;
    private volatile PackSource source;
    private volatile String generatedStamp;

    NexoPackHook(@NotNull Plugin plugin) {
        this.plugin = plugin;
    }

    void offer(@NotNull PackSource next) {
        source = next;
        String generated = generatedStamp;
        if (generated != null && !generated.equals(next.stamp())) {
            plugin.getLogger().info("Canvas GUI pack changed. Run /nexo reload pack to rebuild and resend the resource pack.");
        }
    }

    @EventHandler
    public void onGenerate(NexoPrePackGenerateEvent event) {
        PackSource current = source;
        if (current == null) return;
        try {
            for (Map.Entry<String, byte[]> file : current.contents().files().entrySet()) {
                event.addUnknownFile(file.getKey(), file.getValue());
            }
            generatedStamp = current.stamp();
        } catch (IOException | RuntimeException e) {
            plugin.getLogger().log(Level.WARNING, "Could not add the Canvas GUI pack to Nexo's resource pack", e);
        }
    }
}
