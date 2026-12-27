package ru.decryptovsky.lwantibot.storage;

import java.util.Map;

public final class MemoryBanStorage implements BanStorage {

    @Override
    public void init() {
    }

    @Override
    public Map<String, BanEntry> loadBans() {
        return Map.of();
    }

    @Override
    public Map<String, Integer> loadViolations() {
        return Map.of();
    }

    @Override
    public void saveBan(String ip, long until, int level) {
    }

    @Override
    public void deleteBan(String ip) {
    }

    @Override
    public void saveViolation(String ip, int count) {
    }

    @Override
    public void deleteViolation(String ip) {
    }

    @Override
    public void close() {
    }
}
