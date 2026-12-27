package ru.decryptovsky.lwantibot.core;

import java.net.InetAddress;

public final class IpKeys {

    private static final long OFFSET = 0xcbf29ce484222325L;
    private static final long PRIME = 0x100000001b3L;

    private IpKeys() {
    }

    public static long of(InetAddress address) {
        if (address == null) {
            return 0L;
        }

        byte[] bytes = address.getAddress();

        if (bytes == null) {
            return 0L;
        }

        long hash = OFFSET;

        for (byte value : bytes) {
            hash ^= (value & 0xFF);
            hash *= PRIME;
        }

        return hash;
    }

    public static long of(String ip) {
        if (ip == null || ip.isEmpty()) {
            return 0L;
        }

        long hash = OFFSET;

        for (int index = 0; index < ip.length(); index++) {
            hash ^= ip.charAt(index);
            hash *= PRIME;
        }

        return hash;
    }
}
