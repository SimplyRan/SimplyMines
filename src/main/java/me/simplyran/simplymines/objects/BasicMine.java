package me.simplyran.simplymines.objects;

import lombok.Getter;
import lombok.Setter;
import me.simplyran.simplymines.actions.IAction;
import me.simplyran.simplymines.events.MinePreResetEvent;
import me.simplyran.simplymines.events.MineResetEvent;
import me.simplyran.simplymines.managers.MineManager;
import me.simplyran.simplymines.mining.BlockProfile;
import me.simplyran.simplymines.mining.PendingRegen;
import me.simplyran.simplymines.stats.ItemStats;
import org.bukkit.Bukkit;
import me.simplyran.simplymines.requirements.mine.IMineRequirement;
import me.simplyran.simplymines.requirements.reset.IResetRequirement;
import me.simplyran.simplymines.settings.MineSettings;
import me.simplyran.simplymines.utils.ItemUtils;
import me.simplyran.simplymines.utils.Permissions;
import me.simplyran.simplymines.workload.IBlock;
import me.simplyran.simplymines.workload.WorkloadRunnable;
import me.simplyran.simplymines.workload.blocks.*;
import me.simplyran.simplymines.workload.impl.RegionResetWorkload;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import lombok.AccessLevel;

import java.util.*;
import java.util.concurrent.ThreadLocalRandom;
import java.util.function.Supplier;


public class BasicMine {

    private final WorkloadRunnable workloadRunnable;
    @Getter private String name;
    private final Map<String, Double> materials;
    private final Map<String, IBlock> blockCache;

    @Getter private BoxedRegion region;

    @Getter private int blocksBroken;

    /** Positions (see {@link BoxedRegion#blockIndex}) of blocks players placed since the last reset. */
    private final LongOpenHashSet placedBlocks = new LongOpenHashSet();

    @Getter private boolean resetting;

    /** Called when the region or enabled state changes, so lookup indexes can rebuild. */
    @Setter(AccessLevel.PUBLIC) @Nullable private Runnable changeListener;

    @Getter private final List<IResetRequirement> resetRequirements;
    @Getter private final List<IMineRequirement> mineRequirements;
    @Getter private final Map<String, List<IAction>> blocksActions;

    @Getter private final Set<Integer> warnedSeconds = new HashSet<>();

    /** Per-block mining profiles of this mine, keyed by block id. Global profiles from profiles.yml are separate. */
    private final Map<String, BlockProfile> blockProfiles = new LinkedHashMap<>();

    /** Mined blocks waiting to regenerate, soonest first. */
    private final PriorityQueue<PendingRegen> pendingRegens = new PriorityQueue<>();

    /** All configurable flags for this mine. */
    @Getter private final MineSettings settings;

    public BasicMine(
            @NotNull String name,
            @NotNull Location corner1,
            @NotNull Location corner2,
            @NotNull Map<String, Double> materials,
            @NotNull WorkloadRunnable workloadRunnable,
            @NotNull MineSettings settings
    ) {
        this.name = name;
        this.region = new BoxedRegion(corner1.getWorld(), corner1, corner2);
        this.materials = new HashMap<>(materials);
        this.workloadRunnable = workloadRunnable;
        this.settings = settings;

        this.resetRequirements = new ArrayList<>();
        this.mineRequirements = new ArrayList<>();
        this.blocksActions = new HashMap<>();
        this.blockCache = new HashMap<>();

        rebuildBlockCache();

        // On creation the next reset will update the mine (if not air blocks), set 1 so it doesn't skip.
        blocksBroken = 1;
    }

    public void setRegion(@NotNull BoxedRegion region) {
        this.region = region;
        placedBlocks.clear();
        pendingRegens.clear();
        notifyChanged();
    }

    private void notifyChanged() {
        if (changeListener != null) changeListener.run();
    }

    // Keep the same public method names so GUIs and callers don't need to change.

    public boolean isEnabled()                    { return settings.isEnabled(); }
    public void    setEnabled(boolean v)          { settings.setEnabled(v); notifyChanged(); }

