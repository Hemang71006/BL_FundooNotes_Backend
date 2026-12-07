package com.fundoonotes.util;

import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.time.LocalDateTime;
import java.time.ZoneId;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Project Name : Fundoo Notes Backend
 * Module       : Reminder Integration - Reminder Time Tests
 * Author       : Hemang
 * Date         : 14-11-2026
 *
 * Description:
 * Tests the shared reminder timezone helper.
 * Verifies that scheduling wall-clock values always use Asia/Kolkata so
 * different server hosts compute the same reminder instant.
 */

class ReminderTimeTest {

    // Tests that the helper exposes the India timezone.
    @Test
    void exposesAsiaKolkataZone() {

        assertEquals(ZoneId.of("Asia/Kolkata"), ReminderTime.ZONE);
    }

    // Tests that now() returns a non-null local date-time.
    @Test
    void nowReturnsCurrentDateTime() {

        assertNotNull(ReminderTime.now());
    }

    // Tests that now() matches the Kolkata clock.
    @Test
    void nowUsesKolkataClock() {

        LocalDateTime expected = LocalDateTime.now(ReminderTime.ZONE);

        assertTrue(Duration.between(ReminderTime.now(), expected).abs()
                .toSeconds() < 5);
    }

    // Tests that the Kolkata zone keeps its fixed five-thirty offset.
    @Test
    void nowUsesKolkataOffset() {

        int offsetSeconds = ReminderTime.ZONE.getRules()
                .getOffset(LocalDateTime.now(ReminderTime.ZONE))
                .getTotalSeconds();

        assertEquals(19_800, offsetSeconds);
    }

    // Tests that the helper is a non-instantiable utility class.
    @Test
    void constructorIsPrivate() throws Exception {

        var constructor = ReminderTime.class.getDeclaredConstructor();

        assertTrue(java.lang.reflect.Modifier.isPrivate(
                constructor.getModifiers()));
    }
}
