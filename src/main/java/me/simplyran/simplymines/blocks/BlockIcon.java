package me.simplyran.simplymines.blocks;

import org.jetbrains.annotations.NotNull;

public record BlockIcon(@NotNull String atlas, @NotNull String sprite) {

    public static final String BLOCKS_ATLAS = "minecraft:blocks";
    public static final String ITEMS_ATLAS = "minecraft:items";

    public static BlockIcon forTexture(@NotNull String texture) {
        String path = texture.contains(":") ? texture.substring(texture.indexOf(':') + 1) : texture;
        return new BlockIcon(path.startsWith("item/") ? ITEMS_ATLAS : BLOCKS_ATLAS, texture);
    }
}
