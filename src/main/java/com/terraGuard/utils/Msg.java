package com.terraGuard.utils;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

public class Msg {

    private static final MiniMessage MM = MiniMessage.miniMessage();

    // Earth colour palette using MiniMessage tags
    private static final String PREFIX = "<dark_green>[<green><bold>🌍 Terra</bold></green><dark_green>]</dark_green> ";
    private static final String SUCCESS = "<green>✔ ";
    private static final String ERROR   = "<red>✖ ";
    private static final String INFO    = "<gold>◆ ";
    private static final String WARN    = "<yellow>⚠ ";

    public static void send(CommandSender sender, String miniMessage) {
        sender.sendMessage(MM.deserialize(PREFIX + miniMessage));
    }

    public static void success(CommandSender sender, String text) {
        sender.sendMessage(MM.deserialize(PREFIX + SUCCESS + "<green>" + text));
    }

    public static void error(CommandSender sender, String text) {
        sender.sendMessage(MM.deserialize(PREFIX + ERROR + "<red>" + text));
    }

    public static void info(CommandSender sender, String text) {
        sender.sendMessage(MM.deserialize(PREFIX + INFO + "<gold>" + text));
    }

    public static void warn(CommandSender sender, String text) {
        sender.sendMessage(MM.deserialize(PREFIX + WARN + "<yellow>" + text));
    }

    public static void header(CommandSender sender, String title) {
        sender.sendMessage(MM.deserialize(
            "<dark_green>━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━"
        ));
        sender.sendMessage(MM.deserialize(
            "          <green><bold>🌍 " + title + "</bold></green>"
        ));
        sender.sendMessage(MM.deserialize(
            "<dark_green>━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━"
        ));
    }

    public static void divider(CommandSender sender) {
        sender.sendMessage(MM.deserialize(
            "<dark_green>─────────────────────────────────────"
        ));
    }

    public static Component parse(String miniMessage) {
        return MM.deserialize(miniMessage);
    }
}
