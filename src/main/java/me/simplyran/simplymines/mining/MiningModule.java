package me.simplyran.simplymines.mining;

import lombok.Getter;
import me.simplyran.simplymines.SimplyMines;
import me.simplyran.simplymines.managers.ConfigManager;
import me.simplyran.simplymines.managers.MineManager;
import me.simplyran.simplymines.stats.ItemStats;
import me.simplyran.simplymines.stats.StatCalculator;
import me.simplyran.simplymines.stats.ToolStore;
import me.simplyran.simplymines.workload.WorkloadRunnable;
import org.bukkit.block.Block;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.function.BooleanSupplier;

/**
 * Everything added for SimplyMines 2.0 mining in one place: settings, global block profiles, default
 * tool stats, the stat calculator, Custom Mining sessions, regeneration and Mining Spread.
 */
@Getter
public class MiningModule {

    @Nullable private static MiningModule instance;

    private final SimplyMines plugin;
    private final MiningConfig config;
    private final ProfileStore profiles;
    private final ToolStore tools;
    private final StatCalculator stats;
    private final MiningSessionManager sessions;
    private final MiningZoneTracker zoneTracker;
    private final RegenManager regen;
    private final SpreadManager spread;

    /** Profiles copied with the menu's Copy button, per player. */
    private final Map<UUID, BlockProfile> clipboard = new HashMap<>();

    private int breakAllowDepth;
    private int sessionTask = -1;
    private int zoneTask = -1;
    private int regenTask = -1;

    public MiningModule(@NotNull SimplyMines plugin, @NotNull ConfigManager configManager,
                        @NotNull MineManager mineManager, @NotNull WorkloadRunnable workloadRunnable) {
        this.plugin = plugin;
        this.config = new MiningConfig(configManager);
        this.profiles = new ProfileStore(plugin);
        this.tools = new ToolStore(plugin);
        this.stats = new StatCalculator(tools, config, plugin.getLogger());
        this.sessions = new MiningSessionManager(this, mineManager, configManager);
        this.zoneTracker = new MiningZoneTracker(mineManager);
        this.regen = new RegenManager(plugin, mineManager, workloadRunnable);
        this.spread = new SpreadManager(this);
        ItemStats.register(configManager);

        configManager.addReloadListener(() -> {
            profiles.load();
            tools.load();
        });
        mineManager.addReloadHook(() -> {
            sessions.stopEveryone();
            // Mines are read back from storage, which may not have the latest waiting regenerations:
            // bring those blocks back now instead of leaving them as temporary blocks.
            mineManager.getMines().forEach(regen::regenerateNow);
        });

        instance = this;
    }

    /** The running module, or null before SimplyMines enabled. */
    @Nullable
    public static MiningModule get() {
        return instance;
    }

    public void start() {
        plugin.getServer().getPluginManager().registerEvents(sessions, plugin);
        sessionTask = plugin.getServer().getScheduler().scheduleSyncRepeatingTask(plugin, sessions, 1, 1);
        zoneTask = plugin.getServer().getScheduler().scheduleSyncRepeatingTask(plugin, zoneTracker, 20, 5);
        regenTask = plugin.getServer().getScheduler().scheduleSyncRepeatingTask(plugin, regen, 40, 10);
    }

    public void stop() {
        for (int task : new int[]{sessionTask, zoneTask, regenTask}) {
            if (task != -1) plugin.getServer().getScheduler().cancelTask(task);
        }
        sessions.stopEveryone();
        zoneTracker.removeAll();
        instance = null;
    }

    /**
     * Runs a break that Custom Mining itself started (a finished session or Mining Spread), so the guard
     * that blocks every other break inside Custom Mining mines lets it through.
     */
    public boolean allowBreak(@NotNull BooleanSupplier breakAction) {
        breakAllowDepth++;
        try {
            return breakAction.getAsBoolean();
        } finally {
            breakAllowDepth--;
        }
    }

    public boolean isBreakAllowed() {
        return breakAllowDepth > 0;
    }

    /**
     * Strength of a block: the profile's own, or "auto" (vanilla hardness x the config multiplier).
     * Returns -1 for unbreakable blocks.
     */
    public double strengthOf(@Nullable BlockProfile profile, @NotNull Block block) {
        if (profile != null && profile.getStrength() != null) {
            return profile.getStrength() < 0 ? -1 : profile.getStrength();
        }
        return autoStrength(block.getType());
    }

    @SuppressWarnings("deprecation")
    public double autoStrength(@NotNull org.bukkit.Material material) {
        float hardness = material.getHardness();
        if (hardness < 0) return -1;
        return hardness * config.vanillaStrengthMultiplier();
    }
}
