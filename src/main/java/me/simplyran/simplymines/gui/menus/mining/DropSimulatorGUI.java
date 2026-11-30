package me.simplyran.simplymines.gui.menus.mining;

import dev.triumphteam.gui.guis.Gui;
import me.simplyran.simplymines.gui.Btn;
import me.simplyran.simplymines.gui.Menu;
import me.simplyran.simplymines.gui.MenuServices;
import me.simplyran.simplymines.gui.Numbers;
import me.simplyran.simplymines.mining.DropSimulation;
import me.simplyran.simplymines.objects.BasicMine;
import me.simplyran.simplymines.objects.ConfigData;
import me.simplyran.simplymines.stats.MiningStats;
import me.simplyran.simplymines.utils.MessageUtils;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.Nullable;

/** Rolls a block's drops 100 / 1,000 / 10,000 times with the viewer's stats and shows what would drop. */
public class DropSimulatorGUI extends Menu {

    private static final String PATH = "menus.mining.simulator.";
    private static final int[] RUNS = {100, 1_000, 10_000};

    private final ConfigData<String> title = lang(PATH + "title", "<dark_gray>Simulate: <#ffd166><block>");
    private final ConfigData<String> runName = lang(PATH + "run-name", "<#ffd166>Simulate <white><times> <#ffd166>breaks");
    private final ConfigData<String> runLore = lang(PATH + "run-lore", "<#8b9bb4>Uses your current tool and stats");
    private final ConfigData<String> totalLore = lang(PATH + "total-lore", "<#8b9bb4>Total: <white><total>");
    private final ConfigData<String> averageLore = lang(PATH + "average-lore", "<#8b9bb4>Per break: <white><average>");
    private final ConfigData<String> emptyName = lang(PATH + "empty-name", "<#ef6f6c>Nothing dropped");
    private final ConfigData<String> emptyLore = lang(PATH + "empty-lore", "<#8b9bb4>Add Item Drop actions to this block first.");

    public DropSimulatorGUI(MenuServices services) {
        super(services);
    }

    public void open(Player player, BasicMine mine, String blockId, Runnable back, @Nullable DropSimulation result, int times) {
        Gui gui = createGui(6, MessageUtils.format(title, "block", blockId), back, null);

        Material[] icons = {Material.IRON_NUGGET, Material.IRON_INGOT, Material.IRON_BLOCK};
        for (int i = 0; i < RUNS.length; i++) {
            int runs = RUNS[i];
            gui.setItem(2, 3 + i * 2, Btn.of(icons[i], runName, "times", String.format("%,d", runs))
                    .lore(runLore)
                    .onClick(event -> {
                        MiningStats stats = services.mining().getStats().calculate(player);
                        open(player, mine, blockId, back, DropSimulation.run(mine, blockId, stats, runs), runs);
                    })
                    .build());
        }

        if (result != null) {
            if (result.totals().isEmpty()) {
                gui.setItem(4, 5, Btn.of(Material.BARRIER, emptyName).lore(emptyLore).build());
            }
            int slot = 0;
            for (DropSimulation.Total total : result.totals()) {
                if (slot >= 21) break;
                gui.setItem(3 + slot / 7, 2 + slot % 7, Btn.of(total.item())
                        .amount((int) Math.min(64, Math.max(1, total.amount())))
                        .lore(totalLore, "total", String.format("%,d", total.amount()))
                        .lore(averageLore, "average", Numbers.plain((double) total.amount() / times))
                        .build());
                slot++;
            }
        }

        gui.open(player);
    }
}
