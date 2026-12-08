package me.simplyran.simplymines.gui.menus.mining;

import dev.triumphteam.gui.guis.PaginatedGui;
import me.simplyran.simplymines.gui.Btn;
import me.simplyran.simplymines.gui.Menu;
import me.simplyran.simplymines.gui.MenuServices;
import me.simplyran.simplymines.gui.MiningMenuText;
import me.simplyran.simplymines.gui.Numbers;
import me.simplyran.simplymines.gui.buttons.ToggleButton;
import me.simplyran.simplymines.mining.BlockProfile;
import me.simplyran.simplymines.objects.BasicMine;
import me.simplyran.simplymines.objects.ConfigData;
import me.simplyran.simplymines.utils.ItemUtils;
import me.simplyran.simplymines.utils.MessageUtils;
import net.kyori.adventure.text.Component;
import org.bukkit.Material;
import org.bukkit.entity.Player;

import java.util.Map;

/** Every block of a mine with its mining profile at a glance, plus Custom Mining on/off and presets for all blocks. */
public class MineMiningOverviewGUI extends Menu {

    private static final String PATH = "menus.mining.overview.";

    private final ConfigData<String> title = lang(PATH + "title", "<dark_gray>Custom Mining: <#ffd166><mine>");
    private final ConfigData<String> strengthLine = lang(PATH + "strength-line", "<#8b9bb4>Strength: <white><value>");
    private final ConfigData<String> hardnessLine = lang(PATH + "hardness-line", "<#8b9bb4>Hardness: <white><value>");
    private final ConfigData<String> toolLine = lang(PATH + "tool-line", "<#8b9bb4>Best tool: <white><value>");
    private final ConfigData<String> regenLine = lang(PATH + "regen-line", "<#8b9bb4>Regeneration: <white><value>");
    private final ConfigData<String> sourceLine = lang(PATH + "source-line", "<#8b9bb4>Profile: <white><value>");
    private final ConfigData<String> clickLine = lang(PATH + "click-line", "<dark_gray>Click to edit");
    private final ConfigData<String> customLabel = lang(PATH + "custom-label", "Custom Mining");
    private final ConfigData<String> customDescription = lang(PATH + "custom-description", "Break time from Strength and Mining Speed, server-side.");
    private final ConfigData<String> applyName = lang(PATH + "apply-name", "<#ffd166>Apply <white><preset> <#ffd166>to all blocks");
    private final ConfigData<String> applyLore = lang(PATH + "apply-lore", "<#8b9bb4>Sets Strength, Hardness and tool of every block here");
    private final ConfigData<String> yes = lang(PATH + "yes", "On");
    private final ConfigData<String> no = lang(PATH + "no", "Off");
    private final ConfigData<String> own = lang(PATH + "own", "this mine");
    private final ConfigData<String> global = lang(PATH + "global", "global");

    public MineMiningOverviewGUI(MenuServices services) {
        super(services);
    }

    public void open(Player player, BasicMine mine) {
        Runnable self = () -> open(player, mine);
        Runnable back = () -> services.guiManager().getMenus().openMineEditor(player, mine.getName());
        PaginatedGui gui = createPaginated(6, MessageUtils.format(title, "mine", mine.getName()), back,
                () -> services.mineManager().saveMineAsync(mine));

        for (Map.Entry<String, Double> material : mine.getMaterials()) {
            String blockId = material.getKey();
            BlockProfile ownProfile = mine.getBlockProfile(blockId);
            BlockProfile profile = services.mining().getProfiles().resolve(mine, blockId);
            Btn btn = Btn.of(ItemUtils.getItemStackFromName(blockId), Component.text(blockId).color(me.simplyran.simplymines.gui.Palette.ACCENT.color()));
            if (profile == null) {
                btn.lore(sourceLine, "value", MessageUtils.plainFormat(MiningMenuText.NONE));
                btn.lore(strengthLine, "value", MessageUtils.plainFormat(MiningMenuText.AUTO));
            } else {
                btn.lore(sourceLine, "value", MessageUtils.plainFormat(ownProfile != null ? own : global))
                        .lore(strengthLine, "value", profile.getStrength() == null ? MessageUtils.plainFormat(MiningMenuText.AUTO)
                                : profile.isUnbreakable() ? "∞" : Numbers.plain(profile.getStrength()))
                        .lore(hardnessLine, "value", String.valueOf(profile.getHardness()))
                        .lore(toolLine, "value", profile.getBestTool() == null ? MessageUtils.plainFormat(MiningMenuText.ANY) : profile.getBestTool())
                        .lore(regenLine, "value", MessageUtils.plainFormat(profile.hasRegen() ? yes : no));
            }
            gui.addItem(btn.lore(clickLine)
                    .onClick(event -> services.guiManager().getBlockProfileGUI().open(player, mine, blockId, self))
                    .build());
        }

        new ToggleButton(gui, 6, 2, MessageUtils.format(customLabel), MessageUtils.format(customDescription),
                mine::isCustomMining, mine::setCustomMining, () -> services.mineManager().saveMineAsync(mine)).render();

        BlockProfile.Preset[] presets = {BlockProfile.Preset.SOFT, BlockProfile.Preset.HARD, BlockProfile.Preset.VERY_HARD, BlockProfile.Preset.AUTO};
        Material[] icons = {Material.STONE, Material.IRON_ORE, Material.OBSIDIAN, Material.GRASS_BLOCK};
        int[] columns = {4, 5, 6, 8};
        for (int i = 0; i < presets.length; i++) {
            BlockProfile.Preset preset = presets[i];
            gui.setItem(6, columns[i], Btn.of(icons[i], applyName, "preset", BlockProfileGUI.pretty(preset.name()))
                    .lore(applyLore)
                    .onClick(event -> {
                        for (Map.Entry<String, Double> material : mine.getMaterials()) {
                            BlockProfile profile = mine.getBlockProfile(material.getKey());
                            if (profile == null) {
                                BlockProfile globalProfile = services.mining().getProfiles().get(material.getKey());
                                profile = globalProfile != null ? globalProfile.copy() : new BlockProfile();
                                mine.setBlockProfile(material.getKey(), profile);
                            }
                            preset.apply(profile);
                        }
                        services.mineManager().saveMineAsync(mine);
                        self.run();
                    })
                    .build());
        }

        gui.open(player);
    }
}
