package me.simplyran.simplymines.texturepack;

import org.bukkit.Bukkit;
import org.bukkit.plugin.Plugin;
import org.jetbrains.annotations.NotNull;

import java.io.IOException;
import java.util.List;
import java.util.logging.Level;

public final class PackDeliveryService {

    private final Plugin plugin;
    private final List<PackTarget> targets = List.of(
            new ItemsAdderPackTarget(),
            new NexoPackTarget(),
            new CraftEnginePackTarget());

    public PackDeliveryService(@NotNull Plugin plugin) {
        this.plugin = plugin;
    }

    @NotNull
    public List<PackTarget> availableTargets() {
        return targets.stream().filter(target -> Bukkit.getPluginManager().isPluginEnabled(target.plugin())).toList();
    }

    public boolean hasTarget() {
        return !availableTargets().isEmpty();
    }

    public void deliver(byte @NotNull [] zip, @NotNull String sha1, boolean includeShader) {
        PackSource source = new PackSource(zip, sha1, includeShader);
        for (PackTarget target : availableTargets()) {
            if (target.writesFiles()) {
                Bukkit.getScheduler().runTaskAsynchronously(plugin, () -> deliver(target, source));
            } else {
                deliver(target, source);
            }
        }
    }

    private void deliver(PackTarget target, PackSource source) {
        Plugin owner = Bukkit.getPluginManager().getPlugin(target.plugin());
        if (owner == null) return;
        try {
            target.deliver(source, owner, plugin);
        } catch (IOException | RuntimeException e) {
            plugin.getLogger().log(Level.WARNING, "Could not merge the Canvas GUI pack into " + target.plugin(), e);
        }
    }
}
