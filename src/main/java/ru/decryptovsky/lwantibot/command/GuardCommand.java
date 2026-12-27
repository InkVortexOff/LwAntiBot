package ru.decryptovsky.lwantibot.command;

import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabExecutor;
import ru.decryptovsky.lwantibot.LwAntiBot;

import java.util.List;
import java.util.Locale;

public final class GuardCommand implements TabExecutor {

    private final LwAntiBot plugin;

    public GuardCommand(LwAntiBot plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!sender.hasPermission("lwab.admin")) {
            plugin.messages().send(sender, "no-permission");
            return true;
        }

        if (args.length == 0) {
            plugin.messages().send(sender, "usage");
            return true;
        }

        switch (args[0].toLowerCase(Locale.ROOT)) {
            case "status" -> status(sender);
            case "reload" -> reload(sender);
            case "unban" -> unban(sender, args);
            case "protocol" -> protocol(sender);
            default -> plugin.messages().send(sender, "usage");
        }

        return true;
    }

    private void status(CommandSender sender) {
        plugin.messages().send(sender, "status-header");
        plugin.messages().send(sender, "status-connections",
                "count", Integer.toString(plugin.guard().activeConnections()));
        plugin.messages().send(sender, "status-bans",
                "count", Integer.toString(plugin.guard().activeBans()));
        plugin.messages().send(sender, "status-captchas",
                "count", Integer.toString(plugin.captcha().active()));
        plugin.messages().send(sender, "status-pings",
                "count", Integer.toString(plugin.pings().rate()));

        if (plugin.protocol() != null && plugin.protocol().active()) {
            plugin.messages().send(sender, "status-protocol",
                    "count", Integer.toString(plugin.protocol().dropped()),
                    "handshake", Integer.toString(plugin.protocol().handshakeDrops()),
                    "packets", Integer.toString(plugin.protocol().packetDrops()),
                    "brand", Integer.toString(plugin.protocol().brandDrops()));
        }
    }

    private void protocol(CommandSender sender) {
        if (plugin.protocol() == null || !plugin.protocol().active()) {
            plugin.messages().send(sender, "protocol-missing");
            return;
        }

        plugin.messages().send(sender, "protocol-active");
        plugin.messages().send(sender, "protocol-drops",
                "count", Integer.toString(plugin.protocol().dropped()),
                "handshake", Integer.toString(plugin.protocol().handshakeDrops()),
                "packets", Integer.toString(plugin.protocol().packetDrops()),
                "brand", Integer.toString(plugin.protocol().brandDrops()),
                "status", Integer.toString(plugin.protocol().statusDrops()));
    }

    private void reload(CommandSender sender) {
        plugin.reloadPlugin();
        plugin.messages().send(sender, "reload");
    }

    private void unban(CommandSender sender, String[] args) {
        if (args.length != 2) {
            plugin.messages().send(sender, "usage");
            return;
        }

        if (!plugin.guard().unban(args[1])) {
            plugin.messages().send(sender, "unban-missing", "ip", args[1]);
            return;
        }

        plugin.messages().send(sender, "unban-success", "ip", args[1]);
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        if (args.length == 1) {
            String prefix = args[0].toLowerCase(Locale.ROOT);
            return List.of("status", "reload", "unban", "protocol").stream()
                    .filter(option -> option.startsWith(prefix))
                    .toList();
        }

        return List.of();
    }
}
