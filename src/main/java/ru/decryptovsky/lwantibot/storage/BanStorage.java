package ru.decryptovsky.lwantibot.storage;

import java.util.Map;

public interface BanStorage extends AutoCloseable {

    void init() throws Exception;

    Map<String, BanEntry> loadBans();

    Map<String, Integer> loadViolations();

    void saveBan(String ip, long until, int level);

    void deleteBan(String ip);

    void saveViolation(String ip, int count);

    void deleteViolation(String ip);

    @Override
    void close();
}
