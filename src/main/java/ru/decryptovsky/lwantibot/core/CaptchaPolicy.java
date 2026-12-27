package ru.decryptovsky.lwantibot.core;

public final class CaptchaPolicy {

    public boolean requires(boolean enabled, boolean bypass, long lastPassMillis, long nowMillis, int intervalMinutes) {
        if (!enabled || bypass) {
            return false;
        }

        if (lastPassMillis <= 0) {
            return true;
        }

        long interval = Math.max(1, intervalMinutes) * 60_000L;
        return nowMillis - lastPassMillis >= interval;
    }
}
