package ru.decryptovsky.lwantibot.protocol;

import com.comphenix.protocol.PacketType;
import com.comphenix.protocol.ProtocolLibrary;
import com.comphenix.protocol.ProtocolManager;
import com.comphenix.protocol.events.ListenerPriority;
import com.comphenix.protocol.events.PacketAdapter;
import com.comphenix.protocol.events.PacketContainer;
import com.comphenix.protocol.events.PacketEvent;
import com.comphenix.protocol.reflect.StructureModifier;
import com.comphenix.protocol.wrappers.CustomPacketPayloadWrapper;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.HandlerList;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import ru.decryptovsky.lwantibot.LwAntiBot;
import ru.decryptovsky.lwantibot.config.Settings;
import ru.decryptovsky.lwantibot.core.BrandPayload;
import ru.decryptovsky.lwantibot.core.ClientBrandPolicy;
import ru.decryptovsky.lwantibot.core.HandshakePolicy;
import ru.decryptovsky.lwantibot.core.PacketCounters;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;

public final class ProtocolHook implements Listener {

    private static final class LimitTypes {

        private static final PacketType[] ALL = {
                PacketType.Play.Client.POSITION,
                PacketType.Play.Client.POSITION_LOOK,
                PacketType.Play.Client.LOOK,
                PacketType.Play.Client.FLYING,
                PacketType.Play.Client.ARM_ANIMATION,
                PacketType.Play.Client.ENTITY_ACTION,
                PacketType.Play.Client.WINDOW_CLICK,
                PacketType.Play.Client.CLOSE_WINDOW,
                PacketType.Play.Client.CHAT,
                PacketType.Play.Client.CHAT_COMMAND,
                PacketType.Play.Client.TAB_COMPLETE,
        };
    }


    private final LwAntiBot plugin;
    private final ClientBrandPolicy brandPolicy = new ClientBrandPolicy();
    private final List<PacketAdapter> adapters = new ArrayList<>();
    private final Map<UUID, PacketCounters> counters = new ConcurrentHashMap<>();
    private final Set<UUID> settingsReceived = ConcurrentHashMap.newKeySet();
    private final Set<UUID> kicked = ConcurrentHashMap.newKeySet();
    private final AtomicInteger handshakeDrops = new AtomicInteger();
    private final AtomicInteger nicknameDrops = new AtomicInteger();
    private final AtomicInteger statusDrops = new AtomicInteger();
    private final AtomicInteger packetDrops = new AtomicInteger();
    private final AtomicInteger brandDrops = new AtomicInteger();
    private final AtomicLong statusWindow = new AtomicLong();
    private final AtomicInteger statusCounter = new AtomicInteger();
    private HandshakePolicy handshakePolicy;
    private boolean active;

    public ProtocolHook(LwAntiBot plugin) {
        this.plugin = plugin;
    }

    public boolean active() {
        return active;
    }

    public int dropped() {
        return handshakeDrops.get() + nicknameDrops.get() + statusDrops.get()
                + packetDrops.get() + brandDrops.get();
    }

    public int brandDrops() {
        return brandDrops.get();
    }

    public int handshakeDrops() {
        return handshakeDrops.get() + nicknameDrops.get();
    }

    public int packetDrops() {
        return packetDrops.get();
    }

    public int statusDrops() {
        return statusDrops.get();
    }

    public void start() {
        stop();

        Settings settings = plugin.settings();

        if (!settings.protocolEnabled) {
            plugin.debug("ProtocolLib-модуль выключен в конфиге");
            return;
        }

        if (Bukkit.getPluginManager().getPlugin("ProtocolLib") == null) {
            plugin.debug("ProtocolLib не найден, пакетный модуль не запущен");
            return;
        }

        try {
            handshakePolicy = new HandshakePolicy(settings.nicknamePattern);
            register();
            Bukkit.getPluginManager().registerEvents(this, plugin);
            active = true;
            plugin.getLogger().info("ProtocolLib-модуль активен");
        } catch (Throwable throwable) {
            active = false;
            plugin.getLogger().warning("Не удалось запустить ProtocolLib-модуль: " + throwable);
        }
    }

    public void stop() {
        HandlerList.unregisterAll(this);

        if (active || !adapters.isEmpty()) {
            try {
                ProtocolManager manager = ProtocolLibrary.getProtocolManager();

                for (PacketAdapter adapter : adapters) {
                    manager.removePacketListener(adapter);
                }
            } catch (Throwable throwable) {
                plugin.getLogger().warning("Не удалось снять слушатели ProtocolLib: " + throwable);
            }
        }

        adapters.clear();
        counters.clear();
        settingsReceived.clear();
        kicked.clear();
        active = false;
    }