    public boolean isWarnNear()                   { return settings.isWarnNear(); }
    public void    setWarnNear(boolean v)         { settings.setWarnNear(v); }

    public boolean isWarnGlobal()                 { return settings.isWarnGlobal(); }
    public void    setWarnGlobal(boolean v)       { settings.setWarnGlobal(v); }

    public List<Integer> getWarnSeconds()         { return settings.getWarnSeconds(); }

    public boolean isTeleportPlayers()            { return settings.isTeleportPlayers(); }
    public void    setTeleportPlayers(boolean v)  { settings.setTeleportPlayers(v); }

    public int  getWarnDistance()                 { return settings.getWarnDistance(); }
    public void setWarnDistance(int v)            { settings.setWarnDistance(v); }

    public boolean isUsePhysics()                 { return settings.isUsePhysics(); }
    public void    setUsePhysics(boolean v)       { settings.setUsePhysics(v); }

    public boolean isReplaceMode()                { return settings.isReplaceMode(); }
    public void    setReplaceMode(boolean v)      { settings.setReplaceMode(v); }

    public boolean isNormalDropsEnabled()         { return settings.isNormalDropsEnabled(); }
    public void    setNormalDropsEnabled(boolean v) { settings.setNormalDropsEnabled(v); }

    public boolean isFortuneEnabled()             { return settings.isFortuneEnabled(); }
    public void    setFortuneEnabled(boolean v)   { settings.setFortuneEnabled(v); }

    public boolean isAutoPickup()                 { return settings.isAutoPickup(); }
    public void    setAutoPickup(boolean v)       { settings.setAutoPickup(v); }

    public boolean isAutoSmelt()                  { return settings.isAutoSmelt(); }
    public void    setAutoSmelt(boolean v)        { settings.setAutoSmelt(v); }

    public boolean isCustomMining()               { return settings.isCustomMining(); }
    public void    setCustomMining(boolean v)     { settings.setCustomMining(v); notifyChanged(); }

    public boolean isRegenOnly()                  { return settings.isRegenOnly(); }
    public void    setRegenOnly(boolean v)        { settings.setRegenOnly(v); }

    /** Auto pickup from the mine setting, or from a Telekinesis tool. */
    public boolean canAutoPickup(@NotNull Player player) {
        return (isAutoPickup() && player.hasPermission(Permissions.USE_AUTO_PICKUP))
                || ItemStats.hasTelekinesis(player.getInventory().getItemInMainHand());
    }

    public boolean canAutoSmelt(@NotNull Player player) {
        return isAutoSmelt() && player.hasPermission(Permissions.USE_AUTO_SMELT);
    }

    /** The teleport point, or a spot just above the middle of the mine when none is set (null if the world isn't loaded). */
    @Nullable
    public Location getTeleportTarget() {
        Location teleport = getTeleportLocation();
        if (teleport != null) return teleport;
        World world = region.getWorld();
        if (world == null) return null;
        return new Location(world,
                (region.getMinX() + region.getMaxX() + 1) / 2.0,
                region.getMaxY() + 1,
                (region.getMinZ() + region.getMaxZ() + 1) / 2.0);
    }

    @Nullable
    public Location getTeleportLocation()         { return settings.getTeleportLocation(); }
    public void     setTeleportLocation(@Nullable Location v) { settings.setTeleportLocation(v); }

    public void addResetRequirement(@NotNull IResetRequirement resetRequirement) {
        resetRequirements.add(resetRequirement);
    }

    public void addMineRequirement(@NotNull IMineRequirement mineRequirement) {
        mineRequirements.add(mineRequirement);
    }

    public void removeResetRequirement(@NotNull IResetRequirement resetRequirement) {
        resetRequirements.remove(resetRequirement);
    }

    public void removeMineRequirement(@NotNull IMineRequirement mineRequirement) {
        mineRequirements.remove(mineRequirement);
    }

