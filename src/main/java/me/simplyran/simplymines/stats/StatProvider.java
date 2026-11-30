package me.simplyran.simplymines.stats;

import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

/**
 * Lets another plugin (MMOItems, ExecutableItems, a skills plugin...) change a player's mining stats.
 * Providers run last, after items, enchantments and potion effects were counted.
 * Register one with {@link me.simplyran.simplymines.api.SimplyMinesAPI#registerStatProvider}.
 */
@FunctionalInterface
public interface StatProvider {

    void apply(@NotNull Player player, @NotNull MiningStats stats);
}
