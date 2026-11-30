package me.simplyran.simplymines.commands.subcommands;

import me.simplyran.simplymines.commands.CommandText;
import me.simplyran.simplymines.commands.SubCommand;
import me.simplyran.simplymines.managers.ConfigManager;
import me.simplyran.simplymines.managers.GuiManager;
import me.simplyran.simplymines.managers.MineManager;
import me.simplyran.simplymines.objects.BasicMine;
import me.simplyran.simplymines.objects.ConfigData;
import me.simplyran.simplymines.factories.ConfigFactory;
import me.simplyran.simplymines.utils.MessageUtils;
import org.bukkit.Location;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.jspecify.annotations.NonNull;

import java.util.List;

public class TeleportSubCommand implements SubCommand {

    private final MineManager mineManager;
    private final GuiManager guiManager;

    private final ConfigData<String> noPermissionTeleport = ConfigFactory.newConfigData(
            "messages.no-permission-teleport", "<#ffd166>SimplyMines <dark_gray>» <#ef6f6c>You do not have permission to teleport to mines.");
    private final ConfigData<String> noTeleportLocation = ConfigFactory.newConfigData(
            "messages.no-teleport-location", "<#ffd166>SimplyMines <dark_gray>» <#ef6f6c>Mine <white><mine> <#ef6f6c>has no teleport point set.");
    private final ConfigData<String> mineTeleported = ConfigFactory.newConfigData(
            "messages.mine-teleported", "<#ffd166>SimplyMines <dark_gray>» <#7bd88f>Teleported to <white><mine><#7bd88f>.");

    private final ConfigData<String> noTeleportableMines = ConfigFactory.newConfigData(
            "messages.no-teleportable-mines", "<#ffd166>SimplyMines <dark_gray>» <#ef6f6c>There are no mines you can teleport to.");

    public TeleportSubCommand(@NotNull MineManager mineManager, @NotNull ConfigManager configManager, @NotNull GuiManager guiManager) {
        this.mineManager = mineManager;
        this.guiManager = guiManager;
        configManager.registerLang(noTeleportableMines);
        configManager.registerLang(noPermissionTeleport);
        configManager.registerLang(noTeleportLocation);
        configManager.registerLang(mineTeleported);
    }

    @Override
    public String getName() {
        return "teleport";
    }

    @Override
    public String getPermission() {
        return "simplymines.teleport";
    }

    @Override
    public boolean isPlayerOnly() {
        return true;
    }

    @Override
    public List<String> tabcomplete() {
        return mineManager.getMinesNames().stream().toList();
    }

    @Override
    public List<String> tabcomplete(@NotNull CommandSender sender) {
        return mineManager.getMines().stream()
                .filter(mine -> canTeleport(sender, mine))
                .map(BasicMine::getName)
                .toList();
    }

    private boolean canTeleport(@NotNull CommandSender sender, @NotNull BasicMine mine) {
        String node = getPermission() + ".";
        return sender.hasPermission(node + mine.getName())
                || sender.hasPermission(node + mine.getName().toLowerCase(java.util.Locale.ROOT));
    }


    @Override
    public void preform(@NotNull CommandSender sender, @NonNull @NotNull String[] args, String mainCommandName) {

        Player player = (Player) sender;

        if (args.length < 2) {
            if (!guiManager.getMineTeleportGUI().open(player)) {
                sender.sendMessage(MessageUtils.format(sender, noTeleportableMines));
            }
            return;
        }

        String mineName = args[1];

        BasicMine mine = mineManager.getMine(mineName);
        if (mine == null) {
            sender.sendMessage(MessageUtils.format(sender, CommandText.MINE_NOT_FOUND, "mine", mineName));
            return;
        }
        if (!canTeleport(player, mine)) {
            sender.sendMessage(MessageUtils.format(sender, noPermissionTeleport));
            return;
        }
        mineName = mine.getName();
        Location teleportLocation = mine.getTeleportTarget();
        if (teleportLocation == null) {
            sender.sendMessage(MessageUtils.format(sender, noTeleportLocation, "mine", mineName));
            return;
        }
        player.teleport(teleportLocation);
        sender.sendMessage(MessageUtils.format(sender, mineTeleported, "mine", mineName));

    }
}
