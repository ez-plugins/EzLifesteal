package com.skyblockexp.ezlifesteal.util;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class HeartAmountsTest {

    @Test
    void parsesFiniteNumbers() {
        assertEquals(2.5D, HeartAmounts.parse("2.5"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"NaN", "Infinity", "-Infinity", "ten", ""})
    void refusesAnythingThatCannotBeAHeartCount(String text) {
        assertThrows(NumberFormatException.class, () -> HeartAmounts.parse(text));
    }
}
