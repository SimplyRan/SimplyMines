package me.simplyran.simplymines.blocks;

import me.simplyran.simplymines.blocks.provider.BlockProvider;
import me.simplyran.simplymines.blocks.provider.CraftEngineBlockProvider;
import me.simplyran.simplymines.blocks.provider.ItemsAdderBlockProvider;
import me.simplyran.simplymines.blocks.provider.NexoBlockProvider;
import me.simplyran.simplymines.blocks.provider.VanillaBlockProvider;
import org.bukkit.Bukkit;
import org.bukkit.plugin.Plugin;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.io.File;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.BooleanSupplier;
import java.util.function.Supplier;
import java.util.logging.Level;

public final class BlockCatalog {

    private static final Map<BlockSource, String> PACK_PATHS = Map.of(
            BlockSource.NEXO, "Nexo/pack/pack.zip",
            BlockSource.ITEMSADDER, "ItemsAdder/output/generated.zip",
            BlockSource.CRAFTENGINE, "CraftEngine/generated/resource_pack.zip"
    );

    private static final Map<BlockSource, Supplier<BlockProvider>> PROVIDERS = Map.of(
            BlockSource.MINECRAFT, VanillaBlockProvider::new,
            BlockSource.NEXO, NexoBlockProvider::new,
            BlockSource.ITEMSADDER, ItemsAdderBlockProvider::new,
            BlockSource.CRAFTENGINE, CraftEngineBlockProvider::new
    );

    private final Plugin plugin;
    private final BooleanSupplier sprites;
    private volatile Snapshot snapshot;

    public BlockCatalog(@NotNull Plugin plugin, @NotNull BooleanSupplier sprites) {
        this.plugin = plugin;
        this.sprites = sprites;
    }

    @NotNull
    public List<BlockEntry> search(@NotNull String query, @Nullable BlockSource source) {
        String needle = query.trim().toLowerCase(Locale.ROOT);
        List<BlockEntry> found = new ArrayList<>();
        for (BlockEntry entry : snapshot().entries) {
            if ((source == null || entry.source() == source) && entry.matches(needle)) found.add(entry);
        }
        return found;
    }

    @Nullable
    public BlockEntry find(@NotNull String id) {
        return snapshot().byId.get(id.toLowerCase(Locale.ROOT));
    }

    @NotNull
    public List<BlockSource> sources() {
        return snapshot().sources;
    }

    public void invalidate() {
        snapshot = null;
    }

    private Snapshot snapshot() {
        Snapshot current = snapshot;
        if (current == null) {
            synchronized (this) {
                current = snapshot;
                if (current == null) snapshot = current = load();
            }
        }
        return current;
    }

    private Snapshot load() {
        Map<BlockSource, File> packs = new EnumMap<>(BlockSource.class);
        File pluginsFolder = plugin.getDataFolder().getParentFile();
        PACK_PATHS.forEach((source, path) -> packs.put(source, new File(pluginsFolder, path)));

        List<BlockEntry> entries = new ArrayList<>();
        List<BlockSource> sources = new ArrayList<>();
        try (IconResolver icons = new IconResolver(sprites.getAsBoolean(), packs)) {
            for (BlockSource source : BlockSource.values()) {
                if (source.getPlugin() != null && !Bukkit.getPluginManager().isPluginEnabled(source.getPlugin())) continue;
                try {
                    List<BlockEntry> loaded = PROVIDERS.get(source).get().load(icons);
                    if (loaded.isEmpty()) continue;
                    loaded.sort(Comparator.comparing(BlockEntry::name, String.CASE_INSENSITIVE_ORDER));
                    entries.addAll(loaded);
                    sources.add(source);
                } catch (LinkageError | RuntimeException e) {
                    plugin.getLogger().log(Level.WARNING, "Could not list " + source.getDisplayName() + " blocks.", e);
                }
            }
        }
        Map<String, BlockEntry> byId = new HashMap<>(entries.size() * 2);
        for (BlockEntry entry : entries) byId.putIfAbsent(entry.id().toLowerCase(Locale.ROOT), entry);
        return new Snapshot(Collections.unmodifiableList(entries), Map.copyOf(byId), List.copyOf(sources));
    }

    private record Snapshot(List<BlockEntry> entries, Map<String, BlockEntry> byId, List<BlockSource> sources) {
    }
}
