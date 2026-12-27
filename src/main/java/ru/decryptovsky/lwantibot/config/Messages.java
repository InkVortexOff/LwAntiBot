package ru.decryptovsky.lwantibot.config;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;
import org.bukkit.command.CommandSender;
import org.bukkit.configuration.file.FileConfiguration;
import ru.decryptovsky.lwantibot.LwAntiBot;
import ru.decryptovsky.lwantibot.util.Text;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public final class Messages {

    private final LwAntiBot plugin;
    private final Map<String, Component> cache = new ConcurrentHashMap<>();
    private volatile Component prefixCache;

    public Messages(LwAntiBot plugin) {
        this.plugin = plugin;
    }

    public void clearCache() {
        cache.clear();
        prefixCache = null;
    }

    private FileConfiguration config() {
        return plugin.getConfig();
    }

    public String raw(String key) {
        String value = config().getString("messages." + key);
        return value == null ? "<red>Отсутствует сообщение: " + key : value;
    }

    public Component prefix() {
        Component cached = prefixCache;

        if (cached == null) {
            cached = Text.parse(raw("prefix"));
            prefixCache = cached;
        }

        return cached;
    }

    public Component parsed(String rawText, String... placeholders) {
        if (placeholders.length < 2) {
            return Text.parse(rawText);
        }

        List<TagResolver> resolvers = new ArrayList<>();

        for (int index = 0; index + 1 < placeholders.length; index += 2) {
            resolvers.add(Placeholder.unparsed(placeholders[index], placeholders[index + 1]));
        }

        return Text.parse(rawText, resolvers.toArray(TagResolver[]::new));
    }

    public Component path(String path, String... placeholders) {
        return parsed(config().getString(path, "<red>Отсутствует: " + path), placeholders);
    }

    public Component component(String key, String... placeholders) {
        if (placeholders.length < 2) {
            return cache.computeIfAbsent(key, ignored -> parsed(raw(key)));
        }

        return parsed(raw(key), placeholders);
    }

    public Component message(String key, String... placeholders) {
        return prefix().append(component(key, placeholders));
    }

    public void send(CommandSender sender, String key, String... placeholders) {
        sender.sendMessage(message(key, placeholders));
    }
}
