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
 * Tests the ReminderEvent record published after a successful request.
 * Verifies that note, user, title, and reminder time are carried unchanged
 * together with record equality and string representation.
 */

class ReminderEventTest {

    // Builds a sample event with a fixed reminder time.
    private ReminderEvent event() {

        return new ReminderEvent(
                15L,
                5L,
                "hemang@example.com",
                "Test Note",
                LocalDateTime.of(2026, 11, 14, 10, 30)
        );
    }

    // Tests that the note identifier is exposed.
    @Test
    void noteIdIsExposed() {

        assertEquals(15L, event().noteId());
    }

    // Tests that the user identifier and email are exposed.
    @Test
    void userDetailsAreExposed() {

        assertEquals(5L, event().userId());
        assertEquals("hemang@example.com", event().userEmail());
    }

    // Tests that the note title is exposed.
    @Test
    void noteTitleIsExposed() {

        assertEquals("Test Note", event().noteTitle());
    }

    // Tests that the reminder time is exposed unchanged.
    @Test
    void reminderTimeIsExposed() {

        assertEquals(
                LocalDateTime.of(2026, 11, 14, 10, 30),
                event().reminderAt());
    }

    // Tests that records with identical values are equal.
    @Test
    void eventsWithSameValuesAreEqual() {

        assertEquals(event(), event());
        assertEquals(event().hashCode(), event().hashCode());
    }

    // Tests that the string representation contains key values.
    @Test
    void toStringContainsKeyValues() {

        String value = event().toString();

        assertTrue(value.contains("15"));
        assertTrue(value.contains("Test Note"));
    }
}
