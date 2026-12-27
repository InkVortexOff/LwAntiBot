package ru.decryptovsky.lwantibot.storage;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.LinkedHashMap;
import java.util.Map;

public final class JdbcBanStorage implements BanStorage {

    private final String driver;
    private final String url;
    private final String user;
    private final String password;
    private final String prefix;
    private Connection connection;

    public JdbcBanStorage(String driver, String url, String user, String password, String prefix) {
        this.driver = driver;
        this.url = url;
        this.user = user;
        this.password = password;
        this.prefix = prefix;
    }

    @Override
    public synchronized void init() throws Exception {
        Class.forName(driver);
        connection = open();

        try (Statement statement = connection.createStatement()) {
            statement.executeUpdate("CREATE TABLE IF NOT EXISTS " + prefix + "bans ("
                    + "ip VARCHAR(64) PRIMARY KEY, until BIGINT NOT NULL, level INT NOT NULL)");
            statement.executeUpdate("CREATE TABLE IF NOT EXISTS " + prefix + "violations ("
                    + "ip VARCHAR(64) PRIMARY KEY, count INT NOT NULL)");
        }
    }

    @Override
    public synchronized Map<String, BanEntry> loadBans() {
        Map<String, BanEntry> result = new LinkedHashMap<>();

        try (PreparedStatement statement = connection().prepareStatement(
                "SELECT ip, until, level FROM " + prefix + "bans");
             ResultSet rows = statement.executeQuery()) {
            while (rows.next()) {
                result.put(rows.getString("ip"), new BanEntry(rows.getLong("until"), rows.getInt("level")));
            }
        } catch (SQLException exception) {
            throw new IllegalStateException("Не удалось прочитать баны", exception);
        }

        return result;
    }

    @Override
    public synchronized Map<String, Integer> loadViolations() {
        Map<String, Integer> result = new LinkedHashMap<>();

        try (PreparedStatement statement = connection().prepareStatement(
                "SELECT ip, count FROM " + prefix + "violations");
             ResultSet rows = statement.executeQuery()) {
            while (rows.next()) {
                result.put(rows.getString("ip"), rows.getInt("count"));
            }
        } catch (SQLException exception) {
            throw new IllegalStateException("Не удалось прочитать нарушения", exception);
        }

        return result;
    }

    @Override
    public synchronized void saveBan(String ip, long until, int level) {
        try (PreparedStatement statement = connection().prepareStatement(
                "REPLACE INTO " + prefix + "bans (ip, until, level) VALUES (?, ?, ?)")) {
            statement.setString(1, ip);
            statement.setLong(2, until);
            statement.setInt(3, level);
            statement.executeUpdate();
        } catch (SQLException exception) {
            throw new IllegalStateException("Не удалось сохранить бан", exception);
        }
    }

    @Override
    public synchronized void deleteBan(String ip) {
        try (PreparedStatement statement = connection().prepareStatement(
                "DELETE FROM " + prefix + "bans WHERE ip = ?")) {
            statement.setString(1, ip);
            statement.executeUpdate();
        } catch (SQLException exception) {
            throw new IllegalStateException("Не удалось удалить бан", exception);
        }
    }

    @Override
    public synchronized void saveViolation(String ip, int count) {
        try (PreparedStatement statement = connection().prepareStatement(
                "REPLACE INTO " + prefix + "violations (ip, count) VALUES (?, ?)")) {
            statement.setString(1, ip);
            statement.setInt(2, count);
            statement.executeUpdate();
        } catch (SQLException exception) {
            throw new IllegalStateException("Не удалось сохранить нарушение", exception);
        }
    }

    @Override
    public synchronized void deleteViolation(String ip) {
        try (PreparedStatement statement = connection().prepareStatement(
                "DELETE FROM " + prefix + "violations WHERE ip = ?")) {
            statement.setString(1, ip);
            statement.executeUpdate();
        } catch (SQLException exception) {
            throw new IllegalStateException("Не удалось удалить нарушение", exception);
        }
    }

    @Override
    public synchronized void close() {
        if (connection != null) {
            try {
                connection.close();
            } catch (SQLException ignored) {
            }
            connection = null;
        }
    }

    private Connection connection() {
        try {
            if (connection == null || connection.isClosed() || !connection.isValid(2)) {
                connection = open();
            }
        } catch (SQLException exception) {
            connection = open();
        }

        return connection;
    }

    private Connection open() {
        try {
            return DriverManager.getConnection(url, user, password);
        } catch (SQLException exception) {
            throw new IllegalStateException("Не удалось подключиться к базе данных", exception);
        }
    }
}
