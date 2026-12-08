package me.simplyran.simplymines.texturepack;

import org.bukkit.Bukkit;
import org.bukkit.plugin.Plugin;
import org.bukkit.scheduler.BukkitTask;
import org.jetbrains.annotations.NotNull;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

abstract class FolderPackTarget implements PackTarget {

    private static final int RELOAD_CHECK_TICKS = 20;
    private static final int RELOAD_MAX_CHECKS = 300;

    protected abstract @NotNull String reloadCommand();

    protected abstract void write(@NotNull PackContents contents, @NotNull Path pluginFolder) throws IOException;

    protected boolean readyToReload() {
        return true;
    }

    @Override
    public boolean writesFiles() {
        return true;
    }

    @Override
    public void deliver(@NotNull PackSource source, @NotNull Plugin owner, @NotNull Plugin self) throws IOException {
        Path stampFile = self.getDataFolder().toPath().resolve("canvas-pack").resolve(plugin().toLowerCase(Locale.ROOT) + ".sha1");
        if (Files.exists(stampFile) && source.stamp().equals(Files.readString(stampFile, StandardCharsets.UTF_8).trim())) return;
        write(source.contents(), owner.getDataFolder().toPath());
        Files.createDirectories(stampFile.getParent());
        Files.writeString(stampFile, source.stamp(), StandardCharsets.UTF_8);
        self.getLogger().info("Canvas GUI pack merged into " + plugin() + ". Running /" + reloadCommand()
                + " to rebuild and resend the resource pack.");
        scheduleReload(owner, self);
    }

    private void scheduleReload(@NotNull Plugin owner, @NotNull Plugin self) {
        if (!self.isEnabled()) return;
        AtomicInteger checks = new AtomicInteger();
        AtomicReference<BukkitTask> task = new AtomicReference<>();
        task.set(Bukkit.getScheduler().runTaskTimer(self, () -> {
            if (!owner.isEnabled()) {
                task.get().cancel();
                return;
            }
            if (readyToReload()) {
                task.get().cancel();
                runReload(self);
                return;
            }
            if (checks.incrementAndGet() >= RELOAD_MAX_CHECKS) {
                task.get().cancel();
                self.getLogger().warning(plugin() + " did not finish loading in time. Run /" + reloadCommand()
                        + " to rebuild and resend the resource pack.");
            }
        }, RELOAD_CHECK_TICKS, RELOAD_CHECK_TICKS));
    }

    private void runReload(@NotNull Plugin self) {
        try {
            if (!Bukkit.dispatchCommand(Bukkit.getConsoleSender(), reloadCommand())) {
                self.getLogger().warning("Could not run /" + reloadCommand() + ". Run it yourself to rebuild and resend the resource pack.");
            }
        } catch (RuntimeException e) {
            self.getLogger().warning("/" + reloadCommand() + " failed (" + e.getMessage()
                    + "). Run it yourself to rebuild and resend the resource pack.");
        }
    }
}
