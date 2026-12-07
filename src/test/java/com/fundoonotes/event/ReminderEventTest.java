package com.fundoonotes.event;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Project Name : Fundoo Notes Backend
 * Module       : Reminder Integration - Reminder Event Test
 * Author       : Hemang
 * Date         : 14-11-2026
 *
 * Description:
 * Tests the ReminderEvent record published after a reminder is persisted.
 * Verifies that only the reminder identifier is carried, together with record
 * equality, hashing, and string representation.
 */

class ReminderEventTest {

    // Tests that the reminder identifier is exposed.
    @Test
    void reminderIdIsExposed() {

        assertEquals(15L, new ReminderEvent(15L).reminderId());
    }

    // Tests that records with the same identifier are equal.
    @Test
    void eventsWithSameValuesAreEqual() {

        assertEquals(new ReminderEvent(15L), new ReminderEvent(15L));
    }

    // Tests that records with different identifiers are not equal.
    @Test
    void eventsWithDifferentValuesAreNotEqual() {

        assertNotEquals(new ReminderEvent(15L), new ReminderEvent(16L));
    }

    // Tests that equal records share the same hash code.
    @Test
    void equalEventsShareHashCode() {

        assertEquals(
                new ReminderEvent(15L).hashCode(),
                new ReminderEvent(15L).hashCode());
    }

    // Tests that the string representation contains the identifier.
    @Test
    void toStringContainsReminderId() {

        assertTrue(new ReminderEvent(15L).toString().contains("15"));
    }

    // Tests that a null identifier is preserved by the record.
    @Test
    void allowsNullReminderId() {

        assertNull(new ReminderEvent(null).reminderId());
    }
}
