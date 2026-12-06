package com.fundoonotes.messaging.rabbitmq;

import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;

/**
 * Project Name : Fundoo Notes Backend
 * Module       : RabbitMQ Messaging - Consumer Test
 * Author       : Hemang
 * Date         : 14-11-2026
 *
 * Description:
 * Tests the reminder queue consumer.
 * Verifies that complete and partial reminder payloads are logged and
 * discarded without raising errors.
 */

class ReminderConsumerTest {

    // Consumer under test.
    private final ReminderConsumer consumer = new ReminderConsumer();

    // Tests that a complete reminder message is consumed safely.
    @Test
    void shouldConsumeCompleteReminderMessage() {

        Map<String, Object> message = new HashMap<>();
        message.put("eventType", "REMINDER_REQUESTED");
        message.put("noteId", 15L);
        message.put("userId", 5L);
        message.put("reminderAt", "2026-11-14T10:30");

        assertDoesNotThrow(() -> consumer.receiveReminder(message));
    }

    // Tests that a message without an event type is consumed safely.
    @Test
    void shouldConsumeMessageWithoutEventType() {

        Map<String, Object> message = new HashMap<>();
        message.put("noteId", 15L);

        assertDoesNotThrow(() -> consumer.receiveReminder(message));
    }

    // Tests that a message without a note id is consumed safely.
    @Test
    void shouldConsumeMessageWithoutNoteId() {

        Map<String, Object> message = new HashMap<>();
        message.put("eventType", "REMINDER_REQUESTED");

        assertDoesNotThrow(() -> consumer.receiveReminder(message));
    }

    // Tests that an empty message is consumed safely.
    @Test
    void shouldConsumeEmptyMessage() {

        assertDoesNotThrow(() -> consumer.receiveReminder(Map.of()));
    }

    // Tests that a message with a null reminder time is consumed safely.
    @Test
    void shouldConsumeNullReminderTime() {

        Map<String, Object> message = new HashMap<>();
        message.put("eventType", "REMINDER_REQUESTED");
        message.put("reminderAt", null);

        assertDoesNotThrow(() -> consumer.receiveReminder(message));
    }
}
