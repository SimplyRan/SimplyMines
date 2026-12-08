package me.simplyran.simplymines.commands.subcommands;

import me.simplyran.simplymines.commands.SubCommand;
import me.simplyran.simplymines.factories.ConfigFactory;
import me.simplyran.simplymines.managers.ConfigManager;
import me.simplyran.simplymines.managers.GuiManager;
import me.simplyran.simplymines.mining.MiningModule;
import me.simplyran.simplymines.objects.ConfigData;
import me.simplyran.simplymines.stats.MiningStat;
import me.simplyran.simplymines.stats.MiningStats;
import me.simplyran.simplymines.utils.MessageUtils;
import org.bukkit.Bukkit;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

import java.util.List;

/** /sm stats [player]: opens the stats menu for players, prints the stats for the console. */
public class StatsSubCommand implements SubCommand {

    private final GuiManager guiManager;
    private final MiningModule mining;

    private final ConfigData<String> playerNotFound = ConfigFactory.newConfigData(
            "messages.stats.player-not-found", "<#ffd166>SimplyMines <dark_gray>» <#ef6f6c>Player <white><player> <#ef6f6c>is not online.");
    private final ConfigData<String> noPermissionOthers = ConfigFactory.newConfigData(
            "messages.stats.no-permission-others", "<#ffd166>SimplyMines <dark_gray>» <#ef6f6c>You can only see your own stats.");
    private final ConfigData<String> header = ConfigFactory.newConfigData(
            "messages.stats.header", "<#ffd166>SimplyMines <dark_gray>» <#8b9bb4>Mining stats of <white><player>");
    private final ConfigData<String> line = ConfigFactory.newConfigData(
            "messages.stats.line", " <dark_gray>▸ <#8b9bb4><stat>: <white><value>");

    public StatsSubCommand(@NotNull ConfigManager configManager, @NotNull GuiManager guiManager, @NotNull MiningModule mining) {
        this.guiManager = guiManager;
        this.mining = mining;
        for (ConfigData<String> data : List.of(playerNotFound, noPermissionOthers, header, line)) configManager.registerLang(data);
    }

    @Override
    public String getName() {
        return "stats";
    }

    @Override
    public String getPermission() {
        return "simplymines.stats";
    }

    @Override
    public boolean isPlayerOnly() {
        return false;
    }

    @Override
    public List<String> tabcomplete() {
        return Bukkit.getOnlinePlayers().stream().map(Player::getName).toList();
    }

    @Override
    public List<String> tabcomplete(@NotNull CommandSender sender) {
        return sender.hasPermission("simplymines.stats.others") ? tabcomplete() : List.of();
    }

    @Override
    public void preform(@NotNull CommandSender sender, @NotNull String[] args, String mainCommandName) {
        Player target;
        if (args.length >= 2) {
            target = Bukkit.getPlayerExact(args[1]);
            if (target == null) {
                sender.sendMessage(MessageUtils.format(sender, playerNotFound, "player", args[1]));
                return;
            }
            if (target != sender && !sender.hasPermission("simplymines.stats.others")) {
                sender.sendMessage(MessageUtils.format(sender, noPermissionOthers));
                return;
            }
        } else if (sender instanceof Player player) {
            target = player;
        } else {
            sender.sendMessage(MessageUtils.format(sender, playerNotFound, "player", "?"));
            return;
        }

        if (sender instanceof Player viewer) {
            guiManager.getMenus().openPlayerStats(viewer, target);
            return;
        }

        MiningStats stats = mining.getStats().calculate(target);
        sender.sendMessage(MessageUtils.format(sender, header, "player", target.getName()));
        for (MiningStat stat : MiningStat.values()) {
            sender.sendMessage(MessageUtils.format(sender, line, "stat", stat.getDisplayName(), "value", stats.display(stat)));
        }
    }
}
