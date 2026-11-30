package me.simplyran.simplymines.gui.menus.mining;

import dev.triumphteam.gui.guis.Gui;
import me.simplyran.simplymines.gui.Btn;
import me.simplyran.simplymines.gui.Menu;
import me.simplyran.simplymines.gui.MenuServices;
import me.simplyran.simplymines.gui.buttons.ToggleButton;
import me.simplyran.simplymines.mining.MiningConfig;
import me.simplyran.simplymines.objects.ConfigData;
import me.simplyran.simplymines.utils.MessageUtils;
import org.bukkit.Material;
import org.bukkit.entity.Player;

/** How Efficiency, Haste and Mining Fatigue change Mining Speed: on/off, constant or percent, and the amount per level. */
public class ModifiersGUI extends Menu {

    private static final String PATH = "menus.mining.modifiers.";

    private final ConfigData<String> title = lang(PATH + "title", "<dark_gray>Efficiency, Haste & Fatigue");
    private final ConfigData<String> enabledDescription = lang(PATH + "enabled-description", "Whether it changes Mining Speed at all.");
    private final ConfigData<String> typeName = lang(PATH + "type-name", "Effect Type");
    private final ConfigData<String> typeDescription = lang(PATH + "type-description", "Constant: +amount per level. Percent: +amount×100% per level.");
    private final ConfigData<String> amountName = lang(PATH + "amount-name", "Amount per Level");
    private final ConfigData<String> amountDescription = lang(PATH + "amount-description", "Percent uses fractions: 0.25 = 25% per level.");
    private final ConfigData<String> efficiencyName = lang(PATH + "efficiency-name", "<#ffd166>Efficiency");
    private final ConfigData<String> hasteName = lang(PATH + "haste-name", "<#ffd166>Haste");
    private final ConfigData<String> fatigueName = lang(PATH + "fatigue-name", "<#ffd166>Mining Fatigue");
    private final ConfigData<String> fatigueLore = lang(PATH + "fatigue-lore", "<#8b9bb4>Removes Mining Speed instead of adding it");

    public ModifiersGUI(MenuServices services) {
        super(services);
    }

    public void open(Player player) {
        Runnable self = () -> open(player);
        MiningConfig config = services.mining().getConfig();
        Gui gui = createGui(5, MessageUtils.format(title), () -> services.guiManager().getMiningSettingsGUI().open(player), null);

        MiningConfig.Modifier[] modifiers = MiningConfig.Modifier.values();
        Material[] icons = {Material.ENCHANTED_BOOK, Material.SUGAR, Material.PRISMARINE_SHARD};
        ConfigData<String>[] names = new ConfigData[]{efficiencyName, hasteName, fatigueName};
        for (int i = 0; i < modifiers.length; i++) {
            MiningConfig.Modifier modifier = modifiers[i];
            int row = 2 + i;
            Btn label = Btn.of(icons[i], names[i]);
            if (modifier == MiningConfig.Modifier.MINING_FATIGUE) label.lore(fatigueLore);
            gui.setItem(row, 2, label.build());
            new ToggleButton(gui, row, 4, MessageUtils.format(names[i]), MessageUtils.format(enabledDescription),
                    () -> config.modifierEnabled(modifier), value -> config.setModifierEnabled(modifier, value), null).render();
            gui.setItem(row, 6, cycleButton(Material.COMPARATOR, MessageUtils.format(typeName), MessageUtils.format(typeDescription),
                    BlockProfileGUI.pretty(config.modifierType(modifier).name()), () -> {
                        config.setModifierType(modifier, MiningConfig.next(config.modifierType(modifier)));
                        self.run();
                    }));
            boolean percent = config.modifierType(modifier) == MiningConfig.ModifierType.PERCENT;
            gui.setItem(row, 8, numberButton(player, Material.GOLD_NUGGET, MessageUtils.format(amountName), MessageUtils.format(amountDescription),
                    config.modifierAmount(modifier), percent ? 0.05 : 5, percent ? 0.25 : 25,
                    value -> config.setModifierAmount(modifier, value), self));
        }

        gui.open(player);
    }
}
