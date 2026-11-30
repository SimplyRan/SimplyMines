package me.simplyran.simplymines.mining;

import me.simplyran.simplymines.events.MineBlockRegenEvent;
import me.simplyran.simplymines.managers.MineManager;
import me.simplyran.simplymines.objects.BasicMine;
import me.simplyran.simplymines.objects.BoxedRegion;
import me.simplyran.simplymines.utils.ItemUtils;
import me.simplyran.simplymines.workload.IBlock;
import me.simplyran.simplymines.workload.WorkloadRunnable;
import me.simplyran.simplymines.workload.impl.PlaceableBlock;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.plugin.java.JavaPlugin;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.List;
import java.util.PriorityQueue;

/**
 * Per-block regeneration. A mined block with a regen profile turns into its temporary block on the next
 * tick and is queued on its mine; this task places due blocks back through the workload queue, so a lot of
 * regenerations at once never stall a tick. The queue is saved with the mine and survives restarts.
 */
public class RegenManager implements Runnable {

    private final JavaPlugin plugin;
    private final MineManager mineManager;
    private final WorkloadRunnable workloadRunnable;

    public RegenManager(@NotNull JavaPlugin plugin, @NotNull MineManager mineManager, @NotNull WorkloadRunnable workloadRunnable) {
        this.plugin = plugin;
        this.mineManager = mineManager;
        this.workloadRunnable = workloadRunnable;
    }

    /** Called after a block in a mine was mined (by a player or an explosion). */
    public void onMined(@NotNull BasicMine mine, @NotNull Block block, @NotNull String blockId, @NotNull BlockProfile profile) {
        RegenProfile regen = profile.getRegen();
        if (regen == null || !regen.isEnabled()) return;

        RegenProfile.RegenEntry entry = regen.roll();
        String result = switch (entry.getResult()) {
            case RegenProfile.SAME -> blockId;
            case RegenProfile.MIX -> mine.rollMaterialId();
            default -> entry.getResult();
        };

        MineBlockRegenEvent event = new MineBlockRegenEvent(mine, block.getLocation(), result, entry.getTempBlock(), entry.getSeconds());
        Bukkit.getPluginManager().callEvent(event);
        if (event.isCancelled()) return;

        schedule(mine, block.getX(), block.getY(), block.getZ(), event.getResultBlock(), event.getTempBlock(), event.getSeconds());
    }

    /** Queues a block to come back after {@code seconds}; the temporary block is placed on the next tick. */
    public void schedule(@NotNull BasicMine mine, int x, int y, int z, @NotNull String result, @NotNull String tempBlock, int seconds) {
        BoxedRegion region = mine.getRegion();
        if (!region.containsBlock(x, y, z)) return;

        long index = region.blockIndex(x, y, z);
        mine.addPendingRegen(new PendingRegen(index, System.currentTimeMillis() + Math.max(1, seconds) * 1000L, result));

        if (tempBlock.equalsIgnoreCase("AIR")) return;
        World world = region.getWorld();
        if (world == null) return;
        // After the break finished, so drops and other plugins saw the original block first.
        Bukkit.getScheduler().runTask(plugin, () -> {
            Block block = world.getBlockAt(x, y, z);
            if (!block.isEmpty()) return;
            blockFor(mine, tempBlock).place(block.getLocation());
        });
    }

    @Override
    public void run() {
        long now = System.currentTimeMillis();
        for (BasicMine mine : mineManager.getMines()) {
            PriorityQueue<PendingRegen> queue = mine.getPendingRegens();
            if (queue.isEmpty() || queue.peek().restoreAt() > now) continue;

            World world = mine.getRegion().getWorld();
            if (world == null) continue;

            while (!queue.isEmpty() && queue.peek().restoreAt() <= now) {
                restore(mine, world, queue.poll());
            }
        }
    }

    private void restore(BasicMine mine, World world, PendingRegen regen) {
        int[] xyz = mine.coordsOf(regen.index());
        Location location = new Location(world, xyz[0], xyz[1], xyz[2]);
        if (!workloadRunnable.addWorkload(new PlaceableBlock(location, blockFor(mine, regen.blockId())))) {
            blockFor(mine, regen.blockId()).place(location);
        }
        mine.consumePlaced(xyz[0], xyz[1], xyz[2]);
        mine.removeBlockBroken();
    }

    /** Restores every waiting block of a mine right away. */
    public int regenerateNow(@NotNull BasicMine mine) {
        World world = mine.getRegion().getWorld();
        if (world == null) return 0;
        PriorityQueue<PendingRegen> queue = mine.getPendingRegens();
        int count = queue.size();
        while (!queue.isEmpty()) restore(mine, world, queue.poll());
        return count;
    }

    /** Forgets every waiting block of a mine; they stay as they are until the next reset. */
    public int clear(@NotNull BasicMine mine) {
        int count = mine.getPendingRegens().size();
        mine.getPendingRegens().clear();
        return count;
    }

    /** Seconds until the next block of a mine comes back, or -1 when none is waiting. */
    public long secondsUntilNext(@NotNull BasicMine mine) {
        PendingRegen next = mine.getPendingRegens().peek();
        return next == null ? -1 : Math.max(0, (next.restoreAt() - System.currentTimeMillis()) / 1000);
    }

    /** Every mine with blocks waiting, for menus. */
    public List<BasicMine> minesWithPending() {
        List<BasicMine> mines = new ArrayList<>();
        for (BasicMine mine : mineManager.getMines()) if (!mine.getPendingRegens().isEmpty()) mines.add(mine);
        return mines;
    }

    private static IBlock blockFor(BasicMine mine, String id) {
        IBlock block = id.equalsIgnoreCase("AIR") ? new me.simplyran.simplymines.workload.blocks.Block(Material.AIR) : ItemUtils.getCustomBlock(id);
        return mine.isUsePhysics() ? block : ItemUtils.getNoPhysicsBlock(block);
    }
}
