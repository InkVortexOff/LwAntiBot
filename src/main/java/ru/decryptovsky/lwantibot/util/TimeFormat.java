package ru.decryptovsky.lwantibot.util;

public final class TimeFormat {

    private TimeFormat() {
    }

    public static String human(long seconds) {
        long value = Math.max(0, seconds);

        if (value >= 86400) {
            return "%d д %02d ч".formatted(value / 86400, (value % 86400) / 3600);
        }

        if (value >= 3600) {
            return "%d ч %02d мин".formatted(value / 3600, (value % 3600) / 60);
        }

        if (value >= 60) {
            return "%d мин %02d сек".formatted(value / 60, value % 60);
        }

        return value + " сек";
    }
}
