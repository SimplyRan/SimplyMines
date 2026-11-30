package me.simplyran.simplymines.gui.menus.blocks;

import dev.triumphteam.gui.guis.Gui;
import me.simplyran.simplymines.gui.Btn;
import me.simplyran.simplymines.gui.Menu;
import me.simplyran.simplymines.gui.Numbers;
import me.simplyran.simplymines.gui.MenuServices;
import me.simplyran.simplymines.objects.BasicMine;
import me.simplyran.simplymines.objects.ConfigData;
import me.simplyran.simplymines.utils.ItemUtils;
import me.simplyran.simplymines.utils.MessageUtils;
import org.bukkit.Material;
import org.bukkit.entity.Player;

/**
 * Presented after picking a block from {@link BlocksGUI}: its spawn chance, the actions that fire when
 * it's mined, and how it is mined (profile, regeneration, Mining Spread, drop simulator).
 */
public class BlockOptionsGUI extends Menu {

    private static final String PATH = "menus.blocks.block-options.";

    private final ConfigData<String> title = lang(PATH + "title", "<dark_gray>Edit <#ffd166><block>");
    private final ConfigData<String> editSpawnChanceName = lang(PATH + "edit-spawn-chance-name", "<#ffd166>Edit Spawn Chance");
    private final ConfigData<String> editSpawnChanceLore = lang(PATH + "edit-spawn-chance-lore", "<#8b9bb4>Current: <percent>%");
    private final ConfigData<String> editActionsName = lang(PATH + "edit-actions-name", "<#ffd166>Edit Actions");
    private final ConfigData<String> editActionsLoreSingular = lang(PATH + "edit-actions-lore-singular", "<#8b9bb4><amount> action configured");
    private final ConfigData<String> editActionsLorePlural = lang(PATH + "edit-actions-lore-plural", "<#8b9bb4><amount> actions configured");
    private final ConfigData<String> profileName = lang(PATH + "profile-name", "Mining Profile");
    private final ConfigData<String> profileLore = lang(PATH + "profile-lore", "Strength, Hardness, tool, XP, presets");
    private final ConfigData<String> regenName = lang(PATH + "regen-name", "Regeneration");
    private final ConfigData<String> regenLore = lang(PATH + "regen-lore", "Come back as the same or another block");
    private final ConfigData<String> spreadName = lang(PATH + "spread-name", "Mining Spread");
    private final ConfigData<String> spreadLore = lang(PATH + "spread-lore", "Vein mining of connected blocks");
    private final ConfigData<String> simulateName = lang(PATH + "simulate-name", "Simulate Drops");
    private final ConfigData<String> simulateLore = lang(PATH + "simulate-lore", "Test this block's drop chances");

    public BlockOptionsGUI(MenuServices services) {
        super(services);
    }

    public void open(Player player, String block, BasicMine mine) {
        Runnable self = () -> open(player, block, mine);
        Gui gui = createGui(3, MessageUtils.format(title, "block", block),
                () -> services.guiManager().getBlocksGUI().open(player, mine), null);

        String percent = Numbers.percent(mine.getPercentage(block));
        gui.setItem(2, 2, Btn.of(ItemUtils.getItemStackFromName(block), MessageUtils.format(editSpawnChanceName))
                .lore(editSpawnChanceLore, "percent", percent)
                .onClick(event -> services.guiManager().getEditBlockGUI().open(player, block, mine))
                .build());

        int actionCount = mine.getActions(block).size();
        gui.setItem(2, 3, Btn.of(Material.CHEST, editActionsName)
                .lore(actionCount == 1 ? editActionsLoreSingular : editActionsLorePlural, "amount", String.valueOf(actionCount))
                .onClick(event -> services.guiManager().getBlockActionsGUI().open(player, block, mine))
                .build());

        gui.setItem(2, 5, linkButton(Material.IRON_PICKAXE, MessageUtils.format(profileName), MessageUtils.format(profileLore),
                () -> services.guiManager().getBlockProfileGUI().open(player, mine, block, self)));
        gui.setItem(2, 6, linkButton(Material.MOSSY_COBBLESTONE, MessageUtils.format(regenName), MessageUtils.format(regenLore),
                () -> services.guiManager().getBlockRegenGUI().open(player, mine, block, self)));
        gui.setItem(2, 7, linkButton(Material.GLOWSTONE_DUST, MessageUtils.format(spreadName), MessageUtils.format(spreadLore),
                () -> services.guiManager().getBlockSpreadGUI().open(player, mine, block, self)));
        gui.setItem(2, 8, linkButton(Material.HOPPER, MessageUtils.format(simulateName), MessageUtils.format(simulateLore),
                () -> services.guiManager().getDropSimulatorGUI().open(player, mine, block, self, null, 0)));

        gui.open(player);
    }
}
