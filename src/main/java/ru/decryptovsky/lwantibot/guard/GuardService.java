package ru.decryptovsky.lwantibot.guard;

import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitTask;
import ru.decryptovsky.lwantibot.LwAntiBot;
import ru.decryptovsky.lwantibot.core.AdmissionLimiter;
import ru.decryptovsky.lwantibot.core.BanPolicy;
import ru.decryptovsky.lwantibot.core.ConnectionRegistry;
import ru.decryptovsky.lwantibot.core.IpKeys;
import ru.decryptovsky.lwantibot.storage.BanEntry;
import ru.decryptovsky.lwantibot.storage.BanStorage;
import ru.decryptovsky.lwantibot.util.TimeFormat;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.TimeUnit;

public final class GuardService {

    private static final int MAX_BANS = 100_000;

    public record Ban(long until, int level) {
        public long remainingSeconds() {
            return Math.max(0, (until - System.currentTimeMillis()) / 1000L);
        }
    }

    private final LwAntiBot plugin;
    private final BanStorage storage;
    private final ConnectionRegistry connections;
    private final AdmissionLimiter admissions;
    private final BanPolicy policy;
    private final Map<String, Ban> bans = new ConcurrentHashMap<>();
    private final Map<String, Integer> violations = new ConcurrentHashMap<>();
    private final ExecutorService writer = Executors.newSingleThreadExecutor(runnable -> {
        Thread thread = new Thread(runnable, "LwAntiBot-Bans");
        thread.setDaemon(true);
        return thread;
    });
    private BukkitTask cleanupTask;

    public GuardService(LwAntiBot plugin, BanStorage storage) {
        this.plugin = plugin;
        this.storage = storage;
        this.connections = new ConnectionRegistry(
                () -> plugin.settings().reconnectCooldownSeconds,
                System::currentTimeMillis,
                plugin.settings().ipCacheSize);
        this.admissions = new AdmissionLimiter(
                () -> plugin.settings().maxJoinsPerSecond,
                System::currentTimeMillis);
        this.policy = new BanPolicy(
                () -> plugin.settings().banDurations,
                () -> plugin.settings().violationsBeforeBan);
    }

    public void load() {
        bans.clear();
        violations.clear();

        long now = System.currentTimeMillis();

        for (Map.Entry<String, BanEntry> entry : storage.loadBans().entrySet()) {
            if (entry.getValue().until() > now) {
                bans.put(entry.getKey(), new Ban(entry.getValue().until(), entry.getValue().level()));
            } else {
                persist(() -> storage.deleteBan(entry.getKey()));
            }
        }

        violations.putAll(storage.loadViolations());
    }

    public void start() {
        stop();
        cleanupTask = Bukkit.getScheduler().runTaskTimer(plugin, this::cleanup, 1200L, 1200L);
    }

    public void stop() {
        if (cleanupTask != null) {
            cleanupTask.cancel();
            cleanupTask = null;
        }
    }

    public boolean tryAdmit() {
        return admissions.tryAdmit();
    }

    public boolean hasSlot(long ipKey) {
        return connections.hasSlot(ipKey, plugin.settings().maxConnections);
    }

    public int count(long ipKey) {
        return connections.count(ipKey);
    }

    public void connect(long ipKey) {
        connections.connect(ipKey);
    }

    public void disconnect(long ipKey) {
        connections.disconnect(ipKey);
    }

    public long reconnectRemaining(long ipKey) {
        return connections.reconnectRemaining(ipKey);
    }

    public Ban ban(String ip) {
        Ban ban = bans.get(ip);

        if (ban == null) {
            return null;
        }

        if (ban.until() <= System.currentTimeMillis()) {
            bans.remove(ip);
            return null;
        }

        return ban;
    }

    public void punish(String ip) {
        if (ip == null) {
            return;
        }

        int count = violations.merge(ip, 1, Integer::sum);
        long seconds = policy.banDurationSeconds(count);

        if (seconds <= 0) {
            persist(() -> storage.saveViolation(ip, count));
            return;
        }

        Ban ban = new Ban(System.currentTimeMillis() + seconds * 1000L, policy.level(count));
        bans.put(ip, ban);
        trimBans();
        persist(() -> {
            storage.saveViolation(ip, count);
            storage.saveBan(ip, ban.until(), ban.level());
        });

        plugin.debug("IP " + ip + " забанен на " + seconds + " сек");
        kickSameIp(ip, ban);
    }

    private void trimBans() {
        if (bans.size() <= MAX_BANS) {
            return;
        }

        Iterator<String> iterator = bans.keySet().iterator();

        while (bans.size() > MAX_BANS && iterator.hasNext()) {
            String ip = iterator.next();
            iterator.remove();
            persist(() -> storage.deleteBan(ip));
        }
    }

    private void kickSameIp(String ip, Ban ban) {
        if (!plugin.settings().banKickSameIp) {
            return;
        }

        Runnable task = () -> {
            List<Player> victims = new ArrayList<>();

            for (Player player : Bukkit.getOnlinePlayers()) {
                if (player.getAddress() == null || player.getAddress().getAddress() == null) {
                    continue;
                }

                if (ip.equals(player.getAddress().getAddress().getHostAddress())) {
                    victims.add(player);
                }
            }

            for (Player player : victims) {
                player.kick(plugin.messages().message("kick-banned",
                        "time", TimeFormat.human(ban.remainingSeconds())));
            }
        };

        if (Bukkit.isPrimaryThread()) {
            task.run();
        } else {
            Bukkit.getScheduler().runTask(plugin, task);
        }
    }

    public boolean unban(String ip) {
        violations.remove(ip);
        boolean removed = bans.remove(ip) != null;
        persist(() -> {
            storage.deleteBan(ip);
            storage.deleteViolation(ip);
        });
        return removed;
    }

    public int activeBans() {
        bans.entrySet().removeIf(entry -> entry.getValue().until() <= System.currentTimeMillis());
        return bans.size();
    }

    public int activeConnections() {
        return connections.active();
    }

    public void cleanup() {
        Map<Long, Integer> snapshot = new HashMap<>();

        for (Player player : Bukkit.getOnlinePlayers()) {
            if (player.getAddress() == null || player.getAddress().getAddress() == null) {
                continue;
            }

            snapshot.merge(IpKeys.of(player.getAddress().getAddress()), 1, Integer::sum);
        }

        connections.rebuild(snapshot);

        long now = System.currentTimeMillis();

        for (String ip : new ArrayList<>(bans.keySet())) {
            Ban ban = bans.get(ip);

            if (ban != null && ban.until() <= now) {
                bans.remove(ip);
                persist(() -> storage.deleteBan(ip));
            }
        }
    }

    public void shutdown() {
        stop();
        writer.shutdown();

        try {
            writer.awaitTermination(5, TimeUnit.SECONDS);
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
        }

        storage.close();
    }

    private void persist(Runnable task) {
        try {
            writer.execute(task);
        } catch (RejectedExecutionException ignored) {
        }
    }
}
