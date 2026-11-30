package me.simplyran.simplymines.stats;

import me.simplyran.simplymines.factories.ConfigFactory;
import me.simplyran.simplymines.managers.ConfigManager;
import me.simplyran.simplymines.objects.ConfigData;
import me.simplyran.simplymines.utils.MessageUtils;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.NamespacedKey;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/** Reads and writes mining stats on items (their PersistentDataContainer) and keeps a stat lore block up to date. */
public final class ItemStats {

    /** Where the stats count: the held tool, armor slots, the off-hand, or anywhere in the inventory. */
    public enum ItemType {
        TOOL, ARMOR, OFFHAND, ACCESSORY;

        @Nullable
        public static ItemType byName(String name) {
            for (ItemType type : values()) if (type.name().equalsIgnoreCase(name)) return type;
            return null;
        }
    }

    public static final NamespacedKey ITEM_TYPE_KEY = new NamespacedKey("simplymines", "item_type");
    private static final NamespacedKey LORE_LINES_KEY = new NamespacedKey("simplymines", "stat_lore_lines");

    private static final ConfigData<String> LORE_HEADER = ConfigFactory.newConfigData(
            "messages.item-stats.lore-header", "<#8b9bb4>Mining Stats");
    private static final ConfigData<String> LORE_LINE = ConfigFactory.newConfigData(
            "messages.item-stats.lore-line", "<dark_gray>▸ <#8b9bb4><stat>: <white><value>");
    private static final ConfigData<String> LORE_FLAG = ConfigFactory.newConfigData(
            "messages.item-stats.lore-flag", "<dark_gray>▸ <#c792ea><stat>");

    private ItemStats() {}

    public static void register(@NotNull ConfigManager configManager) {
        configManager.registerLang(LORE_HEADER);
        configManager.registerLang(LORE_LINE);
        configManager.registerLang(LORE_FLAG);
    }

    /** Stats stored on the item; empty for plain items. */
    @NotNull
    public static StatSet read(@Nullable ItemStack item) {
        StatSet set = new StatSet();
        if (item == null || item.isEmpty() || !item.hasItemMeta()) return set;

        PersistentDataContainer pdc = item.getItemMeta().getPersistentDataContainer();
        for (MiningStat stat : MiningStat.values()) {
            switch (stat.getKind()) {
                case NUMBER -> {
                    Double value = pdc.get(stat.getKey(), PersistentDataType.DOUBLE);
                    if (value != null) set.set(stat, value);
                }
                case FLAG -> {
                    Boolean value = pdc.get(stat.getKey(), PersistentDataType.BOOLEAN);
                    if (value != null) set.set(stat, value);
                }
                case TEXT -> {
                    String value = pdc.get(stat.getKey(), PersistentDataType.STRING);
                    if (value != null) set.set(stat, value);
                }
            }
        }
        return set;
    }

    @NotNull
    public static ItemType getType(@Nullable ItemStack item) {
        if (item == null || item.isEmpty() || !item.hasItemMeta()) return ItemType.TOOL;
        String type = item.getItemMeta().getPersistentDataContainer().get(ITEM_TYPE_KEY, PersistentDataType.STRING);
        ItemType parsed = type == null ? null : ItemType.byName(type);
        return parsed == null ? ItemType.TOOL : parsed;
    }

    /** True when the item has its type set explicitly (only such items count from armor/off-hand/inventory). */
    public static boolean hasType(@Nullable ItemStack item) {
        return item != null && !item.isEmpty() && item.hasItemMeta()
                && item.getItemMeta().getPersistentDataContainer().has(ITEM_TYPE_KEY, PersistentDataType.STRING);
    }

    public static boolean hasTelekinesis(@Nullable ItemStack item) {
        if (item == null || item.isEmpty() || !item.hasItemMeta()) return false;
        Boolean value = item.getItemMeta().getPersistentDataContainer().get(MiningStat.TELEKINESIS.getKey(), PersistentDataType.BOOLEAN);
        return value != null && value;
    }

    /** Replaces every stat on the item with {@code set} and refreshes its stat lore. */
    public static void write(@NotNull ItemStack item, @NotNull StatSet set) {
        item.editMeta(meta -> {
            PersistentDataContainer pdc = meta.getPersistentDataContainer();
            for (MiningStat stat : MiningStat.values()) {
                pdc.remove(stat.getKey());
            }
            for (Map.Entry<MiningStat, Object> entry : set.asMap().entrySet()) {
                NamespacedKey key = entry.getKey().getKey();
                switch (entry.getKey().getKind()) {
                    case NUMBER -> pdc.set(key, PersistentDataType.DOUBLE, ((Number) entry.getValue()).doubleValue());
                    case FLAG -> pdc.set(key, PersistentDataType.BOOLEAN, (Boolean) entry.getValue());
                    case TEXT -> pdc.set(key, PersistentDataType.STRING, entry.getValue().toString());
                }
            }
            writeLore(meta, set);
        });
    }

    public static void setType(@NotNull ItemStack item, @NotNull ItemType type) {
        item.editMeta(meta -> meta.getPersistentDataContainer()
                .set(ITEM_TYPE_KEY, PersistentDataType.STRING, type.name().toLowerCase(Locale.ROOT)));
    }

    private static void writeLore(ItemMeta meta, StatSet set) {
        List<Component> lore = meta.hasLore() && meta.lore() != null ? new ArrayList<>(meta.lore()) : new ArrayList<>();

        // Remove the block written last time, which is always at the end of the lore.
        Integer previous = meta.getPersistentDataContainer().get(LORE_LINES_KEY, PersistentDataType.INTEGER);
        if (previous != null && previous > 0 && previous <= lore.size()) {
            lore.subList(lore.size() - previous, lore.size()).clear();
        }

        List<Component> block = new ArrayList<>();
        if (!set.isEmpty()) {
            block.add(Component.empty());
            block.add(noItalic(MessageUtils.format(LORE_HEADER)));
            for (Map.Entry<MiningStat, Object> entry : set.asMap().entrySet()) {
                MiningStat stat = entry.getKey();
                if (stat.getKind() == MiningStat.Kind.FLAG) {
                    if (Boolean.TRUE.equals(entry.getValue())) {
                        block.add(noItalic(MessageUtils.format(LORE_FLAG, "stat", stat.getDisplayName())));
                    }
                    continue;
                }
                String value = entry.getValue() instanceof Number n ? MiningStats.format(n.doubleValue()) : entry.getValue().toString();
                if (stat == MiningStat.DROP_CHANCE_BONUS && entry.getValue() instanceof Number n) {
                    value = MiningStats.format(n.doubleValue() * 100) + "%";
                }
                block.add(noItalic(MessageUtils.format(LORE_LINE, "stat", stat.getDisplayName(), "value", value)));
            }
        }

        lore.addAll(block);
        meta.lore(lore.isEmpty() ? null : lore);
        if (block.isEmpty()) meta.getPersistentDataContainer().remove(LORE_LINES_KEY);
        else meta.getPersistentDataContainer().set(LORE_LINES_KEY, PersistentDataType.INTEGER, block.size());
    }

    private static Component noItalic(Component component) {
        return component.decoration(TextDecoration.ITALIC, TextDecoration.State.FALSE);
    }
}
