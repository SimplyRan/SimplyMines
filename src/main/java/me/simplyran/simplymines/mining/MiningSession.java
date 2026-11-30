package me.simplyran.simplymines.mining;

import lombok.Getter;
import lombok.Setter;
import me.simplyran.simplymines.objects.BasicMine;
import me.simplyran.simplymines.stats.MiningStats;
import net.kyori.adventure.bossbar.BossBar;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.concurrent.ThreadLocalRandom;

/** One player mining one block in a Custom Mining mine. Ticked by {@link MiningSessionManager}. */
@Getter
public class MiningSession {

    private final Block block;
    private final Material material;
    private final BasicMine mine;
    private final String blockId;
    private final double strength;
    /** Identifies the held tool, to notice a swap. */
    private final String toolKey;
    /** Entity id the crack animation is sent as, so several miners don't overwrite each other's cracks. */
    private final int sourceId = ThreadLocalRandom.current().nextInt(1_000_000, Integer.MAX_VALUE);

    @Setter private MiningStats stats;
    @Setter private double remaining;
    @Setter private boolean paused;
    @Setter private int pausedTicks;
    @Setter private float lastStage = -1;
    @Setter @Nullable private BossBar bossBar;
    @Nullable @Setter private BlockProfile profile;

    public MiningSession(@NotNull Block block, @NotNull BasicMine mine, @NotNull String blockId,
                         double strength, @NotNull MiningStats stats, @NotNull String toolKey,
                         @Nullable BlockProfile profile) {
        this.block = block;
        this.material = block.getType();
        this.mine = mine;
        this.blockId = blockId;
        this.strength = strength;
        this.stats = stats;
        this.toolKey = toolKey;
        this.remaining = strength;
        this.profile = profile;
    }

    /** Share of the block already mined, 0..1. */
    public double fraction() {
        if (strength <= 0) return 1;
        return Math.clamp(1 - remaining / strength, 0, 1);
    }
}
