package ru.decryptovsky.lwantibot.core;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class LongLongMapTest {

    @Test
    void storesAndReadsValues() {
        LongLongMap map = new LongLongMap(16);
        map.put(1L, 10L);
        map.put(2L, 20L);
        assertEquals(10L, map.get(1L, -1L));
        assertEquals(20L, map.get(2L, -1L));
        assertEquals(-1L, map.get(3L, -1L));
    }

    @Test
    void overwritesExistingKey() {
        LongLongMap map = new LongLongMap(16);
        map.put(5L, 1L);
        map.put(5L, 2L);
        assertEquals(2L, map.get(5L, -1L));
        assertEquals(1, map.size());
    }

    @Test
    void removesKey() {
        LongLongMap map = new LongLongMap(16);
        map.put(5L, 1L);
        map.remove(5L);
        assertFalse(map.contains(5L));
        assertEquals(0, map.size());
    }

    @Test
    void zeroKeyWorks() {
        LongLongMap map = new LongLongMap(16);
        map.put(0L, 7L);
        assertEquals(7L, map.get(0L, -1L));
        assertTrue(map.contains(0L));
    }

    @Test
    void negativeKeyWorks() {
        LongLongMap map = new LongLongMap(16);
        map.put(-42L, 3L);
        assertEquals(3L, map.get(-42L, -1L));
    }

    @Test
    void manyKeysAreAllFound() {
        LongLongMap map = new LongLongMap(256);

        for (long key = 0; key < 100; key++) {
            map.put(key, key * 2);
        }

        int found = 0;

        for (long key = 0; key < 100; key++) {
            if (map.get(key, -1L) == key * 2) {
                found++;
            }
        }

        assertEquals(100, found);
    }

    @Test
    void tinyMapStaysBounded() {
        LongLongMap map = new LongLongMap(4);

        for (long key = 0; key < 1000; key++) {
            map.put(key, key);
        }

        assertEquals(4, map.capacity());
        assertTrue(map.size() <= map.capacity());
    }

    @Test
    void clearResetsTable() {
        LongLongMap map = new LongLongMap(16);
        map.put(1L, 1L);
        map.clear();
        assertEquals(0, map.size());
        assertEquals(-1L, map.get(1L, -1L));
    }

    @Test
    void sumAddsValues() {
        LongLongMap map = new LongLongMap(16);
        map.put(1L, 2L);
        map.put(2L, 3L);
        assertEquals(5, map.sum());
    }

    @Test
    void forEachVisitsAllEntries() {
        LongLongMap map = new LongLongMap(16);
        map.put(1L, 2L);
        map.put(3L, 4L);
        int[] total = {0};
        map.forEach((key, value) -> total[0] += (int) value);
        assertEquals(6, total[0]);
    }
}
