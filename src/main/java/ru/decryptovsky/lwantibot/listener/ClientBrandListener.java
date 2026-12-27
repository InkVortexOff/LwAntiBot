package ru.decryptovsky.lwantibot.listener;

import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import ru.decryptovsky.lwantibot.LwAntiBot;
import ru.decryptovsky.lwantibot.config.Settings;
import ru.decryptovsky.lwantibot.core.ClientBrandPolicy;

public final class ClientBrandListener implements Listener {

    private final LwAntiBot plugin;
    private final ClientBrandPolicy policy = new ClientBrandPolicy();

    public ClientBrandListener(LwAntiBot plugin) {
        this.plugin = plugin;
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onJoin(PlayerJoinEvent event) {
        if (!plugin.settings().clientBrandEnabled) {
            return;
        }

        Player player = event.getPlayer();
        Bukkit.getScheduler().runTaskLater(plugin, () -> check(player), 1L);
    }

    private void check(Player player) {
        if (!player.isOnline() || !plugin.settings().clientBrandEnabled) {
            return;
        }

        if (player.hasPermission("lwab.brand.bypass")) {
            return;
        }

        Settings settings = plugin.settings();
        String brand = player.getClientBrandName();

        boolean blocked = policy.blocked(
                brand,
                settings.clientBrandMode,
                settings.clientBrandBlacklist,
                settings.clientBrandWhitelist,
                settings.clientBrandAllowEmpty);

        if (!blocked) {
            return;
        }

        String display = brand == null || brand.isBlank() ? "unknown" : brand;
        plugin.debug("Клиент " + display + " заблокирован у " + player.getName());

        if (settings.clientBrandBan && player.getAddress() != null && player.getAddress().getAddress() != null) {
            plugin.guard().punish(player.getAddress().getAddress().getHostAddress());
        }

        Component message = plugin.messages().message("kick-brand", "brand", display);
        player.kick(message);
    }
}
