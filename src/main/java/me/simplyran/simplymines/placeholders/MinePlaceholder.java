package me.simplyran.simplymines.placeholders;

import me.clip.placeholderapi.expansion.PlaceholderExpansion;
import me.simplyran.simplymines.managers.MineManager;
import me.simplyran.simplymines.mining.MiningModule;
import me.simplyran.simplymines.mining.MiningSession;
import me.simplyran.simplymines.stats.MiningStat;
import me.simplyran.simplymines.objects.BasicMine;
import me.simplyran.simplymines.requirements.reset.impl.TimeResetRequirement;
import me.simplyran.simplymines.utils.TimeUtils;
import org.bukkit.OfflinePlayer;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * ------------------------------------------------------------------
 * PLACEHOLDERS
 * ------------------------------------------------------------------
 * Per-mine (replace <mine> with the exact mine name, case-insensitive):
 *   %simplymines_<mine>_timeleft%            -> raw seconds until reset (e.g. "142")
 *   %simplymines_<mine>_timeleft_formatted%   -> "mm:ss" (e.g. "02:22")
 *   %simplymines_<mine>_timeleft_hms%         -> "h:mm:ss" for long timers (e.g. "1:02:22")
 *   %simplymines_<mine>_resettime%            -> configured reset interval in seconds
 *   %simplymines_<mine>_enabled%              -> "true" / "false"
 *   %simplymines_<mine>_status%               -> "Enabled" / "Disabled" (nice display text)
 *   %simplymines_<mine>_warndistance%         -> configured warn distance
 *   %simplymines_<mine>_percent_left%         -> percentage of the mine's blocks still standing
 *   %simplymines_<mine>_blocks_left%          -> blocks still standing
 *   %simplymines_<mine>_blocks_broken%        -> blocks mined since the last reset
 *   %simplymines_<mine>_blocks_count%         -> mineable blocks after a reset
 *   %simplymines_<mine>_regenerating%         -> blocks waiting to regenerate
 * Player mining stats:
 *   %simplymines_stat_<stat>%                 -> mining_speed, breaking_power, mining_fortune, mining_spread, tool_type, ...
 *   %simplymines_mining_progress%             -> % of the block the player is mining right now
 * Player-relative (no mine name needed, based on the player's current location):
 *   %simplymines_currentmine%                 -> name of the mine the player is standing in, or "None"
 *   %simplymines_currentmine_timeleft%        -> seconds until that mine resets, or "" if not in one
 *   %simplymines_currentmine_timeleft_formatted% -> "mm:ss" for the mine the player is standing in
 * Global:
 *   %simplymines_count%                       -> total number of mines
 *   %simplymines_count_enabled%                -> number of currently enabled mines
 * ------------------------------------------------------------------
 */
public class MinePlaceholder extends PlaceholderExpansion {

    // Longest suffix first so "timeleft_formatted"/"timeleft_hms" match before the shorter "timeleft".
    private static final List<String> SUB_PLACEHOLDER_SUFFIXES = List.of(
            "timeleft_formatted", "timeleft_hms", "blocks_broken", "blocks_count",
            "warndistance", "percent_left", "precent_left", "blocks_left", "regenerating", "resettime", "timeleft", "enabled", "status"
    );

    private final MineManager mineManager;
    private final MiningModule mining;

    public MinePlaceholder(@NotNull MineManager mineManager, @NotNull MiningModule mining) {
        this.mineManager = mineManager;
        this.mining = mining;
    }

    /** stat_<id> (the player's mining stats) and mining_progress (the block they are mining). */
    @Nullable
    private String playerStat(OfflinePlayer offlinePlayer, String params) {
        if (!(offlinePlayer instanceof Player player) || !player.isOnline()) return "";
        if (params.equalsIgnoreCase("mining_progress")) {
            MiningSession session = mining.getSessions().activeSession(player);
            return session == null ? "0" : String.valueOf((int) Math.floor(session.fraction() * 100));
        }
        MiningStat stat = MiningStat.byId(params.substring("stat_".length()));
        return stat == null ? null : mining.getStats().calculate(player).display(stat);
    }

    @Override
    public @NotNull String getIdentifier() {
        return "simplymines";
    }

    @Override
    public @NotNull String getAuthor() {
        return "SimplyRan";
    }

    @Override
    public @NotNull String getVersion() {
        return "1.0";
    }

    @Override
    public boolean persist() {
        return true;
    }

    @Override
    public boolean canRegister() {
        return true;
    }

    @Override
    public String onRequest(OfflinePlayer offlinePlayer, @NotNull String params) {

        if (params.equalsIgnoreCase("count")) {
            return String.valueOf(mineManager.getMines().size());
        }

        String lower = params.toLowerCase(java.util.Locale.ROOT);
        if (lower.startsWith("stat_") || lower.equals("mining_progress")) {
            return playerStat(offlinePlayer, params);
        }

        if (params.equalsIgnoreCase("count_enabled")) {
            long count = mineManager.getMines().stream().filter(BasicMine::isEnabled).count();
            return String.valueOf(count);
        }

        if (params.equalsIgnoreCase("currentmine")
                || params.equalsIgnoreCase("currentmine_timeleft")
                || params.equalsIgnoreCase("currentmine_timeleft_formatted")) {

            if (!(offlinePlayer instanceof Player player) || !player.isOnline()) {
                return "";
            }

            BasicMine currentMine = findMineAt(player);

            if (params.equalsIgnoreCase("currentmine")) {
                return currentMine == null ? "None" : currentMine.getName();
            }

            if (currentMine == null) {
                return "";
            }

            TimeResetRequirement currentTimeResetRequirement =
                    currentMine.getResetRequirement(TimeResetRequirement.class);
            if (currentTimeResetRequirement == null) {
                return "";
            }

            long secondsLeft = secondsUntilReset(currentTimeResetRequirement);

            if (params.equalsIgnoreCase("currentmine_timeleft")) {
                return String.valueOf(Math.max(0, secondsLeft));
            }

            return TimeUtils.formatMMSS(secondsLeft);
        }

        String sub = null;
        for (String suffix : SUB_PLACEHOLDER_SUFFIXES) {
            if (params.length() > suffix.length() + 1
                    && params.regionMatches(true, params.length() - suffix.length(), suffix, 0, suffix.length())
                    && params.charAt(params.length() - suffix.length() - 1) == '_') {
                sub = suffix;
                break;
            }
        }
        if (sub == null) {
            return null;
        }

        String mineName = params.substring(0, params.length() - sub.length() - 1);
        BasicMine mine = mineManager.getMineIgnoreCase(mineName);
        if (mine == null) {
            return null;
        }

        TimeResetRequirement timeResetRequirement = mine.getResetRequirement(TimeResetRequirement.class);

        return switch (sub) {
            case "timeleft" -> timeResetRequirement == null
                    ? null : String.valueOf(Math.max(0, secondsUntilReset(timeResetRequirement)));
            case "timeleft_formatted" -> timeResetRequirement == null
                    ? null : TimeUtils.formatMMSS(secondsUntilReset(timeResetRequirement));
            case "timeleft_hms" -> timeResetRequirement == null
                    ? null : TimeUtils.formatHMS(secondsUntilReset(timeResetRequirement));
            case "resettime" -> timeResetRequirement == null
                    ? null : String.valueOf(timeResetRequirement.getResetTime());
            case "enabled" -> String.valueOf(mine.isEnabled());
            case "status" -> mine.isEnabled() ? "Enabled" : "Disabled";
            case "warndistance" -> String.valueOf(mine.getWarnDistance());
            case "blocks_broken" -> String.valueOf(mine.getBlocksBroken());
            case "blocks_count" -> String.valueOf(mine.getTotalMineableBlocks());
            case "blocks_left" -> String.valueOf(mine.getBlocksLeft());
            case "regenerating" -> String.valueOf(mine.getPendingRegens().size());
            case "percent_left", "precent_left" -> String.valueOf(Math.round(mine.getPercentageOfMineLeft() * 10000.0) / 10000.0);
            default -> null;
        };
    }


    @Nullable
    private BasicMine findMineAt(@NotNull Player player) {
        return mineManager.getMineAt(player.getWorld(), player.getX(), player.getY(), player.getZ());
    }


    private long secondsUntilReset(@NotNull TimeResetRequirement timeResetRequirement) {
        return timeResetRequirement.secondsUntilReset(System.currentTimeMillis() / 1000);
    }
}
