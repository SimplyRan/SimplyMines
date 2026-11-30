package me.simplyran.simplymines.commands.subcommands;

import me.simplyran.simplymines.commands.CommandText;
import me.simplyran.simplymines.commands.SubCommand;
import me.simplyran.simplymines.factories.ConfigFactory;
import me.simplyran.simplymines.managers.ConfigManager;
import me.simplyran.simplymines.managers.MineManager;
import me.simplyran.simplymines.mining.MiningModule;
import me.simplyran.simplymines.objects.BasicMine;
import me.simplyran.simplymines.objects.ConfigData;
import me.simplyran.simplymines.utils.MessageUtils;
import org.bukkit.command.CommandSender;
import org.jetbrains.annotations.NotNull;

import java.util.List;
import java.util.Locale;

/** /sm regen &lt;mine&gt; [now|clear]: shows, restores or forgets a mine's waiting regenerations. */
public class RegenSubCommand implements SubCommand {

    private final MineManager mineManager;
    private final MiningModule mining;

    private final ConfigData<String> status = ConfigFactory.newConfigData(
            "messages.regen.status", "<#ffd166>SimplyMines <dark_gray>» <#8b9bb4>Mine <white><mine> <#8b9bb4>has <white><count> <#8b9bb4>block(s) waiting to regenerate. Next in <white><next>s<#8b9bb4>.");
    private final ConfigData<String> restored = ConfigFactory.newConfigData(
            "messages.regen.restored", "<#ffd166>SimplyMines <dark_gray>» <#7bd88f>Regenerated <white><count> <#7bd88f>block(s) in <white><mine><#7bd88f>.");
    private final ConfigData<String> cleared = ConfigFactory.newConfigData(
            "messages.regen.cleared", "<#ffd166>SimplyMines <dark_gray>» <#7bd88f>Forgot <white><count> <#7bd88f>waiting block(s) in <white><mine><#7bd88f>; they come back at the next reset.");

    public RegenSubCommand(@NotNull MineManager mineManager, @NotNull ConfigManager configManager, @NotNull MiningModule mining) {
        this.mineManager = mineManager;
        this.mining = mining;
        for (ConfigData<String> data : List.of(status, restored, cleared)) configManager.registerLang(data);
    }

    @Override
    public String getName() {
        return "regen";
    }

    @Override
    public String getPermission() {
        return "simplymines.regen";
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
        if (args.length == 2) return tabcomplete();
        if (args.length == 3) return List.of("now", "clear");
        return List.of();
    }

    @Override
    public void preform(@NotNull CommandSender sender, @NotNull String[] args, String mainCommandName) {
        if (args.length < 2) {
            CommandText.sendUsage(sender, mainCommandName, getName());
            return;
        }
        BasicMine mine = mineManager.getMine(args[1]);
        if (mine == null) {
            sender.sendMessage(MessageUtils.format(sender, CommandText.MINE_NOT_FOUND, "mine", args[1]));
            return;
        }

        String action = args.length >= 3 ? args[2].toLowerCase(Locale.ROOT) : "status";
        switch (action) {
            case "now" -> {
                int count = mining.getRegen().regenerateNow(mine);
                mineManager.saveMineAsync(mine);
                sender.sendMessage(MessageUtils.format(sender, restored, "count", String.valueOf(count), "mine", mine.getName()));
            }
            case "clear" -> {
                int count = mining.getRegen().clear(mine);
                mineManager.saveMineAsync(mine);
                sender.sendMessage(MessageUtils.format(sender, cleared, "count", String.valueOf(count), "mine", mine.getName()));
            }
            default -> sender.sendMessage(MessageUtils.format(sender, status,
                    "mine", mine.getName(),
                    "count", String.valueOf(mine.getPendingRegens().size()),
                    "next", String.valueOf(Math.max(0, mining.getRegen().secondsUntilNext(mine)))));
        }
    }
}
