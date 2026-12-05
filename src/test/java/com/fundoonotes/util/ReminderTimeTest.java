package com.fundoonotes.util;

import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.time.LocalDateTime;
import java.time.ZoneId;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Project Name : Fundoo Notes Backend
 * Module       : Reminder Integration - Reminder Time Test
 * Author       : Hemang
 * Date         : 14-11-2026
 *
 * Description:
 * Tests the reminder clock helper.
 * Verifies the configured Asia/Kolkata zone and that generated timestamps
 * follow that zone instead of the host default.
 */

class ReminderTimeTest {

    // Tests that the configured zone is Asia/Kolkata.
    @Test
    void zoneIsAsiaKolkata() {

        assertEquals(ZoneId.of("Asia/Kolkata"), ReminderTime.ZONE);
    }

    // Tests that now returns a non-null timestamp.
    @Test
    void nowReturnsNonNullTimestamp() {

        assertNotNull(ReminderTime.now());
    }

    // Tests that now follows the configured zone clock.
    @Test
    void nowUsesConfiguredZone() {

        LocalDateTime kotlinNow = LocalDateTime.now(ReminderTime.ZONE);
        LocalDateTime reminderNow = ReminderTime.now();

        Duration difference = Duration.between(kotlinNow, reminderNow).abs();

        assertTrue(difference.toSeconds() < 5);
    }

    // Tests that the helper hides its constructor.
    @Test
    void helperCannotBeInstantiated() throws Exception {

        var constructor = ReminderTime.class.getDeclaredConstructor();

        assertTrue(java.lang.reflect.Modifier.isPrivate(constructor.getModifiers()));
        assertThrows(NoSuchMethodException.class,
                () -> ReminderTime.class.getConstructor());
    }

    // Tests that the zone has the expected standard offset.
    @Test
    void zoneHasExpectedOffset() {

        assertEquals(
                java.time.ZoneOffset.ofHoursMinutes(5, 30),
                ReminderTime.ZONE.getRules()
                        .getStandardOffset(java.time.Instant.now())
        );
    }
}
