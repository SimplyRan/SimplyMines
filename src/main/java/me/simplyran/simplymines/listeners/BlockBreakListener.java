package me.simplyran.simplymines.listeners;

import me.simplyran.simplymines.SimplyMines;
import me.simplyran.simplymines.actions.IAction;
import me.simplyran.simplymines.actions.impl.ItemDropAction;
import me.simplyran.simplymines.events.BlockBrokenInMineEvent;
import me.simplyran.simplymines.managers.MineManager;
import me.simplyran.simplymines.mining.BlockProfile;
import me.simplyran.simplymines.mining.DropEngine;
import me.simplyran.simplymines.mining.MiningModule;
import me.simplyran.simplymines.objects.BasicMine;
import me.simplyran.simplymines.requirements.mine.IMineRequirement;
import me.simplyran.simplymines.stats.MiningStats;
import me.simplyran.simplymines.utils.ItemUtils;
import me.simplyran.simplymines.utils.MineAccess;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockExplodeEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.entity.EntityExplodeEvent;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ThreadLocalRandom;
import java.util.logging.Level;

/**
 * Handles blocks broken, placed and blown up inside mines.
 * <ul>
 *   <li>LOWEST: in Custom Mining mines, breaks that didn't come from a finished mining session are blocked.</li>
 *   <li>LOW: mine requirements may deny the break.</li>
 *   <li>HIGHEST: normal drops are switched off where the mine disables them, and profile XP is set.</li>
 *   <li>MONITOR: only breaks no plugin cancelled are counted and rewarded; then regeneration and Mining Spread.</li>
 * </ul>
 * Blocks placed by players are remembered, so breaking them again is neither rewarded nor counted.
 */
public class BlockBreakListener implements Listener {

    private final MineManager mineManager;
    private final SimplyMines plugin;

    /** Action failures already logged, as "mine/action", so a broken action doesn't flood the console. */
    private final Set<String> reportedFailures = new HashSet<>();

    public BlockBreakListener(@NotNull MineManager mineManager,
                              @NotNull SimplyMines plugin){
        this.mineManager = mineManager;
        this.plugin = plugin;
    }

    @EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true)
    public void guardCustomMining(BlockBreakEvent e){
        MiningModule module = MiningModule.get();
        if (module == null || module.isBreakAllowed()) return;

        Player player = e.getPlayer();
        if (player.getGameMode() != GameMode.SURVIVAL && player.getGameMode() != GameMode.ADVENTURE) return;

        Block block = e.getBlock();
        BasicMine mine = mineAt(block);
        if (mine == null || !mine.isCustomMining()) return;
        // A break the server didn't time itself (lag, or a client cheating the break time).
        if (!mine.isPlaced(block.getX(), block.getY(), block.getZ())) e.setCancelled(true);
    }

    @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
    public void checkRequirements(BlockBreakEvent e){
        BasicMine mine = mineAt(e.getBlock());
        if (mine == null) return;

        Player player = e.getPlayer();
        IMineRequirement failed = MineAccess.firstFailed(mine, player);
        if (failed != null){
            player.sendMessage(failed.denyMessage());
            e.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void applyDrops(BlockBreakEvent e){
        Block block = e.getBlock();
        BasicMine mine = mineAt(block);
        if (mine == null) return;

        // Players get back blocks they placed themselves, the vanilla way.
        if (mine.isPlaced(block.getX(), block.getY(), block.getZ())) return;

        if (!mine.isNormalDropsEnabled() && e.isDropItems()) e.setDropItems(false);

        MiningModule module = MiningModule.get();
        if (module == null) return;
        BlockProfile profile = module.getProfiles().resolve(mine, ItemUtils.getIDFromBlock(block));
        MiningStats stats = module.getStats().calculate(e.getPlayer());

        if (profile != null && profile.getXpMax() > 0) {
            int min = Math.min(profile.getXpMin(), profile.getXpMax());
            int xp = ThreadLocalRandom.current().nextInt(min, profile.getXpMax() + 1) + (int) stats.getXpBonus();
            e.setExpToDrop(Math.max(0, xp));
        } else if (stats.getXpBonus() > 0 && e.getExpToDrop() > 0) {
            e.setExpToDrop(e.getExpToDrop() + (int) stats.getXpBonus());
        }

        if (stats.isTelekinesis() && module.getConfig().telekinesisXp() && e.getExpToDrop() > 0) {
            e.getPlayer().giveExp(e.getExpToDrop(), true);
            e.setExpToDrop(0);
        }
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onBlockBreak(BlockBreakEvent e){
        Block block = e.getBlock();
        BasicMine mine = mineAt(block);
        if (mine == null) return;
        if (mine.consumePlaced(block.getX(), block.getY(), block.getZ())) return;

        Player player = e.getPlayer();
        Location location = block.getLocation();
        String blockId = ItemUtils.getIDFromBlock(block);

        mine.addBlockBroken();

        MiningModule module = MiningModule.get();
        MiningStats stats = module == null ? new MiningStats() : module.getStats().calculate(player);

        List<IAction> actions = mine.getActions(blockId);
        for (IAction action : actions){
            if (action instanceof ItemDropAction) continue;
            try {
                action.activate(location, mine, player);
            } catch (RuntimeException ex) {
                reportFailure(mine, action, ex);
            }
        }

        List<ItemDropAction> drops = DropEngine.dropsOf(actions);
        if (!drops.isEmpty()) {
            try {
                DropEngine.deliver(mine, player, location, DropEngine.roll(mine, drops, stats));
            } catch (RuntimeException ex) {
                reportFailure(mine, drops.getFirst(), ex);
            }
        }

        plugin.getServer().getPluginManager().callEvent(new BlockBrokenInMineEvent(mine, player, block));

        if (module == null) return;
        BlockProfile profile = module.getProfiles().resolve(mine, blockId);
        if (profile != null && profile.hasRegen()) module.getRegen().onMined(mine, block, blockId, profile);
        module.getSpread().onMined(player, mine, block, blockId, profile, stats);
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onBlockPlace(BlockPlaceEvent e){
        Block block = e.getBlockPlaced();
        BasicMine mine = mineAt(block);
        if (mine != null) mine.markPlaced(block.getX(), block.getY(), block.getZ());
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onEntityExplode(EntityExplodeEvent e){
        countDestroyed(e.blockList());
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onBlockExplode(BlockExplodeEvent e){
        countDestroyed(e.blockList());
    }

    private void countDestroyed(List<Block> blocks){
        MiningModule module = MiningModule.get();
        for (Block block : blocks){
            if (block.isEmpty()) continue;
            BasicMine mine = mineAt(block);
            if (mine == null) continue;
            if (mine.consumePlaced(block.getX(), block.getY(), block.getZ())) continue;
            mine.addBlockBroken();

            if (module == null) continue;
            String blockId = ItemUtils.getIDFromBlock(block);
            BlockProfile profile = module.getProfiles().resolve(mine, blockId);
            if (profile != null && profile.hasRegen()) module.getRegen().onMined(mine, block, blockId, profile);
        }
    }

    @Nullable
    private BasicMine mineAt(Block block){
        return mineManager.getMineAt(block.getWorld(), block.getX(), block.getY(), block.getZ());
    }

    private void reportFailure(BasicMine mine, IAction action, RuntimeException ex){
        if (!reportedFailures.add(mine.getName() + "/" + action.name())) return;
        plugin.getLogger().log(Level.WARNING,
                "Action '" + action.name() + "' in mine '" + mine.getName()
                        + "' failed (further failures of it are not logged): " + ex.getMessage(), ex);
    }
}
