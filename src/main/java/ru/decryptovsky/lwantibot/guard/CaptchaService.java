package ru.decryptovsky.lwantibot.guard;

import io.papermc.paper.event.player.AsyncChatEvent;
import org.bukkit.Bukkit;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.event.player.PlayerCommandPreprocessEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import org.bukkit.scheduler.BukkitTask;
import ru.decryptovsky.lwantibot.LwAntiBot;
import ru.decryptovsky.lwantibot.config.Settings;
import ru.decryptovsky.lwantibot.core.CaptchaPolicy;

import java.io.File;
import java.io.IOException;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

public final class CaptchaService implements Listener {

    public static final class Holder implements InventoryHolder {
        private final int green;

        public Holder(int green) {
            this.green = green;
        }

        public int green() {
            return green;
        }

        @Override
        public Inventory getInventory() {
            return null;
        }
    }

    private static final class Session {
        private final BukkitTask task;

        private Session(BukkitTask task) {
            this.task = task;
        }
    }

    private final LwAntiBot plugin;
    private final File file;
    private final CaptchaPolicy policy = new CaptchaPolicy();
    private final Map<UUID, Session> sessions = new HashMap<>();
    private final Map<UUID, Integer> closes = new HashMap<>();
    private final Map<UUID, Long> passed = new HashMap<>();

    public CaptchaService(LwAntiBot plugin) {
        this.plugin = plugin;
        this.file = new File(plugin.getDataFolder(), "captcha-data.yml");
    }

    public void load() {
        YamlConfiguration data = YamlConfiguration.loadConfiguration(file);
        passed.clear();

        for (String key : data.getKeys(false)) {
            try {
                passed.put(UUID.fromString(key), parseMillis(data.getString(key, "")));
            } catch (IllegalArgumentException ignored) {
            }
        }
    }

    public void save() {
        YamlConfiguration data = new YamlConfiguration();
        passed.forEach((uuid, millis) -> data.set(uuid.toString(), millis));

        try {
            data.save(file);
        } catch (IOException exception) {
            plugin.getLogger().warning("Не удалось сохранить captcha-data.yml: " + exception.getMessage());
        }
    }

    public boolean requires(Player player) {
        Long lastPass = passed.get(player.getUniqueId());
        return policy.requires(
                plugin.settings().captchaEnabled,
                player.hasPermission("lwab.captcha.bypass"),
                lastPass == null ? 0L : lastPass,
                System.currentTimeMillis(),
                plugin.settings().captchaIntervalMinutes);
    }

    public void start(Player player) {
        if (!player.isOnline() || sessions.containsKey(player.getUniqueId()) || !requires(player)) {
            return;
        }

        open(player);
    }

    private void open(Player player) {
        Settings settings = plugin.settings();
        int size = settings.captchaSize;
        int green = settings.captchaGreenSlot >= 0 && settings.captchaGreenSlot < size
                ? settings.captchaGreenSlot
                : ThreadLocalRandom.current().nextInt(size);

        Inventory inventory = Bukkit.createInventory(new Holder(green), size,
                plugin.messages().path("settings.captcha.title"));

        ItemStack red = new ItemStack(settings.captchaRedMaterial);
        ItemStack greenItem = new ItemStack(settings.captchaGreenMaterial);

        for (int slot = 0; slot < size; slot++) {
            inventory.setItem(slot, slot == green ? greenItem : red);
        }

        BukkitTask task = Bukkit.getScheduler().runTaskLater(plugin,
                () -> fail(player, "kick-captcha-timeout"),
                settings.captchaTimeoutSeconds * 20L);

        sessions.put(player.getUniqueId(), new Session(task));
        player.openInventory(inventory);
    }

    private void success(Player player) {
        Session session = sessions.remove(player.getUniqueId());

        if (session != null) {
            session.task.cancel();
        }

        closes.remove(player.getUniqueId());
        passed.put(player.getUniqueId(), System.currentTimeMillis());
        save();
        player.closeInventory();
        player.sendMessage(plugin.messages().message("captcha-success"));
    }

    private void fail(Player player, String messageKey) {
        Session session = sessions.remove(player.getUniqueId());

        if (session != null) {
            session.task.cancel();
        }

        closes.remove(player.getUniqueId());

        if (player.getAddress() != null && player.getAddress().getAddress() != null) {
            plugin.guard().punish(player.getAddress().getAddress().getHostAddress());
        }

        if (player.isOnline()) {
            player.kick(plugin.messages().message(messageKey));
        }
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        Player player = event.getPlayer();
        Bukkit.getScheduler().runTask(plugin, () -> start(player));
    }

    @EventHandler(priority = EventPriority.LOWEST)
    public void onClick(InventoryClickEvent event) {
        if (!(event.getView().getTopInventory().getHolder() instanceof Holder holder)) {
            return;
        }

        event.setCancelled(true);

        if (!(event.getWhoClicked() instanceof Player player)) {
            return;
        }

        if (!sessions.containsKey(player.getUniqueId())) {
            return;
        }

        if (event.getRawSlot() == holder.green()) {
            success(player);
            return;
        }

        fail(player, "kick-captcha-failed");
    }

    @EventHandler
    public void onClose(InventoryCloseEvent event) {
        if (!(event.getPlayer() instanceof Player player)) {
            return;
        }

        Session session = sessions.remove(player.getUniqueId());

        if (session == null) {
            return;
        }

        session.task.cancel();
        int count = closes.merge(player.getUniqueId(), 1, Integer::sum);

        if (count >= plugin.settings().captchaMaxCloses) {
            fail(player, "kick-captcha-failed");
            return;
        }

        Bukkit.getScheduler().runTask(plugin, () -> {
            if (player.isOnline() && !sessions.containsKey(player.getUniqueId())) {
                open(player);
            }
        });
    }

    @EventHandler(priority = EventPriority.LOWEST)
    public void onChat(AsyncChatEvent event) {
        if (sessions.containsKey(event.getPlayer().getUniqueId())) {
            event.setCancelled(true);
            event.getPlayer().sendMessage(plugin.messages().message("captcha-blocked-chat"));
        }
    }

    @EventHandler(priority = EventPriority.LOWEST)
    public void onCommand(PlayerCommandPreprocessEvent event) {
        if (sessions.containsKey(event.getPlayer().getUniqueId())) {
            event.setCancelled(true);
            event.getPlayer().sendMessage(plugin.messages().message("captcha-blocked-chat"));
        }
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        Session session = sessions.remove(event.getPlayer().getUniqueId());

        if (session != null) {
            session.task.cancel();
        }

        closes.remove(event.getPlayer().getUniqueId());
    }

    public int active() {
        return sessions.size();
    }

    public Set<UUID> pending() {
        return new HashSet<>(sessions.keySet());
    }

    private static long parseMillis(String raw) {
        if (raw == null || raw.isBlank()) {
            return 0L;
        }

        try {
            return Long.parseLong(raw.trim());
        } catch (NumberFormatException ignored) {
        }

        try {
            return LocalDate.parse(raw.trim())
                    .atStartOfDay(ZoneId.systemDefault())
                    .toInstant()
                    .toEpochMilli();
        } catch (Exception ignored) {
            return 0L;
        }
    }
}
