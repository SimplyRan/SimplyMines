package me.simplyran.simplymines.stats;

import lombok.Getter;
import org.bukkit.NamespacedKey;
import org.jetbrains.annotations.Nullable;

import java.util.Locale;

/**
 * A mining stat an item can carry. Stored on the item under {@code simplymines:<id>}, so
 * {@code /sm item}, the Tool Stats menu and attribute requirements all read the same value.
 */
@Getter
public enum MiningStat {

    MINING_SPEED("mining_speed", Kind.NUMBER, "Mining Speed"),
    BREAKING_POWER("breaking_power", Kind.NUMBER, "Breaking Power"),
    TOOL_TYPE("tool_type", Kind.TEXT, "Tool Type"),
    FORTUNE_LEVEL("fortune_level", Kind.NUMBER, "Fortune Level"),
    MINING_FORTUNE("mining_fortune", Kind.NUMBER, "Mining Fortune"),
    MINING_SPREAD("mining_spread", Kind.NUMBER, "Mining Spread"),
    TELEKINESIS("telekinesis", Kind.FLAG, "Telekinesis"),
    SILK_TOUCH("silk_touch", Kind.FLAG, "Silk Touch"),
    XP_BONUS("xp_bonus", Kind.NUMBER, "XP Bonus"),
    DROP_CHANCE_BONUS("drop_chance_bonus", Kind.NUMBER, "Drop Chance Bonus"),
    DROP_ROLLS_BONUS("drop_rolls_bonus", Kind.NUMBER, "Extra Drop Rolls");

    public enum Kind { NUMBER, FLAG, TEXT }

    private final String id;
    private final Kind kind;
    private final String displayName;
    private final NamespacedKey key;

    MiningStat(String id, Kind kind, String displayName) {
        this.id = id;
        this.kind = kind;
        this.displayName = displayName;
        this.key = new NamespacedKey("simplymines", id);
    }

    @Nullable
    public static MiningStat byId(String id) {
        String normalized = id.toLowerCase(Locale.ROOT).replace('-', '_');
        for (MiningStat stat : values()) {
            if (stat.id.equals(normalized) || stat.name().equalsIgnoreCase(normalized)) return stat;
        }
        return null;
    }

    /** Tool types offered by the menus. Any other text works too, for custom tool types. */
    public static final String[] TOOL_TYPES = {"pickaxe", "axe", "shovel", "hoe", "sword", "shears", "hand"};
}
