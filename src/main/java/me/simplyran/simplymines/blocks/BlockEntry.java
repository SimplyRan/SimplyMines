package me.simplyran.simplymines.blocks;

import org.bukkit.Material;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Locale;

public record BlockEntry(@NotNull String id,
                         @NotNull String name,
                         @NotNull BlockSource source,
                         @NotNull Material base,
                         @Nullable BlockIcon icon) {

    public boolean matches(@NotNull String query) {
        return query.isEmpty()
                || name.toLowerCase(Locale.ROOT).contains(query)
                || id.toLowerCase(Locale.ROOT).contains(query);
    }
}
