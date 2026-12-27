package ru.decryptovsky.lwantibot.storage;

import org.bukkit.configuration.file.FileConfiguration;
import ru.decryptovsky.lwantibot.LwAntiBot;

import java.io.File;
import java.util.Locale;

public final class BanStorageFactory {

    private BanStorageFactory() {
    }

    public static BanStorage create(LwAntiBot plugin) {
        FileConfiguration config = plugin.getConfig();
        String type = config.getString("storage.type", "sqlite").toLowerCase(Locale.ROOT);
        String prefix = config.getString("storage.table-prefix", "lwab_");

        if (type.equals("mysql")) {
            String host = config.getString("storage.mysql.host", "localhost");
            int port = config.getInt("storage.mysql.port", 3306);
            String database = config.getString("storage.mysql.database", "minecraft");
            String user = config.getString("storage.mysql.user", "root");
            String password = config.getString("storage.mysql.password", "");
            String url = "jdbc:mysql://" + host + ":" + port + "/" + database
                    + "?useSSL=false&allowPublicKeyRetrieval=true&characterEncoding=utf8&serverTimezone=UTC";
            return new JdbcBanStorage("com.mysql.cj.jdbc.Driver", url, user, password, prefix);
        }

        if (type.equals("sqlite")) {
            File file = new File(plugin.getDataFolder(), "bans.db");
            return new JdbcBanStorage("org.sqlite.JDBC", "jdbc:sqlite:" + file.getAbsolutePath(), null, null, prefix);
        }

        return new MemoryBanStorage();
    }
}
