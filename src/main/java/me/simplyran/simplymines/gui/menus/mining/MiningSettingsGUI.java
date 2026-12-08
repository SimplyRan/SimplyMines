package me.simplyran.simplymines.gui.menus.mining;

import dev.triumphteam.gui.guis.Gui;
import me.simplyran.simplymines.gui.Menu;
import me.simplyran.simplymines.gui.MenuServices;
import me.simplyran.simplymines.gui.buttons.ToggleButton;
import me.simplyran.simplymines.mining.MiningConfig;
import me.simplyran.simplymines.objects.ConfigData;
import me.simplyran.simplymines.utils.MessageUtils;
import org.bukkit.Material;
import org.bukkit.entity.Player;

/** Global Custom Mining settings (config.yml custom-mining.*). Every change is saved and applies immediately. */
public class MiningSettingsGUI extends Menu {

    private static final String PATH = "menus.mining.settings.";

    private final ConfigData<String> title = lang(PATH + "title", "<dark_gray>Mining Settings");
    private final ConfigData<String> displayName = lang(PATH + "display-name", "Progress Display");
    private final ConfigData<String> displayDescription = lang(PATH + "display-description", "Where the mining progress is shown.");
    private final ConfigData<String> colorName = lang(PATH + "color-name", "Boss Bar Color");
    private final ConfigData<String> colorDescription = lang(PATH + "color-description", "Color of the progress boss bar.");
    private final ConfigData<String> rangeName = lang(PATH + "range-name", "Crack Range");
    private final ConfigData<String> rangeDescription = lang(PATH + "range-description", "Players within this many blocks see the cracks.");
    private final ConfigData<String> multipleLabel = lang(PATH + "multiple-label", "Pause & Resume");
    private final ConfigData<String> multipleDescription = lang(PATH + "multiple-description", "Stop mining a block and come back without losing progress.");
    private final ConfigData<String> limitName = lang(PATH + "limit-name", "Blocks Holding Progress");
    private final ConfigData<String> limitDescription = lang(PATH + "limit-description", "How many blocks per player keep their progress.");
    private final ConfigData<String> resetName = lang(PATH + "reset-name", "Progress Timeout (s)");
    private final ConfigData<String> resetDescription = lang(PATH + "reset-description", "A paused block loses its progress after this.");
    private final ConfigData<String> swapLabel = lang(PATH + "swap-label", "Tool Swapping");
    private final ConfigData<String> swapDescription = lang(PATH + "swap-description", "Keep progress when switching tools mid-break.");
    private final ConfigData<String> fortuneName = lang(PATH + "fortune-name", "Fortune Mode");
    private final ConfigData<String> fortuneDescription = lang(PATH + "fortune-description", "Vanilla multiplier, or Mining Fortune (every 100 = +1x).");
    private final ConfigData<String> perLevelName = lang(PATH + "per-level-name", "Mining Fortune per Fortune Level");
    private final ConfigData<String> perLevelDescription = lang(PATH + "per-level-description", "Each Fortune enchant level adds this much Mining Fortune.");
    private final ConfigData<String> divisorName = lang(PATH + "divisor-name", "Mining Fortune per Multiplier");
    private final ConfigData<String> divisorDescription = lang(PATH + "divisor-description", "This much Mining Fortune adds one more drop multiple.");
    private final ConfigData<String> chanceName = lang(PATH + "chance-name", "Drop Chance Bonus");
    private final ConfigData<String> chanceDescription = lang(PATH + "chance-description", "Multiply: 10% +20% = 12%. Add: 10% +20% = 30%.");
    private final ConfigData<String> telekinesisLabel = lang(PATH + "telekinesis-label", "Telekinesis XP");
    private final ConfigData<String> telekinesisDescription = lang(PATH + "telekinesis-description", "Telekinesis tools also send XP straight to the player.");
    private final ConfigData<String> spreadName = lang(PATH + "spread-name", "Mining Spread per Block");
    private final ConfigData<String> spreadDescription = lang(PATH + "spread-description", "This much Mining Spread breaks one more block.");
    private final ConfigData<String> capName = lang(PATH + "cap-name", "Mining Spread Cap");
    private final ConfigData<String> capDescription = lang(PATH + "cap-description", "Mining Spread above this is ignored.");
    private final ConfigData<String> autoName = lang(PATH + "auto-name", "Auto Strength Multiplier");
    private final ConfigData<String> autoDescription = lang(PATH + "auto-description", "Blocks without a set Strength use vanilla hardness × this.");
    private final ConfigData<String> modifiersName = lang(PATH + "modifiers-name", "Efficiency, Haste & Fatigue");
    private final ConfigData<String> modifiersDescription = lang(PATH + "modifiers-description", "How enchantments and effects change Mining Speed.");
    private final ConfigData<String> profilesName = lang(PATH + "profiles-name", "Global Block Profiles");
    private final ConfigData<String> profilesDescription = lang(PATH + "profiles-description", "Profiles used in every mine (profiles.yml).");
    private final ConfigData<String> toolsName = lang(PATH + "tools-name", "Default Tool Stats");
    private final ConfigData<String> toolsDescription = lang(PATH + "tools-description", "Mining stats of every vanilla tool (tools.yml).");

