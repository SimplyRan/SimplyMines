package me.simplyran.simplymines.texturepack;

import org.jetbrains.annotations.NotNull;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

public final class CraftEnginePackTarget extends FolderPackTarget {

    private static final String PACK_YML = """
            author: SimplyMines
            version: 1.0.0
            description: SimplyMines Canvas GUI
            namespace: simplymines
            enable: true
            """;

    @Override
    public @NotNull String plugin() {
        return "CraftEngine";
    }

    @Override
    protected @NotNull String reloadCommand() {
        return "ce reload all";
    }

    @Override
    protected void write(@NotNull PackContents contents, @NotNull Path pluginFolder) throws IOException {
        Path root = pluginFolder.resolve("resources").resolve(FOLDER_NAME);
        PackFiles.deleteTree(root);
        contents.writeTree(root.resolve("resourcepack"));
        Files.writeString(root.resolve("pack.yml"), PACK_YML, StandardCharsets.UTF_8);
    }
}
