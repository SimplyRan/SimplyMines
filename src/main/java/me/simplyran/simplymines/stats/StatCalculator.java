package me.simplyran.simplymines.stats;

import me.simplyran.simplymines.mining.MiningConfig;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.jetbrains.annotations.NotNull;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.logging.Logger;

/**
 * Builds a player's {@link MiningStats}, in this order:
 * <ol>
 *   <li>the held item: its material's defaults from tools.yml, with the item's own stats on top</li>
 *   <li>armor, off-hand and accessory items that have their item type set</li>
 *   <li>Efficiency, Haste and Mining Fatigue modifiers from config.yml; Fortune also adds Mining Fortune</li>
 *   <li>registered {@link StatProvider}s</li>
 * </ol>
 */
public class StatCalculator {

    private final ToolStore tools;
    private final MiningConfig config;
    private final Logger logger;
    private final List<StatProvider> providers = new CopyOnWriteArrayList<>();

    public StatCalculator(@NotNull ToolStore tools, @NotNull MiningConfig config, @NotNull Logger logger) {
        this.tools = tools;
        this.config = config;
        this.logger = logger;
    }

    public void registerProvider(@NotNull StatProvider provider) {
        providers.add(provider);
    }

    @NotNull
    public MiningStats calculate(@NotNull Player player) {
        PlayerInventory inventory = player.getInventory();
        ItemStack held = inventory.getItemInMainHand();

        MiningStats stats = new MiningStats();
        stats.add(heldStats(held), true);

        for (ItemStack armor : inventory.getArmorContents()) {
            if (ItemStats.hasType(armor) && ItemStats.getType(armor) == ItemStats.ItemType.ARMOR) stats.add(ItemStats.read(armor), false);
        }
        ItemStack offhand = inventory.getItemInOffHand();
        if (ItemStats.hasType(offhand) && ItemStats.getType(offhand) == ItemStats.ItemType.OFFHAND) stats.add(ItemStats.read(offhand), false);
        for (ItemStack item : inventory.getStorageContents()) {
            if (item != held && ItemStats.hasType(item) && ItemStats.getType(item) == ItemStats.ItemType.ACCESSORY) {
                stats.add(ItemStats.read(item), false);
            }
        }

        applyModifiers(player, held, stats);

        for (StatProvider provider : providers) {
            try {
                provider.apply(player, stats);
            } catch (RuntimeException e) {
                logger.warning("A mining stat provider failed: " + e.getMessage());
            }
        }

        stats.setMiningSpeed(Math.max(0, stats.getMiningSpeed()));
        stats.setMiningSpread(Math.min(stats.getMiningSpread(), config.spreadCap()));
        return stats;
    }

    /** The held item's stats: its material's defaults with anything written on the item on top. */
    @NotNull
    public StatSet heldStats(ItemStack held) {
        StatSet set = tools.forMaterial(held == null ? null : held.getType()).copy();
        set.overlay(ItemStats.read(held));
        return set;
    }

    private void applyModifiers(Player player, ItemStack held, MiningStats stats) {
        if (held != null && !held.isEmpty()) {
            int efficiency = held.getEnchantmentLevel(Enchantment.EFFICIENCY);
            if (efficiency > 0) stats.setMiningSpeed(modify(stats.getMiningSpeed(), MiningConfig.Modifier.EFFICIENCY, efficiency, true));

            int fortune = held.getEnchantmentLevel(Enchantment.FORTUNE);
            if (fortune > 0) {
                stats.setFortuneLevel(stats.getFortuneLevel() + fortune);
            }
            if (held.getEnchantmentLevel(Enchantment.SILK_TOUCH) > 0) stats.setSilkTouch(true);
        }
        stats.setMiningFortune(stats.getMiningFortune() + stats.getFortuneLevel() * config.miningFortunePerLevel());

        PotionEffect haste = player.getPotionEffect(PotionEffectType.HASTE);
        if (haste != null) stats.setMiningSpeed(modify(stats.getMiningSpeed(), MiningConfig.Modifier.HASTE, haste.getAmplifier() + 1, true));

        PotionEffect fatigue = player.getPotionEffect(PotionEffectType.MINING_FATIGUE);
        if (fatigue != null) stats.setMiningSpeed(modify(stats.getMiningSpeed(), MiningConfig.Modifier.MINING_FATIGUE, fatigue.getAmplifier() + 1, false));
    }

    private double modify(double speed, MiningConfig.Modifier modifier, int level, boolean increase) {
        if (!config.modifierEnabled(modifier)) return speed;
        double amount = config.modifierAmount(modifier) * level;
        if (config.modifierType(modifier) == MiningConfig.ModifierType.CONSTANT) {
            return increase ? speed + amount : speed - amount;
        }
        return increase ? speed * (1 + amount) : speed * Math.max(0, 1 - amount);
    }
}
