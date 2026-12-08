package me.simplyran.simplymines.commands.subcommands;

import me.simplyran.simplymines.commands.SubCommand;
import me.simplyran.simplymines.factories.ConfigFactory;
import me.simplyran.simplymines.gui.frontend.MenuRouter;
import me.simplyran.simplymines.gui.frontend.MenuStyle;
import me.simplyran.simplymines.managers.ConfigManager;
import me.simplyran.simplymines.managers.GuiManager;
import me.simplyran.simplymines.objects.ConfigData;
import me.simplyran.simplymines.utils.MessageUtils;
import me.simplyran.simplymines.utils.Permissions;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

import java.util.Arrays;
import java.util.List;

public class GuiSubCommand implements SubCommand {

    private final GuiManager guiManager;

    private final ConfigData<String> setCanvas = ConfigFactory.newConfigData(
            "messages.gui-canvas", "<#ffd166>SimplyMines <dark_gray>» <#7bd88f>Menus now open in the animated Canvas style.");
    private final ConfigData<String> setClassic = ConfigFactory.newConfigData(
            "messages.gui-classic", "<#ffd166>SimplyMines <dark_gray>» <#7bd88f>Menus now open in the classic chest style.");
    private final ConfigData<String> canvasUnavailable = ConfigFactory.newConfigData(
            "messages.gui-canvas-unavailable", "<#ffd166>SimplyMines <dark_gray>» <#8b9bb4>Canvas menus aren't available on this server, so the classic menus keep opening.");
    private final ConfigData<String> unknownStyle = ConfigFactory.newConfigData(
            "messages.gui-unknown", "<#ffd166>SimplyMines <dark_gray>» <#ef6f6c>Unknown style <white><input></white>. Use canvas or classic.");

    public GuiSubCommand(@NotNull ConfigManager configManager, @NotNull GuiManager guiManager) {
        this.guiManager = guiManager;
        for (ConfigData<String> data : List.of(setCanvas, setClassic, canvasUnavailable, unknownStyle)) {
            configManager.registerLang(data);
        }
    }

    @Override
    public String getName() {
        return "gui";
    }

    @Override
    public String getPermission() {
        return Permissions.GUI;
    }

    @Override
    public boolean isPlayerOnly() {
        return true;
    }

    @Override
    public List<String> tabcomplete() {
        return Arrays.stream(MenuStyle.values()).map(MenuStyle::id).toList();
    }

    @Override
    public void preform(@NotNull CommandSender sender, @NotNull String[] args, String mainCommandName) {
        Player player = (Player) sender;
        MenuRouter menus = guiManager.getMenus();

        MenuStyle style;
        if (args.length < 2) {
            style = menus.style(player) == MenuStyle.CANVAS ? MenuStyle.CLASSIC : MenuStyle.CANVAS;
        } else {
            style = MenuStyle.byId(args[1]);
            if (style == null) {
                sender.sendMessage(MessageUtils.format(sender, unknownStyle, "input", args[1]));
                return;
            }
        }

        menus.setStyle(player, style);
        sender.sendMessage(MessageUtils.format(sender, style == MenuStyle.CLASSIC ? setClassic : setCanvas));
        if (style == MenuStyle.CANVAS && !menus.isCanvasAvailable()) {
            sender.sendMessage(MessageUtils.format(sender, canvasUnavailable));
        }
    }
}
