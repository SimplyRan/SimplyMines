package me.simplyran.simplymines.gui.menus.mining;

import dev.triumphteam.gui.guis.Gui;
import me.simplyran.simplymines.gui.Btn;
import me.simplyran.simplymines.gui.Menu;
import me.simplyran.simplymines.gui.MenuServices;
import me.simplyran.simplymines.gui.MiningMenuText;
import me.simplyran.simplymines.gui.Palette;
import me.simplyran.simplymines.gui.buttons.ToggleButton;
import me.simplyran.simplymines.objects.ConfigData;
import me.simplyran.simplymines.stats.ItemStats;
import me.simplyran.simplymines.stats.MiningStat;
import me.simplyran.simplymines.stats.StatSet;
import me.simplyran.simplymines.stats.ToolStore;
import me.simplyran.simplymines.utils.MessageUtils;
import net.kyori.adventure.text.Component;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.Nullable;

import java.util.Locale;
import java.util.function.Consumer;
import java.util.function.Supplier;

/**
 * Edits mining stats either on the item in the player's hand ({@code /sm item}) or on a default-tool
 * entry of tools.yml. Values not set on the item show the material's default, marked as inherited.
 */
public class ToolStatsGUI extends Menu {

    private static final String PATH = "menus.mining.tool-stats.";

    private final ConfigData<String> itemTitle = lang(PATH + "item-title", "<dark_gray>Tool Stats: <#ffd166>held item");
    private final ConfigData<String> defaultTitle = lang(PATH + "default-title", "<dark_gray>Default Stats: <#ffd166><key>");
    private final ConfigData<String> inherited = lang(PATH + "inherited", "<dark_gray>(from tools.yml defaults)");
    private final ConfigData<String> toolDescription = lang(PATH + "tool-description", "Blocks with a Best Tool need this type. Right click to type a custom one.");
    private final ConfigData<String> itemTypeName = lang(PATH + "item-type-name", "Item Type");
    private final ConfigData<String> itemTypeDescription = lang(PATH + "item-type-description", "Tool: counts when held. Armor/Offhand: in that slot. Accessory: anywhere in the inventory.");
    private final ConfigData<String> clearName = lang(PATH + "clear-name", "<#ef6f6c>Clear All Stats");
    private final ConfigData<String> clearLore = lang(PATH + "clear-lore", "<#8b9bb4>Back to the material's defaults");
    private final ConfigData<String> previewLore = lang(PATH + "preview-lore", "<#8b9bb4>This is how the item looks now");
    private final ConfigData<String> mustHold = lang(PATH + "must-hold", "<#ef6f6c>Hold the item you want to edit.");
    private final ConfigData<String> speedDescription = lang(PATH + "speed-description", "Strength removed from a block every tick.");
    private final ConfigData<String> powerDescription = lang(PATH + "power-description", "Must be at least a block's Hardness.");
    private final ConfigData<String> fortuneDescription = lang(PATH + "fortune-description", "Counts like extra Fortune enchantment levels.");
    private final ConfigData<String> miningFortuneDescription = lang(PATH + "mining-fortune-description", "Every 100 adds one more drop multiple (Mining Fortune mode).");
    private final ConfigData<String> spreadDescription = lang(PATH + "spread-description", "Every 100 also breaks one connected block.");
    private final ConfigData<String> xpDescription = lang(PATH + "xp-description", "Extra XP per mined block.");
    private final ConfigData<String> chanceDescription = lang(PATH + "chance-description", "Raises custom drop chances, in %.");
    private final ConfigData<String> rollsDescription = lang(PATH + "rolls-description", "Custom drops roll this many extra times.");
    private final ConfigData<String> telekinesisDescription = lang(PATH + "telekinesis-description", "Drops (and XP) go straight to the inventory.");
    private final ConfigData<String> silkDescription = lang(PATH + "silk-description", "Counts as Silk Touch for silk-touch-only drops.");

    private record Target(Supplier<StatSet> read, Consumer<StatSet> write, StatSet defaults, @Nullable ItemStack item, Component title) {}

    public ToolStatsGUI(MenuServices services) {
        super(services);
    }

    public void openForHeld(Player player) {
        ItemStack held = player.getInventory().getItemInMainHand();
        if (held.isEmpty()) {
            player.closeInventory(InventoryCloseEvent.Reason.PLUGIN);
            player.sendMessage(MessageUtils.format(player, mustHold));
            return;
        }
        Target target = new Target(
                () -> ItemStats.read(player.getInventory().getItemInMainHand()),
                set -> {
                    ItemStack item = player.getInventory().getItemInMainHand();
                    ItemStats.write(item, set);
                    player.getInventory().setItemInMainHand(item);
                },
                services.mining().getTools().forMaterial(held.getType()),
                held, MessageUtils.format(itemTitle));
        open(player, target, () -> openForHeld(player), null);
    }

    public void openForDefault(Player player, String key, Runnable back) {
        ToolStore tools = services.mining().getTools();
        Target target = new Target(
                () -> tools.getOrCreate(key).copy(),
                set -> {
                    StatSet stored = tools.getOrCreate(key);
                    stored.asMap().clear();
                    stored.overlay(set);
                    tools.save();
                },
                new StatSet(), null, MessageUtils.format(defaultTitle, "key", key));
        open(player, target, () -> openForDefault(player, key, back), back);
    }

