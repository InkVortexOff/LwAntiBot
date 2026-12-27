package ru.decryptovsky.lwantibot.config;

import org.bukkit.Material;
import org.bukkit.configuration.file.FileConfiguration;
import ru.decryptovsky.lwantibot.LwAntiBot;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public final class Settings {

    private final LwAntiBot plugin;

    public boolean debug = false;
    public int ipCacheSize = 16384;
    public int maxJoinsPerSecond = 5;
    public int retrySeconds = 5;
    public int maxConnections = 3;
    public int reconnectCooldownSeconds = 10;
    public int violationsBeforeBan = 1;
    public List<Integer> banDurations = List.of(60, 3600, 86400);
    public boolean banKickSameIp = true;
    public boolean captchaEnabled = true;
    public int captchaIntervalMinutes = 60;
    public int captchaTimeoutSeconds = 30;
    public int captchaMaxCloses = 3;
    public int captchaSize = 27;
    public int captchaGreenSlot = -1;
    public Material captchaGreenMaterial = Material.GREEN_STAINED_GLASS_PANE;
    public Material captchaRedMaterial = Material.RED_STAINED_GLASS_PANE;
    public String captchaTitle = "<gradient:#34D399:#22D3EE><bold>Проверка на бота</bold></gradient>";
    public boolean pingEnabled = true;
    public int pingPerIpPerMinute = 30;
    public int pingGlobalPerSecond = 100;
    public String pingBusyMotd = "Слишком много запросов";
    public boolean motdCheckEnabled = false;
    public int motdWindowSeconds = 300;
    public int motdTrustMinutes = 1440;
    public boolean clientBrandEnabled = true;
    public String clientBrandMode = "blacklist";
    public List<String> clientBrandBlacklist = List.of();
    public List<String> clientBrandWhitelist = List.of();
    public boolean clientBrandAllowEmpty = true;
    public boolean clientBrandBan = false;
    public boolean consoleFilterEnabled = true;
    public List<String> consoleFilterPatterns = List.of();
    public boolean protocolEnabled = true;
    public int protocolMinVersion = 0;
    public int protocolMaxVersion = 2000;
    public int hostnameMaxLength = 255;
    public boolean hostnameAllowEmpty = true;
    public boolean nicknameValidation = false;
    public String nicknamePattern = "^[A-Za-z0-9_]{3,16}$";
    public boolean earlyBrandCheck = true;
    public boolean settingsPacketCheck = false;
    public int settingsPacketTimeoutTicks = 200;
    public boolean packetLimitsEnabled = false;
    public int movementLimit = 60;
    public int animationLimit = 30;
    public int inventoryLimit = 40;
    public int chatLimit = 12;
    public int tabLimit = 10;
    public int packetKickViolations = 40;
    public int statusGlobalLimit = 200;

    public Settings(LwAntiBot plugin) {
        this.plugin = plugin;
    }

    public void reload() {
        FileConfiguration config = plugin.getConfig();

        debug = config.getBoolean("settings.debug", false);
        ipCacheSize = Math.max(256, config.getInt("settings.performance.ip-cache-size", 16384));
        maxJoinsPerSecond = Math.max(1, config.getInt("settings.queue.max-joins-per-second", 5));
        retrySeconds = Math.max(1, config.getInt("settings.queue.retry-seconds", 5));
        maxConnections = Math.max(1, config.getInt("settings.per-ip.max-connections", 3));
        reconnectCooldownSeconds = Math.max(0, config.getInt("settings.reconnect.cooldown-seconds", 10));
        violationsBeforeBan = Math.max(1, config.getInt("settings.bans.violations-before-ban", 1));
        banKickSameIp = config.getBoolean("settings.bans.kick-same-ip", true);

        banDurations = new ArrayList<>();

        for (int duration : config.getIntegerList("settings.bans.durations-seconds")) {
            if (duration > 0) {
                banDurations.add(duration);
            }
        }

        if (banDurations.isEmpty()) {
            banDurations = List.of(60, 3600, 86400);
        }

        captchaEnabled = config.getBoolean("settings.captcha.enabled", true);
        captchaIntervalMinutes = Math.max(1, config.getInt("settings.captcha.interval-minutes", 60));
        captchaTimeoutSeconds = Math.max(5, config.getInt("settings.captcha.timeout-seconds", 30));
        captchaMaxCloses = Math.max(1, config.getInt("settings.captcha.max-closes", 3));
        captchaSize = Math.max(9, Math.min(54, config.getInt("settings.captcha.size", 27)));
        captchaSize = captchaSize / 9 * 9;
        captchaGreenSlot = config.getInt("settings.captcha.green-slot", -1);
        captchaGreenMaterial = material(config.getString("settings.captcha.item-green", "GREEN_STAINED_GLASS_PANE"),
                Material.GREEN_STAINED_GLASS_PANE);
        captchaRedMaterial = material(config.getString("settings.captcha.item-red", "RED_STAINED_GLASS_PANE"),
                Material.RED_STAINED_GLASS_PANE);
        captchaTitle = config.getString("settings.captcha.title", captchaTitle);

        pingEnabled = config.getBoolean("settings.ping.enabled", true);
        pingPerIpPerMinute = Math.max(1, config.getInt("settings.ping.per-ip-per-minute", 30));
        pingGlobalPerSecond = Math.max(1, config.getInt("settings.ping.global-per-second", 100));
        pingBusyMotd = config.getString("settings.ping.busy-motd", "Слишком много запросов");

        motdCheckEnabled = config.getBoolean("motd-check.enabled", false);
        motdWindowSeconds = Math.max(30, config.getInt("motd-check.window-seconds", 300));
        motdTrustMinutes = Math.max(1, config.getInt("motd-check.trust-minutes", 1440));

        clientBrandEnabled = config.getBoolean("client-brand.enabled", true);
        clientBrandMode = config.getString("client-brand.mode", "blacklist");
        clientBrandBlacklist = new ArrayList<>(config.getStringList("client-brand.blacklist"));
        clientBrandWhitelist = new ArrayList<>(config.getStringList("client-brand.whitelist"));
        clientBrandAllowEmpty = config.getBoolean("client-brand.allow-empty", true);
        clientBrandBan = config.getBoolean("client-brand.ban", false);

        consoleFilterEnabled = config.getBoolean("console-filter.enabled", true);
        consoleFilterPatterns = new ArrayList<>(config.getStringList("console-filter.patterns"));

        protocolEnabled = config.getBoolean("protocol.enabled", true);
        protocolMinVersion = config.getInt("protocol.handshake.min-version", 0);
        protocolMaxVersion = config.getInt("protocol.handshake.max-version", 2000);
        hostnameMaxLength = Math.max(1, config.getInt("protocol.handshake.max-hostname-length", 255));
        hostnameAllowEmpty = config.getBoolean("protocol.handshake.allow-empty-hostname", true);
        nicknameValidation = config.getBoolean("protocol.nickname.enabled", false);
        nicknamePattern = config.getString("protocol.nickname.pattern", "^[A-Za-z0-9_]{3,16}$");
        earlyBrandCheck = config.getBoolean("protocol.brand.early", true);
        settingsPacketCheck = config.getBoolean("protocol.settings-packet.enabled", false);
        settingsPacketTimeoutTicks = Math.max(20, config.getInt("protocol.settings-packet.timeout-ticks", 200));
        packetLimitsEnabled = config.getBoolean("protocol.packet-limits.enabled", false);
        movementLimit = Math.max(1, config.getInt("protocol.packet-limits.limits.movement", 60));
        animationLimit = Math.max(1, config.getInt("protocol.packet-limits.limits.animation", 30));
        inventoryLimit = Math.max(1, config.getInt("protocol.packet-limits.limits.inventory", 40));
        chatLimit = Math.max(1, config.getInt("protocol.packet-limits.limits.chat", 12));
        tabLimit = Math.max(1, config.getInt("protocol.packet-limits.limits.tab-complete", 10));
        packetKickViolations = Math.max(1, config.getInt("protocol.packet-limits.kick-after-violations", 40));
        statusGlobalLimit = Math.max(1, config.getInt("protocol.status.global-limit-per-second", 200));
    }

    private static Material material(String name, Material fallback) {
        if (name == null) {
            return fallback;
        }

        Material parsed = Material.matchMaterial(name.toUpperCase(Locale.ROOT));
        return parsed == null ? fallback : parsed;
    }
}
