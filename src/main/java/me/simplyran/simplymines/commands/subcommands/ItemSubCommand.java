package me.simplyran.simplymines.commands.subcommands;

import me.simplyran.simplymines.commands.CommandText;
import me.simplyran.simplymines.commands.SubCommand;
import me.simplyran.simplymines.factories.ConfigFactory;
import me.simplyran.simplymines.managers.ConfigManager;
import me.simplyran.simplymines.managers.GuiManager;
import me.simplyran.simplymines.mining.MiningModule;
import me.simplyran.simplymines.objects.ConfigData;
import me.simplyran.simplymines.stats.ItemStats;
import me.simplyran.simplymines.stats.MiningStat;
import me.simplyran.simplymines.stats.MiningStats;
import me.simplyran.simplymines.stats.StatSet;
import me.simplyran.simplymines.utils.MessageUtils;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;

import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * /sm item opens the Tool Stats menu for the held item. The text forms are shortcuts:
 * set &lt;stat&gt; &lt;value&gt;, type &lt;tool|armor|offhand|accessory&gt;, clear [stat] and info.
 */
public class ItemSubCommand implements SubCommand {

    private final GuiManager guiManager;

    private final ConfigData<String> mustHold = ConfigFactory.newConfigData(
            "messages.item.must-hold", "<#ffd166>SimplyMines <dark_gray>» <#ef6f6c>Hold the item you want to edit.");
    private final ConfigData<String> unknownStat = ConfigFactory.newConfigData(
            "messages.item.unknown-stat", "<#ffd166>SimplyMines <dark_gray>» <#ef6f6c>Unknown stat <white><stat><#ef6f6c>.");
    private final ConfigData<String> invalidValue = ConfigFactory.newConfigData(
            "messages.item.invalid-value", "<#ffd166>SimplyMines <dark_gray>» <#ef6f6c>Invalid value <white><value><#ef6f6c>.");
    private final ConfigData<String> statSet = ConfigFactory.newConfigData(
            "messages.item.stat-set", "<#ffd166>SimplyMines <dark_gray>» <#7bd88f>Set <white><stat> <#7bd88f>to <white><value><#7bd88f>.");
    private final ConfigData<String> statCleared = ConfigFactory.newConfigData(
            "messages.item.stat-cleared", "<#ffd166>SimplyMines <dark_gray>» <#7bd88f>Cleared <white><stat><#7bd88f>.");
    private final ConfigData<String> typeSet = ConfigFactory.newConfigData(
            "messages.item.type-set", "<#ffd166>SimplyMines <dark_gray>» <#7bd88f>Item type set to <white><type><#7bd88f>.");
    private final ConfigData<String> infoHeader = ConfigFactory.newConfigData(
            "messages.item.info-header", "<#ffd166>SimplyMines <dark_gray>» <#8b9bb4>Stats on this item <dark_gray>(type: <white><type><dark_gray>)");
    private final ConfigData<String> infoLine = ConfigFactory.newConfigData(
            "messages.item.info-line", " <dark_gray>▸ <#8b9bb4><stat>: <white><value>");
    private final ConfigData<String> infoEmpty = ConfigFactory.newConfigData(
            "messages.item.info-empty", " <dark_gray>▸ <#8b9bb4>No stats set; the material's defaults from tools.yml apply.");

    public ItemSubCommand(@NotNull ConfigManager configManager, @NotNull GuiManager guiManager, @NotNull MiningModule mining) {
        this.guiManager = guiManager;
        for (ConfigData<String> data : List.of(mustHold, unknownStat, invalidValue, statSet, statCleared, typeSet, infoHeader, infoLine, infoEmpty)) {
            configManager.registerLang(data);
        }
    }

    @Override
    public String getName() {
        return "item";
    }

    @Override
    public String getPermission() {
        return "simplymines.item";
    }

    @Override
    public boolean isPlayerOnly() {
        return true;
    }

    @Override
    public List<String> tabcomplete() {
        return List.of("set", "type", "clear", "info");
    }

