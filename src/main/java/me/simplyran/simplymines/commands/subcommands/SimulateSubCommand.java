package me.simplyran.simplymines.commands.subcommands;

import me.simplyran.simplymines.commands.CommandText;
import me.simplyran.simplymines.commands.SubCommand;
import me.simplyran.simplymines.factories.ConfigFactory;
import me.simplyran.simplymines.managers.ConfigManager;
import me.simplyran.simplymines.managers.MineManager;
import me.simplyran.simplymines.mining.DropSimulation;
import me.simplyran.simplymines.mining.MiningModule;
import me.simplyran.simplymines.objects.BasicMine;
import me.simplyran.simplymines.objects.ConfigData;
import me.simplyran.simplymines.stats.MiningStats;
import me.simplyran.simplymines.utils.MessageUtils;
import org.bukkit.Bukkit;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

import java.util.List;
import java.util.Map;

/** /sm simulate &lt;mine&gt; &lt;block&gt; &lt;times&gt; [player]: rolls a block's drops without giving anything. */
public class SimulateSubCommand implements SubCommand {

    private final MineManager mineManager;
    private final MiningModule mining;

    private final ConfigData<String> header = ConfigFactory.newConfigData(
            "messages.simulate.header", "<#ffd166>SimplyMines <dark_gray>» <#8b9bb4>Drops of <white><block> <#8b9bb4>in <white><mine> <#8b9bb4>over <white><times> <#8b9bb4>breaks:");
    private final ConfigData<String> line = ConfigFactory.newConfigData(
            "messages.simulate.line", " <dark_gray>▸ <white><item><#8b9bb4>: <white><total> <dark_gray>(<#8b9bb4><average> per break<dark_gray>)");
    private final ConfigData<String> none = ConfigFactory.newConfigData(
            "messages.simulate.none", " <dark_gray>▸ <#8b9bb4>Nothing dropped. Does this block have Item Drop actions?");

    public SimulateSubCommand(@NotNull MineManager mineManager, @NotNull ConfigManager configManager, @NotNull MiningModule mining) {
        this.mineManager = mineManager;
        this.mining = mining;
        for (ConfigData<String> data : List.of(header, line, none)) configManager.registerLang(data);
    }

    @Override
    public String getName() {
        return "simulate";
    }

    @Override
    public String getPermission() {
        return "simplymines.simulate";
    }

    @Override
    public boolean isPlayerOnly() {
        return false;
    }

    @Override
    public List<String> tabcomplete() {
        return mineManager.getMinesNames().stream().toList();
    }

    @Override
    public List<String> tabcomplete(@NotNull CommandSender sender, @NotNull String[] args) {
        return switch (args.length) {
            case 2 -> tabcomplete();
            case 3 -> {
                BasicMine mine = mineManager.getMine(args[1]);
                yield mine == null ? List.of() : mine.getMaterials().stream().map(Map.Entry::getKey).toList();
            }
            case 4 -> List.of("100", "1000", "10000");
            case 5 -> Bukkit.getOnlinePlayers().stream().map(Player::getName).toList();
            default -> List.of();
        };
    }

    @Override
    public void preform(@NotNull CommandSender sender, @NotNull String[] args, String mainCommandName) {
        if (args.length < 4) {
            CommandText.sendUsage(sender, mainCommandName, getName());
            return;
        }
        BasicMine mine = mineManager.getMine(args[1]);
        if (mine == null) {
            sender.sendMessage(MessageUtils.format(sender, CommandText.MINE_NOT_FOUND, "mine", args[1]));
            return;
        }
        int times;
        try {
            times = Math.clamp(Integer.parseInt(args[3]), 1, 100_000);
        } catch (NumberFormatException e) {
            CommandText.sendUsage(sender, mainCommandName, getName());
            return;
        }

        Player statsFrom = args.length >= 5 ? Bukkit.getPlayerExact(args[4]) : (sender instanceof Player p ? p : null);
        MiningStats stats = statsFrom == null ? new MiningStats() : mining.getStats().calculate(statsFrom);

        DropSimulation result = DropSimulation.run(mine, args[2], stats, times);
        sender.sendMessage(MessageUtils.format(sender, header, "block", args[2], "mine", mine.getName(), "times", String.valueOf(times)));
        if (result.totals().isEmpty()) {
            sender.sendMessage(MessageUtils.format(sender, none));
            return;
        }
        for (DropSimulation.Total total : result.totals()) {
            sender.sendMessage(MessageUtils.format(sender, line,
                    "item", total.name(),
                    "total", String.valueOf(total.amount()),
                    "average", MiningStats.format((double) total.amount() / times)));
        }
    }
}
