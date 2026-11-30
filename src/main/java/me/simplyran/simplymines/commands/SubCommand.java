package me.simplyran.simplymines.commands;

import org.bukkit.command.CommandSender;
import org.jetbrains.annotations.NotNull;

import java.util.List;

public interface SubCommand {

    String getName();

    String getPermission();

    boolean isPlayerOnly();

    List<String> tabcomplete();

    /** Suggestions for this sender; override to hide entries the sender can't use. */
    default List<String> tabcomplete(@NotNull CommandSender sender) {
        return tabcomplete();
    }

    /**
     * Suggestions for the argument being typed. {@code args[0]} is the subcommand itself, so
     * {@code args.length == 2} is its first argument. By default only the first argument is completed.
     */
    default List<String> tabcomplete(@NotNull CommandSender sender, @NotNull String[] args) {
        return args.length == 2 ? tabcomplete(sender) : List.of();
    }

    void preform(@NotNull CommandSender sender, @NotNull String[] args, String mainCommandName);



}
