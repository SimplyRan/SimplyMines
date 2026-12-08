package me.simplyran.simplymines.texturepack;

import dev.lone.itemsadder.api.ItemsAdder;
import org.jetbrains.annotations.NotNull;

import java.io.IOException;
import java.nio.file.Path;

public final class ItemsAdderPackTarget extends FolderPackTarget {

    @Override
    public @NotNull String plugin() {
        return "ItemsAdder";
    }

    @Override
    protected @NotNull String reloadCommand() {
        return "iazip";
    }

    @Override
    @SuppressWarnings("deprecation")
    protected boolean readyToReload() {
        try {
            return ItemsAdder.areItemsLoaded();
        } catch (LinkageError e) {
            return true;
        }
    }

    @Override
    protected void write(@NotNull PackContents contents, @NotNull Path pluginFolder) throws IOException {
        Path root = pluginFolder.resolve("contents").resolve(FOLDER_NAME);
        PackFiles.deleteTree(root);
        contents.writeTree(root.resolve("resourcepack"));
    }
}
