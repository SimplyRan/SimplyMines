package me.simplyran.simplymines.blocks.provider;

import me.simplyran.simplymines.blocks.BlockEntry;
import me.simplyran.simplymines.blocks.BlockSource;
import me.simplyran.simplymines.blocks.IconResolver;
import org.jetbrains.annotations.NotNull;

import java.util.List;

public interface BlockProvider {

    @NotNull BlockSource source();

    @NotNull List<BlockEntry> load(@NotNull IconResolver icons);
}
