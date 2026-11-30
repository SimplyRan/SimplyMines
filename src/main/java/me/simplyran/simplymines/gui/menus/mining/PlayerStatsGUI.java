package me.simplyran.simplymines.gui.menus.mining;

import dev.triumphteam.gui.guis.Gui;
import me.simplyran.simplymines.gui.Btn;
import me.simplyran.simplymines.gui.Menu;
import me.simplyran.simplymines.gui.MenuServices;
import me.simplyran.simplymines.gui.Palette;
import me.simplyran.simplymines.objects.ConfigData;
import me.simplyran.simplymines.stats.MiningStat;
import me.simplyran.simplymines.stats.MiningStats;
import me.simplyran.simplymines.utils.MessageUtils;
import net.kyori.adventure.text.Component;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.SkullMeta;

/** Read-only view of a player's current mining stats (held tool, gear, enchantments, effects). */
public class PlayerStatsGUI extends Menu {

    private static final String PATH = "menus.mining.player-stats.";

    private final ConfigData<String> title = lang(PATH + "title", "<dark_gray>Mining Stats: <#ffd166><player>");
    private final ConfigData<String> headLore = lang(PATH + "head-lore", "<#8b9bb4>From the held tool, gear, enchantments and effects");
    private final ConfigData<String> valueLore = lang(PATH + "value-lore", "<#8b9bb4>Value: <white><value>");

    private static final Material[] ICONS = {Material.FEATHER, Material.ANVIL, Material.DIAMOND_SHOVEL, Material.LAPIS_LAZULI,
            Material.EMERALD, Material.GLOWSTONE_DUST, Material.ENDER_PEARL, Material.STRING, Material.EXPERIENCE_BOTTLE,
            Material.RABBIT_FOOT, Material.HOPPER};

    public PlayerStatsGUI(MenuServices services) {
        super(services);
    }

    public void open(Player viewer, Player target) {
        MiningStats stats = services.mining().getStats().calculate(target);
        Gui gui = createGui(4, MessageUtils.format(title, "player", target.getName()), viewer::closeInventory, null);

        ItemStack head = new ItemStack(Material.PLAYER_HEAD);
        head.editMeta(SkullMeta.class, meta -> meta.setOwningPlayer(target));
        gui.setItem(1, 5, Btn.of(head, Component.text(target.getName()).color(Palette.ACCENT.color())).lore(headLore).build());

        MiningStat[] all = MiningStat.values();
        for (int i = 0; i < all.length; i++) {
            MiningStat stat = all[i];
            gui.setItem(2 + i / 7, 2 + i % 7, Btn.of(ICONS[i % ICONS.length], Component.text(stat.getDisplayName()).color(Palette.ACCENT.color()))
                    .lore(valueLore, "value", stats.display(stat))
                    .build());
        }

        gui.open(viewer);
    }
}
