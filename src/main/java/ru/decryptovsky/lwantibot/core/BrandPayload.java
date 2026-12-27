package ru.decryptovsky.lwantibot.core;

import java.nio.charset.StandardCharsets;

public final class BrandPayload {

    private BrandPayload() {
    }

    public static String decode(byte[] data) {
        if (data == null || data.length == 0) {
            return "";
        }

        int index = 0;
        int length = 0;
        int shift = 0;

        while (index < data.length) {
            int value = data[index++] & 0xFF;
            length |= (value & 0x7F) << shift;

            if ((value & 0x80) == 0) {
                break;
            }

            shift += 7;

            if (shift > 21) {
                return "";
            }
        }

        if (length <= 0 || index + length > data.length) {
            return "";
        }

        return new String(data, index, length, StandardCharsets.UTF_8).trim();
    }
}
