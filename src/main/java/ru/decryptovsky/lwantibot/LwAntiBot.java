package ru.decryptovsky.lwantibot;

import net.kyori.adventure.text.minimessage.MiniMessage;
import org.bukkit.Bukkit;
import org.bukkit.command.PluginCommand;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.java.JavaPlugin;
import ru.decryptovsky.lwantibot.command.GuardCommand;
import ru.decryptovsky.lwantibot.config.Messages;
import ru.decryptovsky.lwantibot.config.Settings;
import ru.decryptovsky.lwantibot.console.ConsoleFilter;
import ru.decryptovsky.lwantibot.core.PingCheck;
import ru.decryptovsky.lwantibot.guard.CaptchaService;
import ru.decryptovsky.lwantibot.guard.GuardService;
import ru.decryptovsky.lwantibot.listener.ClientBrandListener;
import ru.decryptovsky.lwantibot.listener.ConnectionListener;
import ru.decryptovsky.lwantibot.listener.PingListener;
import ru.decryptovsky.lwantibot.protocol.ProtocolHook;
import ru.decryptovsky.lwantibot.storage.BanStorage;
import ru.decryptovsky.lwantibot.storage.BanStorageFactory;
import ru.decryptovsky.lwantibot.util.Text;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.List;

public final class LwAntiBot extends JavaPlugin {

    private static final String GRADIENT_FROM = "#FF5F6D";
    private static final String GRADIENT_TO = "#FFC371";

    private static final List<String> BANNER = List.of(
            "█     █   █  ███  █   █ █████ █████ ████   ███  █████",
            "█     █   █ █   █ ██  █   █     █   █   █ █   █   █  ",
            "█     █ █ █ █████ █ █ █   █     █   ████  █   █   █  ",
            "█     ██ ██ █   █ █  ██   █     █   █   █ █   █   █  ",
            "█████ █   █ █   █ █   █   █   █████ ████   ███    █  "
    );

    private static final String SHUTDOWN_MESSAGE =
            "<gray>⎰ <gradient:#FF5F6D:#FFC371><bold>LwAntiBot</bold></gradient> <gray>⎱</gray> <red>● Плагин успешно деактивирован!</red>";

    private final MiniMessage miniMessage = MiniMessage.miniMessage();

    private Settings settings;
    private Messages messages;
    private GuardService guard;
    private CaptchaService captcha;
    private PingListener pings;
    private PingCheck pingCheck;
    private ConsoleFilter consoleFilter;
    private BanStorage storage;
    private ProtocolHook protocol;

    @Override
    public void onEnable() {
        saveDefaultConfig();
        migrateConfig();

        settings = new Settings(this);
        settings.reload();
        messages = new Messages(this);
        pingCheck = new PingCheck(System::currentTimeMillis, settings.ipCacheSize);

        storage = BanStorageFactory.create(this);

        try {
            storage.init();
        } catch (Exception exception) {
            getLogger().severe("Не удалось инициализировать хранилище банов: " + exception.getMessage());
            getServer().getPluginManager().disablePlugin(this);
            return;
        }

        guard = new GuardService(this, storage);
        guard.load();
        captcha = new CaptchaService(this);
        pings = new PingListener(this);

        captcha.load();

        GuardCommand command = new GuardCommand(this);
        PluginCommand pluginCommand = getCommand("lwab");

        if (pluginCommand == null) {
            getLogger().severe("Команда /lwab не зарегистрирована в plugin.yml");
            getServer().getPluginManager().disablePlugin(this);
            return;
        }

        pluginCommand.setExecutor(command);
        pluginCommand.setTabCompleter(command);

        getServer().getPluginManager().registerEvents(new ConnectionListener(this), this);
        getServer().getPluginManager().registerEvents(new ClientBrandListener(this), this);
        getServer().getPluginManager().registerEvents(captcha, this);
        getServer().getPluginManager().registerEvents(pings, this);

        startProtocol();

        guard.start();
        Bukkit.getScheduler().runTaskTimer(this, () -> {
            pings.cleanup();
            pingCheck.cleanup(900_000L, 86_400_000L);
        }, 1200L, 1200L);

        installConsoleFilter();
        printStartup();
    }

    @Override
    public void onDisable() {
        if (protocol != null) {
            protocol.stop();
        }

        if (consoleFilter != null) {
            consoleFilter.close();
        }

        if (captcha != null) {
            captcha.save();
        }

        if (guard != null) {
            guard.shutdown();
        }
    }

