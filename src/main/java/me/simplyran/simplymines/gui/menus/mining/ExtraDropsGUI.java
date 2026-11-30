package me.simplyran.simplymines.gui.menus.mining;

import dev.triumphteam.gui.guis.PaginatedGui;
import me.simplyran.simplymines.actions.impl.ItemDropAction;
import me.simplyran.simplymines.gui.Btn;
import me.simplyran.simplymines.gui.Menu;
import me.simplyran.simplymines.gui.MenuServices;
import me.simplyran.simplymines.gui.Numbers;
import me.simplyran.simplymines.mining.DropEngine;
import me.simplyran.simplymines.objects.BasicMine;
import me.simplyran.simplymines.objects.ConfigData;
import me.simplyran.simplymines.utils.MessageUtils;
import org.bukkit.entity.Player;

/**
 * Links other drops of the same block as <em>extra drops</em> of one drop: they roll first, in the
 * order they were linked, and the first that succeeds replaces it.
 */
public class ExtraDropsGUI extends Menu {

    private static final String PATH = "menus.mining.extra-drops.";

    private final ConfigData<String> title = lang(PATH + "title", "<dark_gray>Extra Drops");
    private final ConfigData<String> linked = lang(PATH + "linked", "<#7bd88f>✔ Linked <dark_gray>(rolls #<order> before this drop)");
    private final ConfigData<String> notLinked = lang(PATH + "not-linked", "<#8b9bb4>✘ Not linked");
    private final ConfigData<String> chance = lang(PATH + "chance", "<#8b9bb4>Chance: <white><percent>%");
    private final ConfigData<String> click = lang(PATH + "click", "<dark_gray>Click to link or unlink");
    private final ConfigData<String> explain = lang(PATH + "explain", "<#8b9bb4>Tip: mark linked drops 'Only As Extra' so they don't also roll alone.");

    public ExtraDropsGUI(MenuServices services) {
        super(services);
    }

    public void open(Player player, String block, BasicMine mine, ItemDropAction parent, Runnable back) {
        Runnable self = () -> open(player, block, mine, parent, back);
        PaginatedGui gui = createPaginated(6, MessageUtils.format(title), back, () -> services.mineManager().saveMineAsync(mine));

        for (ItemDropAction drop : DropEngine.dropsOf(mine.getActions(block))) {
            if (drop == parent) continue;
            int order = parent.getExtraDrops().indexOf(drop.getId());
            gui.addItem(Btn.of(drop.getItemStack())
                    .lore(order >= 0 ? MessageUtils.format(linked, "order", String.valueOf(order + 1)) : MessageUtils.format(notLinked))
                    .lore(chance, "percent", Numbers.percent(drop.getChance()))
                    .lore(click)
                    .lore(explain)
                    .onClick(event -> {
                        if (!parent.getExtraDrops().remove(drop.getId())) parent.getExtraDrops().add(drop.getId());
                        services.mineManager().saveMineAsync(mine);
                        self.run();
                    })
                    .build());
        }

        gui.open(player);
    }
}