    private void register() {
        LwAntiBot owner = plugin;
        ProtocolManager manager = ProtocolLibrary.getProtocolManager();
        PacketType[] limitTypes = Arrays.stream(LimitTypes.ALL).filter(PacketType::isSupported).toArray(PacketType[]::new);

        if (limitTypes.length != LimitTypes.ALL.length) {
            List<PacketType> skipped = new ArrayList<>();

            for (PacketType type : LimitTypes.ALL) {
                if (!type.isSupported()) {
                    skipped.add(type);
                }
            }

            owner.debug("Лимиты пакетов: поддержано " + limitTypes.length + " из " + LimitTypes.ALL.length
                    + ", пропущено " + skipped);
        }

        PacketAdapter handshake = new PacketAdapter(plugin, ListenerPriority.LOWEST,
                PacketType.Handshake.Client.SET_PROTOCOL) {
            @Override
            public void onPacketReceiving(PacketEvent event) {
                Settings settings = owner.settings();

                if (!settings.protocolEnabled) {
                    return;
                }

                PacketContainer packet = event.getPacket();
                int version;
                String hostname;

                try {
                    Integer value = packet.getIntegers().readSafely(0);
                    version = value == null ? -1 : value;
                    hostname = packet.getStrings().size() > 0 ? packet.getStrings().readSafely(0) : "";
                } catch (Throwable throwable) {
                    return;
                }

                if (handshakePolicy == null) {
                    handshakePolicy = new HandshakePolicy(settings.nicknamePattern);
                }

                if (handshakePolicy.badProtocol(version, settings.protocolMinVersion, settings.protocolMaxVersion)
                        || handshakePolicy.badHostname(hostname, settings.hostnameMaxLength, settings.hostnameAllowEmpty)) {
                    event.setCancelled(true);
                    handshakeDrops.incrementAndGet();
                    owner.debug("Отклонён handshake: версия " + version + ", адрес " + hostname);
                }
            }
        };

        PacketAdapter login = new PacketAdapter(plugin, ListenerPriority.LOWEST, PacketType.Login.Client.START) {
            @Override
            public void onPacketReceiving(PacketEvent event) {
                Settings settings = owner.settings();

                if (!settings.protocolEnabled || !settings.nicknameValidation) {
                    return;
                }

                String nickname;

                try {
                    nickname = event.getPacket().getStrings().readSafely(0);
                } catch (Throwable throwable) {
                    return;
                }

                if (handshakePolicy == null) {
                    handshakePolicy = new HandshakePolicy(settings.nicknamePattern);
                }

                if (handshakePolicy.badNickname(nickname)) {
                    event.setCancelled(true);
                    nicknameDrops.incrementAndGet();
                    owner.debug("Отклонён вход с никнеймом " + nickname);
                }
            }
        };

        PacketAdapter status = new PacketAdapter(plugin, ListenerPriority.LOWEST, PacketType.Status.Server.SERVER_INFO) {
            @Override
            public void onPacketSending(PacketEvent event) {
                Settings settings = owner.settings();

                if (!settings.protocolEnabled) {
                    return;
                }

                if (overStatusLimit(System.currentTimeMillis() / 1000L, settings.statusGlobalLimit)) {
                    event.setCancelled(true);
                    statusDrops.incrementAndGet();
                }
            }
        };

        PacketAdapter settingsPacket = new PacketAdapter(plugin, ListenerPriority.LOWEST, PacketType.Play.Client.SETTINGS) {
            @Override
            public void onPacketReceiving(PacketEvent event) {
                Player player = event.getPlayer();

                if (player != null) {
                    settingsReceived.add(player.getUniqueId());
                }
            }
        };

        PacketAdapter brand = new PacketAdapter(plugin, ListenerPriority.LOWEST, PacketType.Play.Client.CUSTOM_PAYLOAD) {
            @Override
            public void onPacketReceiving(PacketEvent event) {
                Settings settings = owner.settings();

                if (!settings.protocolEnabled || !settings.clientBrandEnabled || !settings.earlyBrandCheck) {
                    return;
                }

                String brandName = extractBrand(event.getPacket());

                if (brandName == null) {
                    return;
                }

                Player player = event.getPlayer();

                if (player == null || player.hasPermission("lwab.brand.bypass")) {
                    return;
                }

                if (!brandPolicy.blocked(brandName, settings.clientBrandMode, settings.clientBrandBlacklist,
                        settings.clientBrandWhitelist, settings.clientBrandAllowEmpty)) {
                    return;
                }

                event.setCancelled(true);
                brandDrops.incrementAndGet();
                String display = brandName.isBlank() ? "unknown" : brandName;
                owner.debug("Ранний brand-детект: " + display + " у " + player.getName());
                kick(player, "kick-brand", "brand", display);
            }
        };

        PacketAdapter limits = new PacketAdapter(plugin, ListenerPriority.LOWEST, limitTypes) {
            @Override
            public void onPacketReceiving(PacketEvent event) {
                Settings settings = owner.settings();

                if (!settings.protocolEnabled || !settings.packetLimitsEnabled) {
                    return;
                }

                Player player = event.getPlayer();

                if (player == null || player.hasPermission("lwab.limits.bypass")) {
                    return;
                }

                PacketCounters.Category category = categoryOf(event.getPacketType());
                int limit = limitFor(category, settings);
                PacketCounters packetCounters = counters.computeIfAbsent(player.getUniqueId(),
                        ignored -> new PacketCounters());

                if (packetCounters.allow(category, System.currentTimeMillis() / 1000L, limit)) {
                    return;
                }

                event.setCancelled(true);
                packetDrops.incrementAndGet();

                if (packetCounters.addViolation() >= settings.packetKickViolations) {
                    owner.debug("Лимит пакетов превышен: " + player.getName());
                    kick(player, "kick-packet-limit");
                }
            }
        };

        register(manager, handshake);
        register(manager, login);
        register(manager, status);
        register(manager, settingsPacket);
        register(manager, brand);

        if (owner.settings().packetLimitsEnabled) {
            register(manager, limits);
        }
    }

