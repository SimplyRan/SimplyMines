package me.simplyran.simplymines.blocks.provider;

import com.nexomc.nexo.api.NexoBlocks;
import me.simplyran.simplymines.blocks.BlockEntry;
import me.simplyran.simplymines.blocks.BlockSource;
import me.simplyran.simplymines.blocks.IconResolver;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.List;

public final class NexoBlockProvider implements BlockProvider {

    @Override
    public @NotNull BlockSource source() {
        return BlockSource.NEXO;
    }

    @Override
    public @NotNull List<BlockEntry> load(@NotNull IconResolver icons) {
        List<BlockEntry> entries = new ArrayList<>();
        for (String id : NexoBlocks.blockIDs()) {
            BlockEntry entry = CustomBlockSupport.entry(id, BlockSource.NEXO, icons);
            if (entry != null) entries.add(entry);
        }
        return entries;
    }
}
