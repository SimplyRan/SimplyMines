package me.simplyran.simplymines.mining;

import me.simplyran.simplymines.actions.impl.ItemDropAction;
import me.simplyran.simplymines.objects.BasicMine;
import me.simplyran.simplymines.stats.MiningStats;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.List;

/** Rolls a block's custom drops many times without giving anything, to check drop chances. */
public record DropSimulation(List<Total> totals) {

    public record Total(ItemStack item, String name, long amount) {}

    @NotNull
    public static DropSimulation run(@NotNull BasicMine mine, @NotNull String blockId, @NotNull MiningStats stats, int times) {
        List<ItemDropAction> drops = DropEngine.dropsOf(mine.getActions(blockId));
        List<ItemStack> kinds = new ArrayList<>();
        List<Long> amounts = new ArrayList<>();

        for (int i = 0; i < times; i++) {
            for (ItemStack item : DropEngine.roll(mine, drops, stats)) {
                int found = -1;
                for (int k = 0; k < kinds.size(); k++) {
                    if (kinds.get(k).isSimilar(item)) {
                        found = k;
                        break;
                    }
                }
                if (found < 0) {
                    ItemStack kind = item.clone();
                    kind.setAmount(1);
                    kinds.add(kind);
                    amounts.add((long) item.getAmount());
                } else {
                    amounts.set(found, amounts.get(found) + item.getAmount());
                }
            }
        }

        List<Total> totals = new ArrayList<>();
        for (int k = 0; k < kinds.size(); k++) {
            ItemStack kind = kinds.get(k);
            String name = kind.hasItemMeta() && kind.getItemMeta().hasDisplayName()
                    ? PlainTextComponentSerializer.plainText().serialize(kind.getItemMeta().displayName())
                    : MiningSessionManager.prettyName(kind.getType().name());
            totals.add(new Total(kind, name, amounts.get(k)));
        }
        totals.sort((a, b) -> Long.compare(b.amount(), a.amount()));
        return new DropSimulation(totals);
    }
}
