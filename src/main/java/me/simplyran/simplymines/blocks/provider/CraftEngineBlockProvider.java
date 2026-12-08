package me.simplyran.simplymines.blocks.provider;

import me.simplyran.simplymines.blocks.BlockEntry;
import me.simplyran.simplymines.blocks.BlockSource;
import me.simplyran.simplymines.blocks.IconResolver;
import me.simplyran.simplymines.utils.ItemUtils;
import net.momirealms.craftengine.bukkit.api.CraftEngineBlocks;
import net.momirealms.craftengine.core.util.Key;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.List;

public final class CraftEngineBlockProvider implements BlockProvider {

    @Override
    public @NotNull BlockSource source() {
        return BlockSource.CRAFTENGINE;
    }

    @Override
    public @NotNull List<BlockEntry> load(@NotNull IconResolver icons) {
        List<BlockEntry> entries = new ArrayList<>();
        for (Key key : CraftEngineBlocks.loadedBlocks().keySet()) {
            BlockEntry entry = CustomBlockSupport.entry(ItemUtils.keyToName(key), BlockSource.CRAFTENGINE, icons);
            if (entry != null) entries.add(entry);
        }
        return entries;
    }
}
