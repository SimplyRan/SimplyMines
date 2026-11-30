package me.simplyran.simplymines.stats;

import lombok.Getter;
import lombok.Setter;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * A player's effective mining stats for one break: the held tool (or its default), plus armor,
 * off-hand and accessory items, enchantment and potion modifiers and any {@link StatProvider}s.
 * Mutable so events and providers can change it.
 */
@Getter
@Setter
public class MiningStats {

    private double miningSpeed;
    private double breakingPower;
    @Nullable private String toolType;
    private double fortuneLevel;
    private double miningFortune;
    private double miningSpread;
    private boolean telekinesis;
    private boolean silkTouch;
    private double xpBonus;
    private double dropChanceBonus;
    private double dropRollsBonus;

    /** Adds the numbers of {@code set}, ORs its flags and, when {@code includeTool}, takes its tool type. */
    public void add(@NotNull StatSet set, boolean includeTool) {
        miningSpeed += set.number(MiningStat.MINING_SPEED);
        breakingPower += set.number(MiningStat.BREAKING_POWER);
        fortuneLevel += set.number(MiningStat.FORTUNE_LEVEL);
        miningFortune += set.number(MiningStat.MINING_FORTUNE);
        miningSpread += set.number(MiningStat.MINING_SPREAD);
        xpBonus += set.number(MiningStat.XP_BONUS);
        dropChanceBonus += set.number(MiningStat.DROP_CHANCE_BONUS);
        dropRollsBonus += set.number(MiningStat.DROP_ROLLS_BONUS);
        telekinesis |= set.flag(MiningStat.TELEKINESIS);
        silkTouch |= set.flag(MiningStat.SILK_TOUCH);
        if (includeTool && set.text(MiningStat.TOOL_TYPE) != null) toolType = set.text(MiningStat.TOOL_TYPE);
    }

    /** One stat as display text, for placeholders and the stats menu. */
    @NotNull
    public String display(@NotNull MiningStat stat) {
        return switch (stat) {
            case MINING_SPEED -> format(miningSpeed);
            case BREAKING_POWER -> format(breakingPower);
            case TOOL_TYPE -> toolType == null ? "hand" : toolType;
            case FORTUNE_LEVEL -> format(fortuneLevel);
            case MINING_FORTUNE -> format(miningFortune);
            case MINING_SPREAD -> format(miningSpread);
            case TELEKINESIS -> String.valueOf(telekinesis);
            case SILK_TOUCH -> String.valueOf(silkTouch);
            case XP_BONUS -> format(xpBonus);
            case DROP_CHANCE_BONUS -> format(dropChanceBonus * 100) + "%";
            case DROP_ROLLS_BONUS -> format(dropRollsBonus);
        };
    }

    public static String format(double value) {
        if (value == Math.rint(value)) return String.valueOf((long) value);
        return String.valueOf(Math.round(value * 100.0) / 100.0);
    }
}
