package me.simplyran.simplymines.gui.menus.mining;

import dev.triumphteam.gui.guis.Gui;
import me.simplyran.simplymines.gui.Btn;
import me.simplyran.simplymines.gui.Menu;
import me.simplyran.simplymines.gui.MenuServices;
import me.simplyran.simplymines.gui.buttons.ToggleButton;
import me.simplyran.simplymines.objects.BasicMine;
import me.simplyran.simplymines.objects.ConfigData;
import me.simplyran.simplymines.utils.MessageUtils;
import org.bukkit.Material;
import org.bukkit.entity.Player;

/** A mine's regeneration at a glance: how many blocks are waiting, restore or forget them, and Regen Only mode. */
public class MineRegenStatusGUI extends Menu {

    private static final String PATH = "menus.mining.regen-status.";

    private final ConfigData<String> title = lang(PATH + "title", "<dark_gray>Regeneration: <#ffd166><mine>");
    private final ConfigData<String> infoName = lang(PATH + "info-name", "<#ffd166>Waiting Blocks");
    private final ConfigData<String> infoCount = lang(PATH + "info-count", "<#8b9bb4>Waiting: <white><count>");
    private final ConfigData<String> infoNext = lang(PATH + "info-next", "<#8b9bb4>Next in: <white><seconds>s");
    private final ConfigData<String> infoHow = lang(PATH + "info-how", "<#8b9bb4>Set it up per block: Edit Blocks → block → Regeneration.");
    private final ConfigData<String> regenOnlyLabel = lang(PATH + "regen-only-label", "Regen Only");
    private final ConfigData<String> regenOnlyDescription = lang(PATH + "regen-only-description", "Skip time and percent resets; blocks only come back one by one.");
    private final ConfigData<String> nowName = lang(PATH + "now-name", "<#7bd88f>Regenerate All Now");
    private final ConfigData<String> nowLore = lang(PATH + "now-lore", "<#8b9bb4>Every waiting block comes back immediately");
    private final ConfigData<String> clearName = lang(PATH + "clear-name", "<#ef6f6c>Forget Waiting Blocks");
    private final ConfigData<String> clearLore = lang(PATH + "clear-lore", "<#8b9bb4>They stay as they are until the next reset");
    private final ConfigData<String> blocksName = lang(PATH + "blocks-name", "<#ffd166>Block Profiles");
    private final ConfigData<String> blocksLore = lang(PATH + "blocks-lore", "<#8b9bb4>See which blocks regenerate");

    public MineRegenStatusGUI(MenuServices services) {
        super(services);
    }

    public void open(Player player, BasicMine mine) {
        Runnable self = () -> open(player, mine);
        Gui gui = createGui(3, MessageUtils.format(title, "mine", mine.getName()),
                () -> services.guiManager().getMenus().openMineEditor(player, mine.getName()),
                () -> services.mineManager().saveMineAsync(mine));

        long next = services.mining().getRegen().secondsUntilNext(mine);
        Btn info = Btn.of(Material.MOSSY_COBBLESTONE, infoName)
                .lore(infoCount, "count", String.valueOf(mine.getPendingRegens().size()));
        if (next >= 0) info.lore(infoNext, "seconds", String.valueOf(next));
        gui.setItem(2, 2, info.lore(infoHow).build());

        new ToggleButton(gui, 2, 4, MessageUtils.format(regenOnlyLabel), MessageUtils.format(regenOnlyDescription),
                mine::isRegenOnly, mine::setRegenOnly, () -> services.mineManager().saveMineAsync(mine)).render();

        gui.setItem(2, 5, Btn.of(Material.EMERALD, nowName).lore(nowLore)
                .onClick(event -> {
                    services.mining().getRegen().regenerateNow(mine);
                    services.mineManager().saveMineAsync(mine);
                    self.run();
                })
                .build());
        gui.setItem(2, 6, Btn.of(Material.BARRIER, clearName).lore(clearLore)
                .onClick(event -> {
                    services.mining().getRegen().clear(mine);
                    services.mineManager().saveMineAsync(mine);
                    self.run();
                })
                .build());
        gui.setItem(2, 8, Btn.of(Material.BOOK, blocksName).lore(blocksLore)
                .onClick(event -> services.guiManager().getMineMiningOverviewGUI().open(player, mine))
                .build());

        gui.open(player);
    }
}