    private void open(Player player, Target target, Runnable self, @Nullable Runnable back) {
        StatSet set = target.read().get();
        Gui gui = createGui(5, target.title(), back != null ? back : () -> player.closeInventory(), null);

        numberStat(gui, player, target, set, 2, 2, MiningStat.MINING_SPEED, Material.FEATHER, speedDescription, 1, 10, self);
        numberStat(gui, player, target, set, 2, 3, MiningStat.BREAKING_POWER, Material.ANVIL, powerDescription, 1, 5, self);

        String toolType = set.has(MiningStat.TOOL_TYPE) ? set.text(MiningStat.TOOL_TYPE) : target.defaults().text(MiningStat.TOOL_TYPE);
        Btn tool = Btn.of(Material.DIAMOND_SHOVEL, Component.text(MiningStat.TOOL_TYPE.getDisplayName()).color(Palette.ACCENT.color()))
                .lore(MessageUtils.format(toolDescription).colorIfAbsent(Palette.MUTED.color()))
                .lore(MiningMenuText.VALUE, "value", toolType == null ? "hand" : toolType);
        if (!set.has(MiningStat.TOOL_TYPE)) tool.lore(inherited);
        gui.setItem(2, 4, tool.lore(MiningMenuText.CYCLE_HINT).onClick(event -> {
            if (event.getClick().isRightClick()) {
                promptText(player, self, text -> update(target, s -> s.set(MiningStat.TOOL_TYPE, text)));
                return;
            }
            update(target, s -> s.set(MiningStat.TOOL_TYPE, nextTool(toolType)));
            self.run();
        }).build());

        numberStat(gui, player, target, set, 2, 5, MiningStat.FORTUNE_LEVEL, Material.LAPIS_LAZULI, fortuneDescription, 1, 3, self);
        numberStat(gui, player, target, set, 2, 6, MiningStat.MINING_FORTUNE, Material.EMERALD, miningFortuneDescription, 10, 100, self);
        numberStat(gui, player, target, set, 2, 7, MiningStat.MINING_SPREAD, Material.GLOWSTONE_DUST, spreadDescription, 10, 100, self);
        numberStat(gui, player, target, set, 2, 8, MiningStat.XP_BONUS, Material.EXPERIENCE_BOTTLE, xpDescription, 1, 10, self);

        flagStat(gui, target, set, 3, 2, MiningStat.TELEKINESIS, telekinesisDescription);
        flagStat(gui, target, set, 3, 3, MiningStat.SILK_TOUCH, silkDescription);

        double chance = (set.has(MiningStat.DROP_CHANCE_BONUS) ? set.number(MiningStat.DROP_CHANCE_BONUS) : target.defaults().number(MiningStat.DROP_CHANCE_BONUS)) * 100;
        gui.setItem(3, 4, numberButton(player, Material.RABBIT_FOOT, Component.text(MiningStat.DROP_CHANCE_BONUS.getDisplayName() + " %"),
                MessageUtils.format(chanceDescription), chance, 1, 10,
                value -> update(target, s -> s.set(MiningStat.DROP_CHANCE_BONUS, Math.round(value * 100) / 10000.0)), self));
        numberStat(gui, player, target, set, 3, 5, MiningStat.DROP_ROLLS_BONUS, Material.HOPPER, rollsDescription, 1, 1, self);

        if (target.item() != null) {
            ItemStack item = player.getInventory().getItemInMainHand();
            ItemStats.ItemType type = ItemStats.getType(item);
            gui.setItem(3, 7, cycleButton(Material.ARMOR_STAND, MessageUtils.format(itemTypeName), MessageUtils.format(itemTypeDescription),
                    type.name().toLowerCase(Locale.ROOT), () -> {
                        ItemStack current = player.getInventory().getItemInMainHand();
                        ItemStats.ItemType[] types = ItemStats.ItemType.values();
                        ItemStats.setType(current, types[(type.ordinal() + 1) % types.length]);
                        player.getInventory().setItemInMainHand(current);
                        self.run();
                    }));
            gui.setItem(4, 5, Btn.of(item).lore(Component.empty()).lore(previewLore).build());
        }

        gui.setItem(3, 8, Btn.of(Material.BARRIER, clearName).lore(clearLore)
                .onClick(event -> {
                    target.write().accept(new StatSet());
                    self.run();
                })
                .build());

        gui.open(player);
    }

    private void numberStat(Gui gui, Player player, Target target, StatSet set, int row, int col, MiningStat stat,
                            Material icon, ConfigData<String> description, double small, double big, Runnable self) {
        boolean own = set.has(stat);
        double value = own ? set.number(stat) : target.defaults().number(stat);
        Component desc = MessageUtils.format(description);
        if (!own && target.item() != null && target.defaults().has(stat)) {
            desc = desc.append(Component.text(" ")).append(MessageUtils.format(inherited));
        }
        gui.setItem(row, col, numberButton(player, icon, Component.text(stat.getDisplayName()), desc, value, small, big,
                newValue -> update(target, s -> s.set(stat, Math.max(stat == MiningStat.MINING_SPEED ? 0 : -100_000, Math.round(newValue * 100) / 100.0))),
                self));
    }

    private void flagStat(Gui gui, Target target, StatSet set, int row, int col, MiningStat stat, ConfigData<String> description) {
        new ToggleButton(gui, row, col, Component.text(stat.getDisplayName()), MessageUtils.format(description),
                () -> set.flag(stat),
                value -> {
                    set.set(stat, value ? Boolean.TRUE : null);
                    update(target, s -> s.set(stat, value ? Boolean.TRUE : null));
                }, null).render();
    }

    private void update(Target target, Consumer<StatSet> change) {
        StatSet set = target.read().get();
        change.accept(set);
        target.write().accept(set);
    }

    @Nullable
    private static String nextTool(@Nullable String current) {
        String[] tools = MiningStat.TOOL_TYPES;
        if (current == null) return tools[0];
        for (int i = 0; i < tools.length; i++) {
            if (tools[i].equalsIgnoreCase(current)) return tools[(i + 1) % tools.length];
        }
        return tools[0];
    }
}