    /** Finds the first reset requirement of a given concrete type, or null if none is attached. */
    public <T extends IResetRequirement> T getResetRequirement(Class<T> clazz) {
        for (IResetRequirement requirement : resetRequirements) {
            if (clazz.isInstance(requirement)) return clazz.cast(requirement);
        }
        return null;
    }

    /** Finds the first mine requirement of a given concrete type, or null if none is attached. */
    public <T extends IMineRequirement> T getMineRequirement(Class<T> clazz) {
        for (IMineRequirement requirement : mineRequirements) {
            if (clazz.isInstance(requirement)) return clazz.cast(requirement);
        }
        return null;
    }

    // ── Reset ─────────────────────────────────────────────────────────────────

    public boolean reset() {
        return reset(false);
    }

    /**
     * Starts refilling the mine. Returns false when nothing was started: the world isn't loaded, the mine has
     * no blocks, a reset is already running, or (unless forced) nothing was mined and replace mode is off.
     */
    public boolean reset(boolean force) {
        World world = region.getWorld();
        if (world == null || materials.isEmpty() || resetting) return false;

        if (!force && !isReplaceMode() && blocksBroken == 0) {
            // Nothing to refill, but the timers still start a new cycle so they don't sit at zero.
            restartResetCycle(false);
            return false;
        }

        MinePreResetEvent preReset = new MinePreResetEvent(this, force);
        Bukkit.getPluginManager().callEvent(preReset);
        if (preReset.isCancelled()) {
            // Nothing was refilled: only restart the timers so they don't fire again every second.
            for (IResetRequirement resetRequirement : resetRequirements) resetRequirement.update();
            warnedSeconds.clear();
            return false;
        }

        rebuildBlockCache();
        boolean onlyReplaceAir = !force && !isReplaceMode();

        boolean queued = workloadRunnable.addWorkload(new RegionResetWorkload(
                workloadRunnable,
                world,
                region.getMinX(), region.getMinY(), region.getMinZ(),
                region.getMaxX(), region.getMaxY(), region.getMaxZ(),
                onlyReplaceAir,
                createBlockPicker(),
                () -> resetting = false
        ));
        if (!queued) return false;

        resetting = true;
        evacuatePlayers(world);
        // When only air is refilled, placed blocks stay where they are and keep their mark.
        restartResetCycle(!onlyReplaceAir);
        Bukkit.getPluginManager().callEvent(new MineResetEvent(this, force));
        return true;
    }

    private void restartResetCycle(boolean blocksReplaced) {
        for (IResetRequirement resetRequirement : resetRequirements) {
            resetRequirement.update();
        }
        if (blocksReplaced) {
            blocksBroken = 0;
            placedBlocks.clear();
            // The whole region is rewritten, so blocks waiting to regenerate are filled anyway.
            pendingRegens.clear();
        } else {
            // Temporary regen blocks aren't air, so a refill leaves them; they still count as mined.
            blocksBroken = pendingRegens.size();
        }
        warnedSeconds.clear();
    }

    private void evacuatePlayers(@NotNull World world) {
        if (!isTeleportPlayers()) return;
        Location target = getTeleportTarget();
        if (target == null) return;

        for (Player player : world.getPlayers()) {
            if (region.isInsideRegion(player.getLocation())) {
                player.teleport(target);
            }
        }
    }

    // ── Helpers ───────────────────────────────────────────────────────────────

    /** Rebuilds the block-type cache from the current materials map and physics setting. */
    private void rebuildBlockCache() {
        blockCache.clear();
        for (String blockName : materials.keySet()) {
            IBlock block = ItemUtils.getCustomBlock(blockName);
            if (block != null && !isUsePhysics()) {
                block = ItemUtils.getNoPhysicsBlock(block);
            }
            blockCache.put(blockName, block);
        }
    }

