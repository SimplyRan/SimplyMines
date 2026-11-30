package me.simplyran.simplymines.gui.menus.mining;

import dev.triumphteam.gui.guis.Gui;
import me.simplyran.simplymines.gui.Btn;
import me.simplyran.simplymines.gui.Menu;
import me.simplyran.simplymines.gui.MenuServices;
import me.simplyran.simplymines.gui.Palette;
import me.simplyran.simplymines.gui.buttons.ToggleButton;
import me.simplyran.simplymines.mining.BlockProfile;
import me.simplyran.simplymines.objects.BasicMine;
import me.simplyran.simplymines.objects.ConfigData;
import me.simplyran.simplymines.utils.ItemUtils;
import me.simplyran.simplymines.utils.MessageUtils;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/** Mining Spread for one block: on/off, resistance and which other blocks may be broken along with it. */
public class BlockSpreadGUI extends Menu {

    private static final String PATH = "menus.mining.spread.";

    private final ConfigData<String> title = lang(PATH + "title", "<dark_gray>Mining Spread: <#ffd166><block>");
    private final ConfigData<String> enabledLabel = lang(PATH + "enabled-label", "Mining Spread");
    private final ConfigData<String> enabledDescription = lang(PATH + "enabled-description", "Tools with Mining Spread also break connected blocks.");
    private final ConfigData<String> resistanceName = lang(PATH + "resistance-name", "Resistance");
    private final ConfigData<String> resistanceDescription = lang(PATH + "resistance-description", "Mining Spread is divided by this. 2 = spreads half as far.");
    private final ConfigData<String> infoName = lang(PATH + "info-name", "<#ffd166>Compatible Blocks");
    private final ConfigData<String> infoLore1 = lang(PATH + "info-lore-1", "<#8b9bb4>The same block always counts.");
    private final ConfigData<String> infoLore2 = lang(PATH + "info-lore-2", "<#8b9bb4>Click a block in your inventory to add it.");
    private final ConfigData<String> compatibleLore = lang(PATH + "compatible-lore", "<#ef6f6c>Click to remove");

    public BlockSpreadGUI(MenuServices services) {
        super(services);
    }

    public void open(Player player, @Nullable BasicMine mine, String blockId, Runnable back) {
        Runnable self = () -> open(player, mine, blockId, back);
        BlockProfileGUI profiles = services.guiManager().getBlockProfileGUI();
        BlockProfile shown = services.mining().getProfiles().resolve(mine, blockId);
        BlockProfile view = shown != null ? shown : new BlockProfile();

        Gui gui = createGui(5, MessageUtils.format(title, "block", blockId), back, null);

        gui.setPlayerInventoryAction(event -> {
            ItemStack clicked = event.getCurrentItem();
            if (clicked == null || clicked.isEmpty() || !ItemUtils.isBlock(clicked)) return;
            String id = ItemUtils.getIDFromItemStack(clicked);
            profiles.edit(mine, blockId, p -> p.getSpreadCompatible().add(id), self);
        });

        new ToggleButton(gui, 2, 3, MessageUtils.format(enabledLabel), MessageUtils.format(enabledDescription),
                view::isSpreadEnabled,
                value -> profiles.edit(mine, blockId, p -> p.setSpreadEnabled(value), self), null).render();

        gui.setItem(2, 5, numberButton(player, Material.FEATHER, MessageUtils.format(resistanceName), MessageUtils.format(resistanceDescription),
                view.getSpreadResistance(), 0.1, 1,
                value -> profiles.edit(mine, blockId, p -> p.setSpreadResistance(Math.max(0.1, Math.round(value * 100) / 100.0)), null), self));

        gui.setItem(2, 7, Btn.of(Material.BOOK, infoName).lore(infoLore1).lore(infoLore2).build());

        List<String> compatible = new ArrayList<>(view.getSpreadCompatible());
        for (int i = 0; i < Math.min(compatible.size(), 14); i++) {
            String id = compatible.get(i);
            gui.setItem(3 + i / 7, 2 + i % 7, Btn.of(ItemUtils.getItemStackFromName(id),
                            net.kyori.adventure.text.Component.text(id).color(Palette.ACCENT.color()))
                    .lore(compatibleLore)
                    .onClick(event -> profiles.edit(mine, blockId, p -> p.getSpreadCompatible().remove(id), self))
                    .build());
        }

        gui.open(player);
    }
}
