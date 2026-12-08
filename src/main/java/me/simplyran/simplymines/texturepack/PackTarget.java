package me.simplyran.simplymines.texturepack;

import org.bukkit.plugin.Plugin;
import org.jetbrains.annotations.NotNull;

import java.io.IOException;

public interface PackTarget {

    String FOLDER_NAME = "simplymines_canvas";

    @NotNull String plugin();

    boolean writesFiles();

    void deliver(@NotNull PackSource source, @NotNull Plugin owner, @NotNull Plugin self) throws IOException;
}
