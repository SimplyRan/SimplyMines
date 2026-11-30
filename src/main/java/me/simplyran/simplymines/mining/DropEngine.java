package me.simplyran.simplymines.mining;

import me.simplyran.simplymines.actions.IAction;
import me.simplyran.simplymines.actions.impl.ItemDropAction;
import me.simplyran.simplymines.objects.BasicMine;
import me.simplyran.simplymines.smelting.SmeltRegistry;
import me.simplyran.simplymines.stats.MiningStats;
import me.simplyran.simplymines.utils.DropUtils;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;

/**
 * Rolls a block's custom drops together, so extra-drop chains, silk-touch-only drops, extra rolls and
 * both Fortune modes work. Also used by the drop simulator, which rolls without giving anything.
 */
public final class DropEngine {

    private DropEngine() {}

    /** The {@link ItemDropAction}s among a block's actions. */
    @NotNull
    public static List<ItemDropAction> dropsOf(@NotNull List<IAction> actions) {
        List<ItemDropAction> drops = new ArrayList<>();
        for (IAction action : actions) {
            if (action instanceof ItemDropAction drop) drops.add(drop);
        }
        return drops;
    }

    /** Rolls every drop of a block once (plus extra rolls from stats) and returns the resulting items. */
    @NotNull
    public static List<ItemStack> roll(@NotNull BasicMine mine, @NotNull List<ItemDropAction> drops, @NotNull MiningStats stats) {
        List<ItemStack> result = new ArrayList<>();
        if (drops.isEmpty()) return result;

        Map<String, ItemDropAction> byId = new HashMap<>();
        for (ItemDropAction drop : drops) byId.put(drop.getId(), drop);

        int rolls = 1 + (int) Math.max(0, Math.floor(stats.getDropRollsBonus()));
        for (ItemDropAction drop : drops) {
            if (drop.isOnlyAsExtra() || !canDrop(drop, stats)) continue;

            for (int r = 0; r < rolls; r++) {
                ItemDropAction picked = null;
                for (String extraId : drop.getExtraDrops()) {
                    ItemDropAction extra = byId.get(extraId);
                    if (extra == null || extra == drop || !canDrop(extra, stats)) continue;
                    if (chanceRoll(extra.getChance(), stats)) {
                        picked = extra;
                        break;
                    }
                }
                if (picked == null && chanceRoll(drop.getChance(), stats)) picked = drop;
                if (picked != null) result.add(produce(picked, mine, stats));
            }
        }
        return result;
    }

    /** One item from a drop: a random amount in its range, multiplied by Fortune when it applies. */
    @NotNull
    public static ItemStack produce(@NotNull ItemDropAction drop, @NotNull BasicMine mine, @NotNull MiningStats stats) {
        int amount = drop.rollAmount();
        if (drop.isAffectedByFortune() && mine.isFortuneEnabled()) {
            MiningModule module = MiningModule.get();
            MiningConfig.FortuneMode mode = module == null ? MiningConfig.FortuneMode.VANILLA : module.getConfig().fortuneMode();
            if (mode == MiningConfig.FortuneMode.MINING_FORTUNE) {
                amount = applyMiningFortune(amount, stats.getMiningFortune(), module.getConfig().miningFortuneDivisor());
            } else {
                amount *= ItemDropAction.getItemMultiCount((int) stats.getFortuneLevel());
            }
        }
        ItemStack item = drop.getItemStack();
        item.setAmount(1);
        ItemStack sized = item.clone();
        sized.setAmount(Math.max(1, Math.min(amount, 6400)));
        return sized;
    }

    /** Every {@code divisor} Mining Fortune adds one more multiple of the drop; the rest is a chance for one more. */
    public static int applyMiningFortune(int amount, double miningFortune, double divisor) {
        if (miningFortune <= 0) return amount;
        double steps = miningFortune / divisor;
        int multiplier = 1 + (int) Math.floor(steps);
        if (ThreadLocalRandom.current().nextDouble() < steps - Math.floor(steps)) multiplier++;
        return amount * multiplier;
    }

    /** Smelts and hands out rolled items, following the mine's auto smelt and pickup (or Telekinesis). */
    public static void deliver(@NotNull BasicMine mine, @NotNull Player player, @NotNull Location location, @NotNull List<ItemStack> items) {
        boolean smelt = mine.canAutoSmelt(player);
        boolean pickup = mine.canAutoPickup(player);
        for (ItemStack item : items) {
            ItemStack drop = item;
            if (smelt) {
                ItemStack smelted = SmeltRegistry.smelt(drop);
                if (smelted != null) drop = smelted;
            }
            if (pickup) DropUtils.giveOrDrop(player, location, drop);
            else DropUtils.dropAt(location, drop);
        }
    }

    @NotNull
    public static MiningStats statsFor(@Nullable Player player) {
        MiningModule module = MiningModule.get();
        if (module == null || player == null) return new MiningStats();
        return module.getStats().calculate(player);
    }

    private static boolean canDrop(ItemDropAction drop, MiningStats stats) {
        return !drop.isSilkTouchOnly() || stats.isSilkTouch();
    }

    private static boolean chanceRoll(double chance, MiningStats stats) {
        double bonus = stats.getDropChanceBonus();
        if (bonus != 0) {
            MiningModule module = MiningModule.get();
            boolean add = module != null && module.getConfig().dropChanceBonusMode() == MiningConfig.ChanceBonusMode.ADD;
            chance = add ? chance + bonus : chance * (1 + bonus);
        }
        return ThreadLocalRandom.current().nextDouble() < chance;
    }
}
