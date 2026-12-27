package ru.decryptovsky.lwantibot.util;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class TimeFormatTest {

    @Test
    void zeroSeconds() {
        assertEquals("0 сек", TimeFormat.human(0));
    }

    @Test
    void secondsBelowMinute() {
        assertEquals("59 сек", TimeFormat.human(59));
    }

    @Test
    void exactlyOneMinute() {
        assertEquals("1 мин 00 сек", TimeFormat.human(60));
    }

    @Test
    void lastSecondBeforeHour() {
        assertEquals("59 мин 59 сек", TimeFormat.human(3599));
    }

    @Test
    void exactlyOneHour() {
        assertEquals("1 ч 00 мин", TimeFormat.human(3600));
    }

    @Test
    void lastMinuteBeforeDay() {
        assertEquals("23 ч 59 мин", TimeFormat.human(86399));
    }

    @Test
    void exactlyOneDay() {
        assertEquals("1 д 00 ч", TimeFormat.human(86400));
    }

    @Test
    void negativeIsZero() {
        assertEquals("0 сек", TimeFormat.human(-5));
    }
}
