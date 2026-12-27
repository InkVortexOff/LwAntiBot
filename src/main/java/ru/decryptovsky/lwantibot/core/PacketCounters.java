package ru.decryptovsky.lwantibot.core;

import java.util.Arrays;

public final class PacketCounters {

    public enum Category {
        MOVEMENT,
        ANIMATION,
        INVENTORY,
        CHAT,
        TAB
    }

    private final int[] counts = new int[Category.values().length];
    private long second = Long.MIN_VALUE;
    private int violations;

    public boolean allow(Category category, long currentSecond, int limit) {
        if (currentSecond != second) {
            second = currentSecond;
            Arrays.fill(counts, 0);
        }

        int index = category.ordinal();
        counts[index]++;
        return counts[index] <= Math.max(1, limit);
    }

    public int violations() {
        return violations;
    }

    public int addViolation() {
        return ++violations;
    }

    public void resetViolations() {
        violations = 0;
    }
}
