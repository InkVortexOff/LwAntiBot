package ru.decryptovsky.lwantibot.core;

import java.util.Arrays;

public final class LongLongMap {

    private static final long EMPTY = Long.MIN_VALUE;

    private final long[] keys;
    private final long[] values;
    private final int mask;
    private int size;

    public LongLongMap(int capacity) {
        int limit = 1;

        while (limit < Math.max(4, capacity)) {
            limit <<= 1;
        }

        keys = new long[limit];
        values = new long[limit];
        Arrays.fill(keys, EMPTY);
        mask = limit - 1;
    }

    public long get(long key, long defaultValue) {
        long k = normalize(key);
        int index = hash(k) & mask;

        for (int probes = 0; probes < keys.length; probes++) {
            long current = keys[index];

            if (current == EMPTY) {
                return defaultValue;
            }

            if (current == k) {
                return values[index];
            }

            index = (index + 1) & mask;
        }

        return defaultValue;
    }

    public boolean contains(long key) {
        long k = normalize(key);
        int index = hash(k) & mask;

        for (int probes = 0; probes < keys.length; probes++) {
            long current = keys[index];

            if (current == EMPTY) {
                return false;
            }

            if (current == k) {
                return true;
            }

            index = (index + 1) & mask;
        }

        return false;
    }

    public void put(long key, long value) {
        long k = normalize(key);
        int index = hash(k) & mask;

        for (int probes = 0; probes < keys.length; probes++) {
            long current = keys[index];

            if (current == EMPTY) {
                keys[index] = k;
                values[index] = value;
                size++;
                return;
            }

            if (current == k) {
                values[index] = value;
                return;
            }

            index = (index + 1) & mask;
        }

        int slot = hash(k) & mask;
        keys[slot] = k;
        values[slot] = value;
    }

    public void remove(long key) {
        long k = normalize(key);
        int index = hash(k) & mask;

        for (int probes = 0; probes < keys.length; probes++) {
            long current = keys[index];

            if (current == EMPTY) {
                return;
            }

            if (current == k) {
                keys[index] = EMPTY;
                values[index] = 0;
                size--;
                return;
            }

            index = (index + 1) & mask;
        }
    }

    public int size() {
        return size;
    }

    public int capacity() {
        return keys.length;
    }

    public boolean isFull() {
        return size >= keys.length - (keys.length >> 2);
    }

    public void clear() {
        Arrays.fill(keys, EMPTY);
        Arrays.fill(values, 0);
        size = 0;
    }

    public void forEach(LongLongConsumer consumer) {
        for (int index = 0; index < keys.length; index++) {
            if (keys[index] != EMPTY) {
                consumer.accept(keys[index], values[index]);
            }
        }
    }

    public int sum() {
        int total = 0;

        for (long value : values) {
            total += (int) value;
        }

        return total;
    }

    private static long normalize(long key) {
        return key == EMPTY ? EMPTY + 1 : key;
    }

    private static int hash(long key) {
        long mixed = key * 0x9E3779B97F4A7C15L;
        return (int) (mixed ^ (mixed >>> 32));
    }

    @FunctionalInterface
    public interface LongLongConsumer {
        void accept(long key, long value);
    }
}
