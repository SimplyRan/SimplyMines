package me.simplyran.simplymines.blocks.provider;

import dev.lone.itemsadder.api.CustomBlock;
import me.simplyran.simplymines.blocks.BlockEntry;
import me.simplyran.simplymines.blocks.BlockSource;
import me.simplyran.simplymines.blocks.IconResolver;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.List;

public final class ItemsAdderBlockProvider implements BlockProvider {

    @Override
    public @NotNull BlockSource source() {
        return BlockSource.ITEMSADDER;
    }

    @Override
    public @NotNull List<BlockEntry> load(@NotNull IconResolver icons) {
        List<BlockEntry> entries = new ArrayList<>();
        for (String id : CustomBlock.getNamespacedIdsInRegistry()) {
            BlockEntry entry = CustomBlockSupport.entry(id, BlockSource.ITEMSADDER, icons);
            if (entry != null) entries.add(entry);
        }
        return entries;
    }
}
