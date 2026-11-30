package me.simplyran.simplymines.gui;

import me.simplyran.simplymines.factories.ConfigFactory;
import me.simplyran.simplymines.managers.ConfigManager;
import me.simplyran.simplymines.objects.ConfigData;

/** Lore lines shared by the 2.0 mining menus. */
public final class MiningMenuText {

    public static final ConfigData<String> VALUE = ConfigFactory.newConfigData(
            "menus.mining.common.value", "<#8b9bb4>Current: <white><value>");
    public static final ConfigData<String> NUMBER_HINT = ConfigFactory.newConfigData(
            "menus.mining.common.number-hint", "<dark_gray>Left +<small> · Right -<small> · Shift ±<big>");
    public static final ConfigData<String> TYPE_HINT = ConfigFactory.newConfigData(
            "menus.mining.common.type-hint", "<dark_gray>Press Q (drop key) to type a value");
    public static final ConfigData<String> CYCLE_HINT = ConfigFactory.newConfigData(
            "menus.mining.common.cycle-hint", "<dark_gray>Click to change");
    public static final ConfigData<String> OPEN_HINT = ConfigFactory.newConfigData(
            "menus.mining.common.open-hint", "<dark_gray>Click to open");
    public static final ConfigData<String> PICK_HINT = ConfigFactory.newConfigData(
            "menus.mining.common.pick-hint", "<dark_gray>Click, then click a block in your inventory");
    public static final ConfigData<String> PICKING = ConfigFactory.newConfigData(
            "menus.mining.common.picking", "<#7bd88f>Now click a block in your inventory below.");
    public static final ConfigData<String> TEXT_PROMPT = ConfigFactory.newConfigData(
            "menus.mining.common.text-prompt", "<#ffd166>Type the new value in chat, 'none' to clear it, or 'cancel'.");
    public static final ConfigData<String> AUTO = ConfigFactory.newConfigData(
            "menus.mining.common.auto", "Auto");
    public static final ConfigData<String> NONE = ConfigFactory.newConfigData(
            "menus.mining.common.none", "None");
    public static final ConfigData<String> ANY = ConfigFactory.newConfigData(
            "menus.mining.common.any", "Any tool");
    public static final ConfigData<String> SAVED = ConfigFactory.newConfigData(
            "menus.mining.common.saved", "<#7bd88f>Saved.");

    private MiningMenuText() {}

    public static void register(ConfigManager configManager) {
        for (ConfigData<String> data : new ConfigData[]{VALUE, NUMBER_HINT, TYPE_HINT, CYCLE_HINT, OPEN_HINT, PICK_HINT,
                PICKING, TEXT_PROMPT, AUTO, NONE, ANY, SAVED}) {
            configManager.registerLang(data);
        }
    }
}
