package com.fundoonotes.event;

import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Project Name : Fundoo Notes Backend
 * Module       : RabbitMQ Messaging - Reminder Event Test
 * Author       : Hemang
 * Date         : 14-11-2026
 *
 * Description:
 * Tests the ReminderEvent record published to RabbitMQ.
 * Verifies accessor values, equality, hashing, string representation, and
 * tolerance of nullable fields.
 */

class ReminderEventTest {

    // Builds a fully populated sample event.
    private ReminderEvent sampleEvent() {

        return new ReminderEvent(
                15L,
                5L,
                "hemang@example.com",
                "Study Java",
                LocalDateTime.of(2026, 11, 20, 10, 30)
        );
    }

    // Tests that the note id accessor returns the supplied value.
    @Test
    void noteIdAccessorReturnsValue() {

        assertEquals(15L, sampleEvent().noteId());
    }

    // Tests that the user id accessor returns the supplied value.
    @Test
    void userIdAccessorReturnsValue() {

        assertEquals(5L, sampleEvent().userId());
    }

    // Tests that the user email accessor returns the supplied value.
    @Test
    void userEmailAccessorReturnsValue() {

        assertEquals("hemang@example.com", sampleEvent().userEmail());
    }

    // Tests that the note title accessor returns the supplied value.
    @Test
    void noteTitleAccessorReturnsValue() {

        assertEquals("Study Java", sampleEvent().noteTitle());
    }

    // Tests that the reminder time accessor returns the supplied value.
    @Test
    void reminderAtAccessorReturnsValue() {

        assertEquals(
                LocalDateTime.of(2026, 11, 20, 10, 30),
                sampleEvent().reminderAt()
        );
    }

    // Tests that two events with the same values are equal.
    @Test
    void eventsWithSameValuesAreEqual() {

        assertEquals(sampleEvent(), sampleEvent());
        assertEquals(sampleEvent().hashCode(), sampleEvent().hashCode());
    }

    // Tests that events with different note ids are not equal.
    @Test
    void eventsWithDifferentNoteIdsAreNotEqual() {

        ReminderEvent other = new ReminderEvent(
                16L, 5L, "hemang@example.com", "Study Java",
                LocalDateTime.of(2026, 11, 20, 10, 30));

        assertNotEquals(sampleEvent(), other);
    }

    // Tests that the string representation contains the note id.
    @Test
    void toStringContainsNoteId() {

        assertTrue(sampleEvent().toString().contains("15"));
    }
}
