package me.simplyran.simplymines.blocks;

import lombok.Getter;

@Getter
public enum BlockSource {
    MINECRAFT("Minecraft", null),
    NEXO("Nexo", "Nexo"),
    ITEMSADDER("ItemsAdder", "ItemsAdder"),
    CRAFTENGINE("CraftEngine", "CraftEngine");

    private final String displayName;
    private final String plugin;

    BlockSource(String displayName, String plugin) {
        this.displayName = displayName;
        this.plugin = plugin;
    }
}