    @Override
    public List<String> tabcomplete(@NotNull CommandSender sender, @NotNull String[] args) {
        if (args.length == 2) return tabcomplete();
        String action = args[1].toLowerCase(Locale.ROOT);
        if (args.length == 3 && (action.equals("set") || action.equals("clear"))) {
            return Arrays.stream(MiningStat.values()).map(MiningStat::getId).toList();
        }
        if (args.length == 3 && action.equals("type")) {
            return Arrays.stream(ItemStats.ItemType.values()).map(t -> t.name().toLowerCase(Locale.ROOT)).toList();
        }
        if (args.length == 4 && action.equals("set")) {
            MiningStat stat = MiningStat.byId(args[2]);
            if (stat == null) return List.of();
            return switch (stat.getKind()) {
                case FLAG -> List.of("true", "false");
                case TEXT -> List.of(MiningStat.TOOL_TYPES);
                case NUMBER -> List.of("10", "50", "100");
            };
        }
        return List.of();
    }

    @Override
    public void preform(@NotNull CommandSender sender, @NotNull String[] args, String mainCommandName) {
        Player player = (Player) sender;
        ItemStack held = player.getInventory().getItemInMainHand();
        if (held.isEmpty()) {
            player.sendMessage(MessageUtils.format(player, mustHold));
            return;
        }

        if (args.length < 2) {
            guiManager.getToolStatsGUI().openForHeld(player);
            return;
        }

        switch (args[1].toLowerCase(Locale.ROOT)) {
            case "set" -> set(player, held, args, mainCommandName);
            case "type" -> type(player, held, args, mainCommandName);
            case "clear" -> clear(player, held, args);
            case "info" -> info(player, held);
            default -> CommandText.sendUsage(player, mainCommandName, getName());
        }
    }

    private void set(Player player, ItemStack held, String[] args, String label) {
        if (args.length < 4) {
            CommandText.sendUsage(player, label, getName());
            return;
        }
        MiningStat stat = MiningStat.byId(args[2]);
        if (stat == null) {
            player.sendMessage(MessageUtils.format(player, unknownStat, "stat", args[2]));
            return;
        }
        StatSet set = ItemStats.read(held);
        try {
            if (stat.getKind() == MiningStat.Kind.FLAG && !args[3].equalsIgnoreCase("true") && !args[3].equalsIgnoreCase("false")) {
                throw new NumberFormatException();
            }
            set.set(stat, stat.getKind() == MiningStat.Kind.NUMBER ? (Object) Double.parseDouble(args[3]) : args[3]);
        } catch (NumberFormatException e) {
            player.sendMessage(MessageUtils.format(player, invalidValue, "value", args[3]));
            return;
        }
        ItemStats.write(held, set);
        player.sendMessage(MessageUtils.format(player, statSet, "stat", stat.getDisplayName(), "value", args[3]));
    }

    private void type(Player player, ItemStack held, String[] args, String label) {
        ItemStats.ItemType type = args.length < 3 ? null : ItemStats.ItemType.byName(args[2]);
        if (type == null) {
            CommandText.sendUsage(player, label, getName());
            return;
        }
        ItemStats.setType(held, type);
        player.sendMessage(MessageUtils.format(player, typeSet, "type", type.name().toLowerCase(Locale.ROOT)));
    }

    private void clear(Player player, ItemStack held, String[] args) {
        StatSet set = ItemStats.read(held);
        String label;
        if (args.length >= 3) {
            MiningStat stat = MiningStat.byId(args[2]);
            if (stat == null) {
                player.sendMessage(MessageUtils.format(player, unknownStat, "stat", args[2]));
                return;
            }
            set.remove(stat);
            label = stat.getDisplayName();
        } else {
            set = new StatSet();
            label = "all stats";
        }
        ItemStats.write(held, set);
        player.sendMessage(MessageUtils.format(player, statCleared, "stat", label));
    }

    private void info(Player player, ItemStack held) {
        StatSet set = ItemStats.read(held);
        player.sendMessage(MessageUtils.format(player, infoHeader, "type", ItemStats.getType(held).name().toLowerCase(Locale.ROOT)));
        if (set.isEmpty()) {
            player.sendMessage(MessageUtils.format(player, infoEmpty));
            return;
        }
        for (Map.Entry<MiningStat, Object> entry : set.asMap().entrySet()) {
            Object value = entry.getValue();
            String text = value instanceof Number n ? MiningStats.format(n.doubleValue()) : String.valueOf(value);
            player.sendMessage(MessageUtils.format(player, infoLine, "stat", entry.getKey().getDisplayName(), "value", text));
        }
    }
}
