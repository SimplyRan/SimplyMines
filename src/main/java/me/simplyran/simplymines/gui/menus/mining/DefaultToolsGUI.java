package me.simplyran.simplymines.gui.menus.mining;

import dev.triumphteam.gui.guis.PaginatedGui;
import me.simplyran.simplymines.gui.Btn;
import me.simplyran.simplymines.gui.Menu;
import me.simplyran.simplymines.gui.MenuServices;
import me.simplyran.simplymines.gui.Palette;
import me.simplyran.simplymines.objects.ConfigData;
import me.simplyran.simplymines.stats.MiningStat;
import me.simplyran.simplymines.stats.MiningStats;
import me.simplyran.simplymines.stats.StatSet;
import me.simplyran.simplymines.stats.ToolStore;
import me.simplyran.simplymines.utils.MessageUtils;
import net.kyori.adventure.text.Component;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.util.List;
import java.util.Map;

/** Default mining stats per item material (tools.yml), so vanilla tools work without editing items. */
public class DefaultToolsGUI extends Menu {

    private static final String PATH = "menus.mining.default-tools.";

    private final ConfigData<String> title = lang(PATH + "title", "<dark_gray>Default Tool Stats");
    private final ConfigData<String> statsLine = lang(PATH + "stats-line", "<#8b9bb4>Speed <white><speed> <dark_gray>· <#8b9bb4>Power <white><power> <dark_gray>· <#8b9bb4>Type <white><type>");
    private final ConfigData<String> handName = lang(PATH + "hand-name", "<#ffd166>Empty Hand / Other Items");
    private final ConfigData<String> addName = lang(PATH + "add-name", "<#7bd88f>Add an Item");
    private final ConfigData<String> addLore = lang(PATH + "add-lore", "<#8b9bb4>Click an item in your inventory to give its material default stats");

    public DefaultToolsGUI(MenuServices services) {
        super(services);
    }

    public void open(Player player) {
        Runnable self = () -> open(player);
        ToolStore tools = services.mining().getTools();
        PaginatedGui gui = createPaginated(6, MessageUtils.format(title),
                () -> services.guiManager().getMiningSettingsGUI().open(player), null);

        gui.setPlayerInventoryAction(event -> {
            ItemStack clicked = event.getCurrentItem();
            if (clicked == null || clicked.isEmpty()) return;
            String key = clicked.getType().name();
            if (tools.get(key) == null) {
                tools.getOrCreate(key).overlay(tools.forMaterial(null));
                tools.save();
            }
            services.guiManager().getToolStatsGUI().openForDefault(player, key, self);
        });

        for (Map.Entry<String, StatSet> entry : tools.all().entrySet()) {
            String key = entry.getKey();
            StatSet set = entry.getValue();
            boolean hand = ToolStore.HAND.equals(key);
            Material material = hand ? Material.STICK : Material.matchMaterial(key);
            Btn btn = hand ? Btn.of(Material.STICK, MessageUtils.format(handName))
                    : Btn.of(new ItemStack(material == null ? Material.BARRIER : material), Component.text(key).color(Palette.ACCENT.color()));
            List<Component> lore = List.of(MessageUtils.format(statsLine,
                    "speed", MiningStats.format(set.number(MiningStat.MINING_SPEED)),
                    "power", MiningStats.format(set.number(MiningStat.BREAKING_POWER)),
                    "type", set.text(MiningStat.TOOL_TYPE) == null ? "-" : set.text(MiningStat.TOOL_TYPE)));
            gui.addItem(editableItem(btn, lore,
                    () -> services.guiManager().getToolStatsGUI().openForDefault(player, key, self),
                    () -> {
                        tools.remove(key);
                        tools.save();
                        self.run();
                    }));
        }

        gui.setItem(6, 5, Btn.of(Material.LIME_DYE, addName).lore(addLore).build());
        gui.open(player);
    }
}
