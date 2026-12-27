package ru.decryptovsky.lwantibot.core;

import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.assertEquals;

class BrandPayloadTest {

    @Test
    void decodesShortBrand() {
        assertEquals("vanilla", BrandPayload.decode(payload("vanilla")));
    }

    @Test
    void decodesBrandWithTwoByteVarintLength() {
        String brand = "a".repeat(200);
        assertEquals(brand, BrandPayload.decode(payload(brand)));
    }

    @Test
    void trimsWhitespace() {
        assertEquals("fabric", BrandPayload.decode(payload("  fabric  ")));
    }

    @Test
    void decodesUtf8Brand() {
        assertEquals("Лунар", BrandPayload.decode(payload("Лунар")));
    }

    @Test
    void emptyInputGivesEmptyString() {
        assertEquals("", BrandPayload.decode(null));
        assertEquals("", BrandPayload.decode(new byte[0]));
        assertEquals("", BrandPayload.decode(new byte[]{0}));
    }

    @Test
    void truncatedPayloadGivesEmptyString() {
        byte[] data = payload("meteor");
        assertEquals("", BrandPayload.decode(new byte[]{data[0], data[1], data[2]}));
    }

    @Test
    void oversizedDeclaredLengthGivesEmptyString() {
        byte[] data = {(byte) 0x7F, 'a', 'b'};
        assertEquals("", BrandPayload.decode(data));
    }

    @Test
    void malformedVarintGivesEmptyString() {
        byte[] data = {(byte) 0xFF, (byte) 0xFF, (byte) 0xFF, (byte) 0xFF, 'a'};
        assertEquals("", BrandPayload.decode(data));
    }

    @Test
    void trailingBytesIgnored() {
        byte[] base = payload("forge");
        byte[] data = new byte[base.length + 3];
        System.arraycopy(base, 0, data, 0, base.length);
        data[base.length] = 'x';
        assertEquals("forge", BrandPayload.decode(data));
    }

    @Test
    void zeroLengthBrandGivesEmptyString() {
        assertEquals("", BrandPayload.decode(new byte[]{0, 'a', 'b'}));
    }

    private static byte[] payload(String brand) {
        byte[] text = brand.getBytes(StandardCharsets.UTF_8);
        byte[] length = varint(text.length);
        byte[] data = new byte[length.length + text.length];
        System.arraycopy(length, 0, data, 0, length.length);
        System.arraycopy(text, 0, data, length.length, text.length);
        return data;
    }

    private static byte[] varint(int value) {
        int size = 1;

        for (int copy = value; (copy & ~0x7F) != 0; copy >>>= 7) {
            size++;
        }

        byte[] out = new byte[size];
        int index = 0;

        while ((value & ~0x7F) != 0) {
            out[index++] = (byte) ((value & 0x7F) | 0x80);
            value >>>= 7;
        }

        out[index] = (byte) (value & 0x7F);
        return out;
    }
}