    private void register(ProtocolManager manager, PacketAdapter adapter) {
        manager.addPacketListener(adapter);
        adapters.add(adapter);
    }

    private int limitFor(PacketCounters.Category category, Settings settings) {
        return switch (category) {
            case MOVEMENT -> settings.movementLimit;
            case ANIMATION -> settings.animationLimit;
            case INVENTORY -> settings.inventoryLimit;
            case CHAT -> settings.chatLimit;
            case TAB -> settings.tabLimit;
        };
    }

    private PacketCounters.Category categoryOf(PacketType type) {
        if (type == PacketType.Play.Client.WINDOW_CLICK || type == PacketType.Play.Client.CLOSE_WINDOW) {
            return PacketCounters.Category.INVENTORY;
        }

        if (type == PacketType.Play.Client.CHAT || type == PacketType.Play.Client.CHAT_COMMAND) {
            return PacketCounters.Category.CHAT;
        }

        if (type == PacketType.Play.Client.TAB_COMPLETE) {
            return PacketCounters.Category.TAB;
        }

        if (type == PacketType.Play.Client.ARM_ANIMATION || type == PacketType.Play.Client.ENTITY_ACTION) {
            return PacketCounters.Category.ANIMATION;
        }

        return PacketCounters.Category.MOVEMENT;
    }

    private boolean overStatusLimit(long second, int limit) {
        long stored = statusWindow.get();

        if (stored != second && statusWindow.compareAndSet(stored, second)) {
            statusCounter.set(0);
        }

        return statusCounter.incrementAndGet() > Math.max(1, limit);
    }

    private String extractBrand(PacketContainer packet) {
        try {
            StructureModifier<CustomPacketPayloadWrapper> payloads = packet.getCustomPacketPayloads();

            if (payloads != null && payloads.size() > 0) {
                CustomPacketPayloadWrapper payload = payloads.readSafely(0);

                if (payload != null && payload.getId() != null) {
                    String key = payload.getId().getFullKey();

                    if (key != null && key.toLowerCase(Locale.ROOT).contains("brand")) {
                        return BrandPayload.decode(payload.getPayload());
                    }
                }
            }
        } catch (Throwable ignored) {
        }

        try {
            StructureModifier<String> strings = packet.getStrings();

            if (strings != null && strings.size() > 0) {
                String channel = strings.readSafely(0);

                if (channel != null && channel.toLowerCase(Locale.ROOT).contains("brand")) {
                    StructureModifier<byte[]> arrays = packet.getByteArrays();

                    if (arrays != null && arrays.size() > 0) {
                        return BrandPayload.decode(arrays.readSafely(0));
                    }
                }
            }
        } catch (Throwable ignored) {
        }

        return null;
    }

    private void kick(Player player, String key, String... placeholders) {
        UUID uniqueId = player.getUniqueId();

        if (!kicked.add(uniqueId)) {
            return;
        }

        Runnable task = () -> {
            if (player.isOnline()) {
                player.kick(plugin.messages().message(key, placeholders));
            }
        };

        if (Bukkit.isPrimaryThread()) {
            task.run();
        } else {
            Bukkit.getScheduler().runTask(plugin, task);
        }
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onJoin(PlayerJoinEvent event) {
        if (!active) {
            return;
        }

        Settings settings = plugin.settings();

        if (!settings.settingsPacketCheck) {
            return;
        }

        Player player = event.getPlayer();

        Bukkit.getScheduler().runTaskLater(plugin, () -> {
            if (!player.isOnline() || !plugin.settings().settingsPacketCheck) {
                return;
            }

            if (settingsReceived.contains(player.getUniqueId())) {
                return;
            }

            plugin.debug("Клиент " + player.getName() + " не отправил пакет настроек");
            kick(player, "kick-settings");
        }, settings.settingsPacketTimeoutTicks);
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onQuit(PlayerQuitEvent event) {
        UUID uniqueId = event.getPlayer().getUniqueId();
        settingsReceived.remove(uniqueId);
        counters.remove(uniqueId);
        kicked.remove(uniqueId);
    }
}
