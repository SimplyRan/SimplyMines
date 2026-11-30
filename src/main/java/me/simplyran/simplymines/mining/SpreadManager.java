package me.simplyran.simplymines.mining;

import me.simplyran.simplymines.objects.BasicMine;
import me.simplyran.simplymines.objects.BoxedRegion;
import me.simplyran.simplymines.stats.MiningStats;
import me.simplyran.simplymines.utils.ItemUtils;
import org.bukkit.Bukkit;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.*;
import java.util.concurrent.ThreadLocalRandom;

/**
 * Mining Spread: after a block is mined, also breaks connected blocks of the same (or a compatible) type.
 * Every {@code mining-spread-divisor} Mining Spread breaks one more block, and the remainder is the chance
 * of one extra. Only blocks inside the same mine are touched, and each one is broken as a normal player
 * break, so protection plugins can still deny it and rewards, drops and regeneration apply to it.
 * Blocks broken by spread never spread further.
 */
public class SpreadManager {

    private static final BlockFace[] FACES = {BlockFace.UP, BlockFace.DOWN, BlockFace.NORTH, BlockFace.SOUTH, BlockFace.EAST, BlockFace.WEST};

    private final MiningModule module;
    private boolean spreading;

    public SpreadManager(@NotNull MiningModule module) {
        this.module = module;
    }

    /** True while blocks broken by spread are being processed. */
    public boolean isSpreading() {
        return spreading;
    }

    public void onMined(@NotNull Player player, @NotNull BasicMine mine, @NotNull Block origin, @NotNull String blockId,
                        @Nullable BlockProfile profile, @NotNull MiningStats stats) {
        if (spreading || stats.getMiningSpread() <= 0) return;
        if (profile != null && !profile.isSpreadEnabled()) return;

        double resistance = profile == null ? 1.0 : Math.max(0.01, profile.getSpreadResistance());
        double steps = stats.getMiningSpread() / resistance / module.getConfig().spreadDivisor();
        int count = (int) Math.floor(steps);
        if (ThreadLocalRandom.current().nextDouble() < steps - count) count++;
        if (count <= 0) return;

        Set<String> compatible = profile == null ? Set.of() : profile.getSpreadCompatible();
        List<Block> targets = collect(mine, origin, blockId, compatible, count);
        if (targets.isEmpty()) return;

        Bukkit.getScheduler().runTask(module.getPlugin(), () -> {
            if (!player.isOnline()) return;
            spreading = true;
            try {
                for (Block target : targets) {
                    if (target.isEmpty()) continue;
                    String id = ItemUtils.getIDFromBlock(target);
                    if (!id.equals(blockId) && !compatible.contains(id)) continue;
                    module.allowBreak(() -> player.breakBlock(target));
                }
            } finally {
                spreading = false;
            }
        });
    }

    /** Breadth-first from the mined block over the six neighbours. */
    private static List<Block> collect(BasicMine mine, Block origin, String blockId, Set<String> compatible, int limit) {
        BoxedRegion region = mine.getRegion();
        List<Block> found = new ArrayList<>();
        Set<Block> seen = new HashSet<>();
        Deque<Block> queue = new ArrayDeque<>();
        queue.add(origin);
        seen.add(origin);

        while (!queue.isEmpty() && found.size() < limit && seen.size() < limit * 27 + 27) {
            Block current = queue.poll();
            for (BlockFace face : FACES) {
                Block next = current.getRelative(face);
                if (!seen.add(next)) continue;
                if (!region.containsBlock(next.getX(), next.getY(), next.getZ())) continue;
                if (next.isEmpty() || mine.isPlaced(next.getX(), next.getY(), next.getZ())) continue;
                String id = ItemUtils.getIDFromBlock(next);
                if (!id.equals(blockId) && !compatible.contains(id)) continue;
                found.add(next);
                queue.add(next);
                if (found.size() >= limit) break;
            }
        }
        return found;
    }
}
