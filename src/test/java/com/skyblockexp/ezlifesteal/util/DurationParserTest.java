package com.skyblockexp.ezlifesteal.util;

import java.time.Duration;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertEquals;

class DurationParserTest {

    @Test
    void readsSingleAndCombinedUnits() {
        assertEquals(Optional.of(Duration.ofHours(24)), DurationParser.parse("24h"));
        assertEquals(Optional.of(Duration.ofHours(36)), DurationParser.parse("1d 12H"));
        assertEquals(Optional.of(Duration.ofSeconds(90)), DurationParser.parse("1m30s"));
        assertEquals(Optional.of(Duration.ZERO), DurationParser.parse("0"));
    }

    @Test
    void rejectsOtherText() {
        assertEquals(Optional.empty(), DurationParser.parse("24"));
        assertEquals(Optional.empty(), DurationParser.parse("h24"));
        assertEquals(Optional.empty(), DurationParser.parse("1h soon"));
    }
}
