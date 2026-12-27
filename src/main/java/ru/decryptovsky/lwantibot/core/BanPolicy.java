package ru.decryptovsky.lwantibot.core;

import java.util.List;
import java.util.function.IntSupplier;
import java.util.function.Supplier;

public final class BanPolicy {

    private final Supplier<List<Integer>> durations;
    private final IntSupplier violationsBeforeBan;

    public BanPolicy(Supplier<List<Integer>> durations, IntSupplier violationsBeforeBan) {
        this.durations = durations;
        this.violationsBeforeBan = violationsBeforeBan;
    }

    public long banDurationSeconds(int violations) {
        List<Integer> list = durations.get();

        if (list == null || list.isEmpty()) {
            return 0;
        }

        int threshold = Math.max(1, violationsBeforeBan.getAsInt());

        if (violations < threshold) {
            return 0;
        }

        int level = Math.min(violations - threshold, list.size() - 1);
        return Math.max(0, list.get(level));
    }

    public int level(int violations) {
        List<Integer> list = durations.get();

        if (list == null || list.isEmpty()) {
            return 0;
        }

        int threshold = Math.max(1, violationsBeforeBan.getAsInt());

        if (violations < threshold) {
            return 0;
        }

        return Math.min(violations - threshold + 1, list.size());
    }
}