    /**
     * A weighted block picker over a snapshot of the current materials, so editing the mine while a reset
     * is running can't change what that reset places. Any missing percentage is filled with air.
     */
    private Supplier<IBlock> createBlockPicker() {
        IBlock air = isUsePhysics() ? new Block(Material.AIR) : new NoPhysicsBlock(Material.AIR);

        List<IBlock> blocks = new ArrayList<>(materials.size());
        double[] cumulative = new double[materials.size()];
        double sum = 0;
        for (Map.Entry<String, Double> entry : materials.entrySet()) {
            IBlock block = blockCache.get(entry.getKey());
            sum += entry.getValue();
            cumulative[blocks.size()] = sum;
            blocks.add(block == null ? air : block);
        }

        IBlock[] picks = blocks.toArray(new IBlock[0]);
        if (picks.length == 1 && cumulative[0] >= 1.0) {
            IBlock only = picks[0];
            return () -> only;
        }

        return () -> {
            double x = ThreadLocalRandom.current().nextDouble();
            for (int i = 0; i < picks.length; i++) {
                if (x < cumulative[i]) return picks[i];
            }
            return air;
        };
    }

    public boolean isInsideMine(Location location) {
        return region.isInsideRegion(location);
    }

    public String getMainMaterial() {
        double max = 0;
        String material = "STONE";
        for (var entry : materials.entrySet()) {
            if (entry.getValue() > max) {
                max = entry.getValue();
                material = entry.getKey();
            }
        }
        return material;
    }

    public double getPercentage(@NotNull String block) {
        Double per = materials.get(block);
        return per == null ? 0 : per;
    }

    public void setPercentage(@NotNull String block, double percentage) {
        if (percentage < 0) percentage = 0;
        if (percentage > 1) percentage = 1;
        addBlock(block, Math.round(percentage * 10000.0) / 10000.0);
    }

    public double adjustPercentage(@NotNull String block, double delta) {
        double current = getPercentage(block);
        double next = Math.max(0, current + delta);
        if (delta > 0) next = Math.clamp(Math.min(next, 1.0 - (getTotalPercentage() - current)), 0, 1);
        setPercentage(block, next);
        return getPercentage(block);
    }

    public double getTotalPercentage() {
        double total = 0;
        for (double i : materials.values()) {
            total += i;
        }
        return total;
    }

    public Set<Map.Entry<String, Double>> getMaterials() {
        return materials.entrySet();
    }

    public void removeBlock(@NotNull String block) {
        materials.remove(block);
        blockCache.remove(block);
    }

    public boolean hasBlock(@NotNull String block) {
        return materials.containsKey(block);
    }

    public void addBlock(@NotNull String block, double percent) {
        materials.put(block, percent);
    }

    public void addBlockBroken() {
        blocksBroken += 1;
    }

    /** A mined block came back (regeneration), so it counts as standing again. */
    public void removeBlockBroken() {
        if (blocksBroken > 0) blocksBroken -= 1;
    }

    /**
     * Rolls one block id from the mine's weighted mix, the same way a reset does.
     * Returns "AIR" when the roll lands on the part of the mix left empty.
     */
    @NotNull
    public String rollMaterialId() {
        double x = ThreadLocalRandom.current().nextDouble();
        double sum = 0;
        for (Map.Entry<String, Double> entry : materials.entrySet()) {
            sum += entry.getValue();
            if (x < sum) return entry.getKey();
        }
        return "AIR";
    }

    // ── Block profiles ────────────────────────────────────────────────────────

    /** This mine's own profile for a block, or null (the global profile, if any, applies then). */
    @Nullable
    public BlockProfile getBlockProfile(@NotNull String blockId) {
        return blockProfiles.get(blockId);
    }

    /** This mine's own profile for a block, created empty when missing. */
    @NotNull
    public BlockProfile getOrCreateBlockProfile(@NotNull String blockId) {
        return blockProfiles.computeIfAbsent(blockId, id -> new BlockProfile());
    }

    public void setBlockProfile(@NotNull String blockId, @Nullable BlockProfile profile) {
        if (profile == null) blockProfiles.remove(blockId);
        else blockProfiles.put(blockId, profile);
    }

    public Map<String, BlockProfile> getBlockProfiles() {
        return blockProfiles;
    }

    // ── Regeneration ──────────────────────────────────────────────────────────

