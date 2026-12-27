package ru.decryptovsky.lwantibot.listener;

import com.destroystokyo.paper.event.server.PaperServerListPingEvent;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import ru.decryptovsky.lwantibot.LwAntiBot;
import ru.decryptovsky.lwantibot.core.IpKeys;
import ru.decryptovsky.lwantibot.core.PingLimiter;

import java.net.InetAddress;

public final class PingListener implements Listener {

    private final LwAntiBot plugin;
    private final PingLimiter limiter;

    public PingListener(LwAntiBot plugin) {
        this.plugin = plugin;
        this.limiter = new PingLimiter(
                () -> plugin.settings().pingPerIpPerMinute,
                () -> plugin.settings().pingGlobalPerSecond,
                System::currentTimeMillis,
                plugin.settings().ipCacheSize);
    }

    @EventHandler(priority = EventPriority.LOWEST)
    public void onPing(PaperServerListPingEvent event) {
        InetAddress address = event.getAddress();
        long ipKey = IpKeys.of(address);

        plugin.pingCheck().recordPing(ipKey);

        if (!plugin.settings().pingEnabled) {
            return;
        }

        if (limiter.allow(ipKey)) {
            return;
        }

        event.setMotd(plugin.settings().pingBusyMotd);
        event.setNumPlayers(0);
    }

    public int rate() {
        return limiter.globalRate();
    }

    public void cleanup() {
        limiter.cleanup();
    }
}
