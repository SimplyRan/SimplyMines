package me.simplyran.simplymines.blocks.provider;

import me.simplyran.simplymines.blocks.BlockEntry;
import me.simplyran.simplymines.blocks.BlockSource;
import me.simplyran.simplymines.blocks.IconResolver;
import org.bukkit.Material;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public final class VanillaBlockProvider implements BlockProvider {

    @Override
    public @NotNull BlockSource source() {
        return BlockSource.MINECRAFT;
    }

    @Override
    @SuppressWarnings("deprecation")
    public @NotNull List<BlockEntry> load(@NotNull IconResolver icons) {
        List<BlockEntry> entries = new ArrayList<>();
        for (Material material : Material.values()) {
            if (material.isLegacy() || !material.isBlock() || material.isAir() || !material.isItem()) continue;
            entries.add(new BlockEntry(material.name(), pretty(material.name()), BlockSource.MINECRAFT, material,
                    icons.vanilla(material)));
        }
        return entries;
    }

    static String pretty(String name) {
        StringBuilder out = new StringBuilder(name.length());
        for (String word : name.toLowerCase(Locale.ROOT).split("_")) {
            if (word.isEmpty()) continue;
            if (!out.isEmpty()) out.append(' ');
            out.append(Character.toUpperCase(word.charAt(0))).append(word.substring(1));
        }
        return out.toString();
    }
}