    public void addPendingRegen(@NotNull PendingRegen regen) {
        pendingRegens.add(regen);
    }

    /** Pending regenerations, soonest first. The queue is live: callers on the main thread may poll it. */
    public PriorityQueue<PendingRegen> getPendingRegens() {
        return pendingRegens;
    }

    /** Block coordinates of a {@link BoxedRegion#blockIndex} value: {x, y, z}. */
    public int[] coordsOf(long index) {
        long sizeY = (long) region.getMaxY() - region.getMinY() + 1;
        long sizeZ = (long) region.getMaxZ() - region.getMinZ() + 1;
        int z = (int) (index % sizeZ);
        long rest = index / sizeZ;
        int y = (int) (rest % sizeY);
        int x = (int) (rest / sizeY);
        return new int[]{x + region.getMinX(), y + region.getMinY(), z + region.getMinZ()};
    }

    // ── Placed blocks ─────────────────────────────────────────────────────────

    /** Snapshot of the placed-block positions, for saving. */
    public long[] getPlacedBlockIndexes() {
        return placedBlocks.toLongArray();
    }

    /** Restores a saved placed-block position. */
    public void addPlacedIndex(long index) {
        if (index >= 0 && index < region.getBlockCount()) placedBlocks.add(index);
    }

    public void setBlocksBroken(int blocksBroken) {
        this.blocksBroken = Math.max(0, blocksBroken);
    }

    /** Remembers a block a player placed inside the mine, so breaking it again isn't rewarded or counted. */
    public void markPlaced(int x, int y, int z) {
        if (region.containsBlock(x, y, z)) placedBlocks.add(region.blockIndex(x, y, z));
    }

    public boolean isPlaced(int x, int y, int z) {
        return region.containsBlock(x, y, z) && placedBlocks.contains(region.blockIndex(x, y, z));
    }

    /** Forgets a placed block and returns whether it was one. */
    public boolean consumePlaced(int x, int y, int z) {
        return region.containsBlock(x, y, z) && placedBlocks.remove(region.blockIndex(x, y, z));
    }

    /** Share of the mine filled with non-air blocks after a reset (0..1). */
    public double getSolidFraction() {
        double solid = 0;
        for (Map.Entry<String, Double> entry : materials.entrySet()) {
            Material material = Material.matchMaterial(entry.getKey());
            if (material != null && material.isAir()) continue;
            solid += entry.getValue();
        }
        return Math.min(1.0, Math.max(0.0, solid));
    }

    /** How many mineable blocks the mine holds right after a reset. */
    public long getTotalMineableBlocks() {
        return Math.round(region.getBlockCount() * getSolidFraction());
    }

    public long getBlocksLeft() {
        return Math.max(0, getTotalMineableBlocks() - blocksBroken);
    }

    public double getPercentageOfMineLeft() {
        long total = getTotalMineableBlocks();
        if (total <= 0) return 0.0;
        return (double) getBlocksLeft() / total * 100.0;
    }

    /**
     * Renames this mine. Saves under the new name first; old record is deleted only on success.
     */
    public void setName(@NotNull String newName, @NotNull MineManager mineManager) {
        // Names are case-insensitive, so a case-only rename would also clash with this mine's own record.
        if (mineManager.getMine(newName) != null) return;
        String oldName = name;
        this.name = newName;
        mineManager.renameMine(this, oldName);
    }

    // ── Actions ───────────────────────────────────────────────────────────────

    public void addAction(String block, IAction action) {
        blocksActions.computeIfAbsent(block, k -> new ArrayList<>()).add(action);
    }

    public void removeAction(String block, IAction action) {
        List<IAction> actions = blocksActions.get(block);
        if (actions != null) {
            actions.remove(action);
            if (actions.isEmpty()) {
                blocksActions.remove(block);
            }
        }
    }

    public List<IAction> getActions(String block) {
        return blocksActions.getOrDefault(block, Collections.emptyList());
    }

    public Map<String, List<IAction>> getAllActions() {
        return blocksActions;
    }
}
