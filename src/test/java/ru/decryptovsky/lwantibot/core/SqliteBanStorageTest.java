package ru.decryptovsky.lwantibot.core;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import ru.decryptovsky.lwantibot.storage.BanEntry;
import ru.decryptovsky.lwantibot.storage.JdbcBanStorage;

import java.nio.file.Path;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SqliteBanStorageTest {

    @TempDir
    Path directory;

    private JdbcBanStorage storage() throws Exception {
        JdbcBanStorage storage = new JdbcBanStorage(
                "org.sqlite.JDBC",
                "jdbc:sqlite:" + directory.resolve("bans.db").toAbsolutePath(),
                null,
                null,
                "lwab_");
        storage.init();
        return storage;
    }

    @Test
    void savesAndLoadsBan() throws Exception {
        try (JdbcBanStorage storage = storage()) {
            storage.saveBan("1.1.1.1", 123456789L, 2);
            Map<String, BanEntry> bans = storage.loadBans();

            assertEquals(1, bans.size());
            assertEquals(123456789L, bans.get("1.1.1.1").until());
            assertEquals(2, bans.get("1.1.1.1").level());
        }
    }

    @Test
    void replacesExistingBan() throws Exception {
        try (JdbcBanStorage storage = storage()) {
            storage.saveBan("1.1.1.1", 100L, 1);
            storage.saveBan("1.1.1.1", 200L, 3);
            assertEquals(1, storage.loadBans().size());
            assertEquals(200L, storage.loadBans().get("1.1.1.1").until());
            assertEquals(3, storage.loadBans().get("1.1.1.1").level());
        }
    }

    @Test
    void deletesBan() throws Exception {
        try (JdbcBanStorage storage = storage()) {
            storage.saveBan("1.1.1.1", 100L, 1);
            storage.deleteBan("1.1.1.1");
            assertTrue(storage.loadBans().isEmpty());
        }
    }

    @Test
    void savesAndLoadsViolations() throws Exception {
        try (JdbcBanStorage storage = storage()) {
            storage.saveViolation("1.1.1.1", 4);
            assertEquals(4, storage.loadViolations().get("1.1.1.1"));
        }
    }

    @Test
    void deletesViolation() throws Exception {
        try (JdbcBanStorage storage = storage()) {
            storage.saveViolation("1.1.1.1", 4);
            storage.deleteViolation("1.1.1.1");
            assertFalse(storage.loadViolations().containsKey("1.1.1.1"));
        }
    }

    @Test
    void dataSurvivesReconnect() throws Exception {
        try (JdbcBanStorage storage = storage()) {
            storage.saveBan("2.2.2.2", 555L, 2);
            storage.saveViolation("2.2.2.2", 7);
        }

        try (JdbcBanStorage storage = storage()) {
            assertEquals(555L, storage.loadBans().get("2.2.2.2").until());
            assertEquals(7, storage.loadViolations().get("2.2.2.2"));
        }
    }

    @Test
    void emptyDatabaseReturnsEmptyMaps() throws Exception {
        try (JdbcBanStorage storage = storage()) {
            assertTrue(storage.loadBans().isEmpty());
            assertTrue(storage.loadViolations().isEmpty());
        }
    }
}