    public void reloadPlugin() {
        reloadConfig();
        settings.reload();
        messages.clearCache();
        installConsoleFilter();

        startProtocol();
    }

    private void startProtocol() {
        if (protocol == null) {
            if (getServer().getPluginManager().getPlugin("ProtocolLib") == null) {
                return;
            }

            protocol = new ProtocolHook(this);
        }

        protocol.start();
    }

    public void debug(String message) {
        if (!settings.debug) {
            return;
        }

        Bukkit.getConsoleSender().sendMessage("[LwAntiBot][LwDebug] " + message);
    }

    private void installConsoleFilter() {
        if (consoleFilter != null) {
            consoleFilter.close();
            consoleFilter = null;
        }

        if (!settings.consoleFilterEnabled || settings.consoleFilterPatterns.isEmpty()) {
            return;
        }

        ConsoleFilter filter = new ConsoleFilter(() -> settings.consoleFilterPatterns);

        if (filter.install()) {
            consoleFilter = filter;
            getLogger().info("Фильтр консоли активен: " + settings.consoleFilterPatterns.size() + " шаблон(ов)");
        } else {
            getLogger().warning("Не удалось установить фильтр консоли");
        }
    }

    private void migrateConfig() {
        try (InputStream stream = getResource("config.yml")) {
            if (stream == null) {
                return;
            }

            YamlConfiguration defaults = YamlConfiguration.loadConfiguration(
                    new InputStreamReader(stream, StandardCharsets.UTF_8));

            boolean changed = false;

            for (String key : defaults.getKeys(true)) {
                if (defaults.isConfigurationSection(key) || getConfig().isSet(key)) {
                    continue;
                }

                getConfig().set(key, defaults.get(key));
                changed = true;
            }

            if (changed) {
                saveConfig();
            }
        } catch (IOException exception) {
            getLogger().warning("Не удалось дополнить config.yml новыми ключами: " + exception.getMessage());
        }
    }

    private void printStartup() {
        for (String line : BANNER) {
            getServer().getConsoleSender().sendMessage(
                    Text.parse("<gradient:" + GRADIENT_FROM + ":" + GRADIENT_TO + ">" + line + "</gradient>")
            );
        }

        getServer().getConsoleSender().sendMessage(miniMessage.deserialize(""));
        getServer().getConsoleSender().sendMessage(miniMessage.deserialize(
                info("<green>● Плагин был успешно активирован!</green>")));
        getServer().getConsoleSender().sendMessage(miniMessage.deserialize(
                info("<aqua>● Разработчик: decryptovsky</aqua>")));
        getServer().getConsoleSender().sendMessage(miniMessage.deserialize(
                info("<yellow>● Версия плагина: " + getPluginMeta().getVersion() + "</yellow>")));
        getServer().getConsoleSender().sendMessage(miniMessage.deserialize(
                info("<light_purple>● Хранилище банов: <white>"
                        + getConfig().getString("storage.type", "sqlite") + "</white>, капча раз в <white>"
                        + settings.captchaIntervalMinutes + " мин</white></light_purple>")));
        getServer().getConsoleSender().sendMessage(miniMessage.deserialize(
                info("<light_purple>● MOTD-check: " + (settings.motdCheckEnabled ? "<green>вкл" : "<gray>выкл")
                        + "</gray>, brand-детект: " + (settings.clientBrandEnabled ? "<green>вкл" : "<gray>выкл")
                        + "</light_purple>")));
        getServer().getConsoleSender().sendMessage(miniMessage.deserialize(
                info("<light_purple>● ProtocolLib-модуль: "
                        + (protocol != null && protocol.active() ? "<green>вкл" : "<gray>выкл")
                        + "</light_purple>")));

        getLogger().info("Запуск плагина...");
        getLogger().info("Защита активна");
    }

    private String info(String text) {
        return "<gray>⎰ <gradient:" + GRADIENT_FROM + ":" + GRADIENT_TO
                + "><bold>LwAntiBot</bold></gradient> <gray>⎱</gray> " + text;
    }

    public Settings settings() {
        return settings;
    }

    public Messages messages() {
        return messages;
    }

    public GuardService guard() {
        return guard;
    }

    public CaptchaService captcha() {
        return captcha;
    }

    public PingListener pings() {
        return pings;
    }

    public PingCheck pingCheck() {
        return pingCheck;
    }

    public ProtocolHook protocol() {
        return protocol;
    }
}