    public MiningSettingsGUI(MenuServices services) {
        super(services);
    }

    public void open(Player player) {
        Runnable self = () -> open(player);
        MiningConfig config = services.mining().getConfig();
        Gui gui = createGui(5, MessageUtils.format(title), () -> services.guiManager().getMenus().openMainMenu(player), null);

        gui.setItem(2, 2, cycleButton(Material.ITEM_FRAME, MessageUtils.format(displayName), MessageUtils.format(displayDescription),
                BlockProfileGUI.pretty(config.progressDisplay().name()), () -> {
                    config.setProgressDisplay(MiningConfig.next(config.progressDisplay()));
                    self.run();
                }));
        gui.setItem(2, 3, cycleButton(Material.BLUE_DYE, MessageUtils.format(colorName), MessageUtils.format(colorDescription),
                BlockProfileGUI.pretty(config.bossbarColor().name()), () -> {
                    config.setBossbarColor(MiningConfig.next(config.bossbarColor()));
                    self.run();
                }));
        gui.setItem(2, 4, numberButton(player, Material.SPYGLASS, MessageUtils.format(rangeName), MessageUtils.format(rangeDescription),
                config.crackRange(), 5, 20, value -> config.setCrackRange((int) Math.round(value)), self));
        new ToggleButton(gui, 2, 5, MessageUtils.format(multipleLabel), MessageUtils.format(multipleDescription),
                config::allowMultipleBlocks, config::setAllowMultipleBlocks, null).render();
        gui.setItem(2, 6, numberButton(player, Material.CHAIN, MessageUtils.format(limitName), MessageUtils.format(limitDescription),
                config.simultaneousBlocksLimit(), 1, 5, value -> config.setSimultaneousBlocksLimit((int) Math.round(value)), self));
        gui.setItem(2, 7, numberButton(player, Material.CLOCK, MessageUtils.format(resetName), MessageUtils.format(resetDescription),
                config.progressResetSeconds(), 5, 60, value -> config.setProgressResetSeconds((int) Math.round(value)), self));
        new ToggleButton(gui, 2, 8, MessageUtils.format(swapLabel), MessageUtils.format(swapDescription),
                config::allowToolSwapping, config::setAllowToolSwapping, null).render();

        gui.setItem(3, 2, cycleButton(Material.EMERALD, MessageUtils.format(fortuneName), MessageUtils.format(fortuneDescription),
                BlockProfileGUI.pretty(config.fortuneMode().name()), () -> {
                    config.setFortuneMode(MiningConfig.next(config.fortuneMode()));
                    self.run();
                }));
        gui.setItem(3, 3, numberButton(player, Material.LAPIS_LAZULI, MessageUtils.format(perLevelName), MessageUtils.format(perLevelDescription),
                config.miningFortunePerLevel(), 5, 20, config::setMiningFortunePerLevel, self));
        gui.setItem(3, 4, numberButton(player, Material.GOLD_NUGGET, MessageUtils.format(divisorName), MessageUtils.format(divisorDescription),
                config.miningFortuneDivisor(), 10, 50, config::setMiningFortuneDivisor, self));
        gui.setItem(3, 5, cycleButton(Material.RABBIT_FOOT, MessageUtils.format(chanceName), MessageUtils.format(chanceDescription),
                BlockProfileGUI.pretty(config.dropChanceBonusMode().name()), () -> {
                    config.setDropChanceBonusMode(MiningConfig.next(config.dropChanceBonusMode()));
                    self.run();
                }));
        new ToggleButton(gui, 3, 6, MessageUtils.format(telekinesisLabel), MessageUtils.format(telekinesisDescription),
                config::telekinesisXp, config::setTelekinesisXp, null).render();
        gui.setItem(3, 7, numberButton(player, Material.GLOWSTONE_DUST, MessageUtils.format(spreadName), MessageUtils.format(spreadDescription),
                config.spreadDivisor(), 10, 50, config::setSpreadDivisor, self));
        gui.setItem(3, 8, numberButton(player, Material.REDSTONE, MessageUtils.format(capName), MessageUtils.format(capDescription),
                config.spreadCap(), 100, 1000, config::setSpreadCap, self));

        gui.setItem(4, 2, numberButton(player, Material.STONE, MessageUtils.format(autoName), MessageUtils.format(autoDescription),
                config.vanillaStrengthMultiplier(), 10, 50, config::setVanillaStrengthMultiplier, self));
        gui.setItem(4, 4, linkButton(Material.ENCHANTED_BOOK, MessageUtils.format(modifiersName), MessageUtils.format(modifiersDescription),
                () -> services.guiManager().getModifiersGUI().open(player)));
        gui.setItem(4, 6, linkButton(Material.BOOKSHELF, MessageUtils.format(profilesName), MessageUtils.format(profilesDescription),
                () -> services.guiManager().getGlobalProfilesGUI().open(player)));
        gui.setItem(4, 8, linkButton(Material.DIAMOND_PICKAXE, MessageUtils.format(toolsName), MessageUtils.format(toolsDescription),
                () -> services.guiManager().getDefaultToolsGUI().open(player)));

        gui.open(player);
    }
}
