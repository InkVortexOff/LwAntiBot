package ru.decryptovsky.lwantibot.util;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TextTest {

    private static String plain(Component component) {
        return PlainTextComponentSerializer.plainText().serialize(component);
    }

    @Test
    void legacyColorsConverted() {
        assertEquals("<green>Привет", Text.convertLegacy("&aПривет"));
    }

    @Test
    void legacyHexConverted() {
        assertEquals("<#ff0000>red", Text.convertLegacy("&#ff0000red"));
    }

    @Test
    void legacyFormatsConverted() {
        assertEquals("<bold><underlined>", Text.convertLegacy("&l&n"));
    }

    @Test
    void legacyResetConverted() {
        assertEquals("<reset>", Text.convertLegacy("&r"));
    }

    @Test
    void uppercaseCodesConverted() {
        assertEquals("<red>", Text.convertLegacy("&C"));
    }

    @Test
    void unknownCodeKept() {
        assertEquals("&z", Text.convertLegacy("&z"));
    }

    @Test
    void trailingAmpersandKept() {
        assertEquals("text &", Text.convertLegacy("text &"));
    }

    @Test
    void brokenHexKept() {
        assertEquals("&#zzzzzz", Text.convertLegacy("&#zzzzzz"));
    }

    @Test
    void shortHexKept() {
        assertEquals("&#123", Text.convertLegacy("&#123"));
    }

    @Test
    void plainTextUnchanged() {
        assertEquals("просто текст", Text.convertLegacy("просто текст"));
    }

    @Test
    void emptyInputProducesEmptyComponent() {
        assertTrue(Text.parse("").equals(Component.empty()));
    }

    @Test
    void tagsBecomeFormattingNotText() {
        assertEquals("Привет, мир", plain(Text.parse("<gray>Привет, <white>мир")));
    }

    @Test
    void placeholderIsSubstituted() {
        Component component = Text.parse("<white>Игрок <name>", Placeholder.unparsed("name", "Alex"));
        assertEquals("Игрок Alex", plain(component));
    }

    @Test
    void mixedLegacyAndGradientRendersText() {
        assertEquals("ok", plain(Text.parse("&a<gradient:#00ff00:#0000ff>ok</gradient>")));
    }

    @Test
    void legacyHexRendersText() {
        assertEquals("красный", plain(Text.parse("&#ff0000красный")));
    }
}
