package ru.decryptovsky.lwantibot.listener;

import net.kyori.adventure.text.Component;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.AsyncPlayerPreLoginEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerLoginEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import ru.decryptovsky.lwantibot.LwAntiBot;
import ru.decryptovsky.lwantibot.core.IpKeys;
import ru.decryptovsky.lwantibot.guard.GuardService;
import ru.decryptovsky.lwantibot.util.TimeFormat;

import java.net.InetAddress;

public final class ConnectionListener implements Listener {

    private final LwAntiBot plugin;

    public ConnectionListener(LwAntiBot plugin) {
        this.plugin = plugin;
    }

    @EventHandler(priority = EventPriority.LOWEST)
    public void onPreLogin(AsyncPlayerPreLoginEvent event) {
        InetAddress address = event.getAddress();
        String ip = address == null ? "unknown" : address.getHostAddress();
        long ipKey = IpKeys.of(address);

        GuardService guard = plugin.guard();
        GuardService.Ban ban = guard.ban(ip);

        if (ban != null) {
            event.disallow(AsyncPlayerPreLoginEvent.Result.KICK_OTHER,
                    plugin.messages().message("kick-banned", "time", TimeFormat.human(ban.remainingSeconds())));
            return;
        }

        long cooldown = guard.reconnectRemaining(ipKey);

        if (cooldown > 0) {
            guard.punish(ip);
            event.disallow(AsyncPlayerPreLoginEvent.Result.KICK_OTHER, blockedMessage(ip, "kick-cooldown", cooldown));
            return;
        }

        if (!guard.hasSlot(ipKey)) {
            guard.punish(ip);
            event.disallow(AsyncPlayerPreLoginEvent.Result.KICK_OTHER, blockedMessage(ip, "kick-ip-limit", 0));
            return;
        }

        if (plugin.settings().motdCheckEnabled
                && !plugin.pingCheck().isTrusted(ipKey, plugin.settings().motdTrustMinutes)
                && !plugin.pingCheck().hasRecentPing(ipKey, plugin.settings().motdWindowSeconds)) {
            event.disallow(AsyncPlayerPreLoginEvent.Result.KICK_OTHER,
                    plugin.messages().message("kick-motd"));
            return;
        }

        if (!guard.tryAdmit()) {
            event.disallow(AsyncPlayerPreLoginEvent.Result.KICK_OTHER,
                    plugin.messages().message("kick-busy",
                            "time", TimeFormat.human(plugin.settings().retrySeconds)));
            return;
        }

        guard.connect(ipKey);
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onLogin(PlayerLoginEvent event) {
        if (event.getResult() == PlayerLoginEvent.Result.ALLOWED) {
            return;
        }

        plugin.guard().disconnect(IpKeys.of(event.getAddress()));
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        Player player = event.getPlayer();

        if (player.getAddress() == null || player.getAddress().getAddress() == null) {
            return;
        }

        plugin.pingCheck().trust(IpKeys.of(player.getAddress().getAddress()));
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        Player player = event.getPlayer();

        if (player.getAddress() == null || player.getAddress().getAddress() == null) {
            return;
        }

        plugin.guard().disconnect(IpKeys.of(player.getAddress().getAddress()));
    }

    private Component blockedMessage(String ip, String key, long seconds) {
        GuardService.Ban ban = plugin.guard().ban(ip);

        if (ban != null) {
            return plugin.messages().message("kick-banned",
                    "time", TimeFormat.human(ban.remainingSeconds()));
        }

        return plugin.messages().message(key, "time", TimeFormat.human(seconds));
    }
}
