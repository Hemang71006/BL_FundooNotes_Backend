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
 * Tests the lightweight ReminderEvent record published after commit.
 * Verifies that only the persisted reminder identifier is carried, together
 * with record equality and string representation.
 */

class ReminderEventTest {

    // Tests that the reminder id accessor returns the supplied value.
    @Test
    void reminderIdAccessorReturnsValue() {

        assertEquals(25L, new ReminderEvent(25L).reminderId());
    }

    // Tests that two events with the same id are equal.
    @Test
    void eventsWithSameIdAreEqual() {

        ReminderEvent first = new ReminderEvent(25L);
        ReminderEvent second = new ReminderEvent(25L);

        assertEquals(first, second);
        assertEquals(first.hashCode(), second.hashCode());
    }

    // Tests that events with different ids are not equal.
    @Test
    void eventsWithDifferentIdsAreNotEqual() {

        assertNotEquals(new ReminderEvent(25L), new ReminderEvent(26L));
    }

    // Tests that the string representation contains the reminder id.
    @Test
    void toStringContainsReminderId() {

        assertTrue(new ReminderEvent(27L).toString().contains("27"));
    }

    // Tests that a null identifier is stored unchanged.
    @Test
    void nullReminderIdIsStoredUnchanged() {

        assertNull(new ReminderEvent(null).reminderId());
    }
}
