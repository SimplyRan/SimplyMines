package me.simplyran.simplymines.texturepack;

import org.bukkit.plugin.Plugin;
import org.jetbrains.annotations.NotNull;

import java.io.IOException;
import java.nio.file.Files;

public final class NexoPackTarget implements PackTarget {

    private NexoPackHook hook;

    @Override
    public @NotNull String plugin() {
        return "Nexo";
    }

    @Override
    public boolean writesFiles() {
        return false;
    }

    @Override
    public void deliver(@NotNull PackSource source, @NotNull Plugin owner, @NotNull Plugin self) throws IOException {
        if (hook == null) {
            hook = new NexoPackHook(self);
            self.getServer().getPluginManager().registerEvents(hook, self);
        }
        hook.offer(source);
        Files.deleteIfExists(owner.getDataFolder().toPath().resolve("pack").resolve("external_packs").resolve(FOLDER_NAME + ".zip"));
    }
}
