package com.fundoonotes.messaging.rabbitmq;

import java.util.HashMap;
import java.util.Map;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;

/**
 * Project Name : Fundoo Notes Backend
 * Module       : RabbitMQ Messaging - Consumer Test
 * Author       : Hemang
 * Date         : 14-11-2026
 *
 * Description:
 * Tests the reminder consumer with complete and partial RabbitMQ messages.
 * Verifies that malformed or incomplete messages are handled without
 * breaking the listener.
 */
class ReminderConsumerTest {

    // Consumer under test.
    private final ReminderConsumer consumer = new ReminderConsumer();

    // Builds a complete reminder message.
    private Map<String, Object> message() {

        Map<String, Object> message = new HashMap<>();

        message.put("noteId", 15L);
        message.put("userId", 5L);
        message.put("userEmail", "test@example.com");
        message.put("noteTitle", "Test Note");
        message.put("reminderAt", "2026-11-20T10:30");
        message.put("eventType", "REMINDER_REQUESTED");

        return message;
    }

    // Tests that a complete reminder message is processed.
    @Test
    void shouldReceiveReminderMessage() {

        assertDoesNotThrow(() -> consumer.receiveReminder(message()));
    }

    // Tests that a message with only identifiers is processed.
    @Test
    void shouldReceiveMessageWithOnlyIdentifiers() {

        Map<String, Object> message = new HashMap<>();
        message.put("noteId", 16L);
        message.put("userId", 6L);

        assertDoesNotThrow(() -> consumer.receiveReminder(message));
    }

    // Tests that an empty message is processed without failure.
    @Test
    void shouldReceiveEmptyMessage() {

        assertDoesNotThrow(() ->
                consumer.receiveReminder(new HashMap<>()));
    }

    // Tests that a null note id does not break the listener.
    @Test
    void shouldReceiveMessageWithNullNoteId() {

        Map<String, Object> message = message();
        message.put("noteId", null);

        assertDoesNotThrow(() -> consumer.receiveReminder(message));
    }

    // Tests that an unexpected event type is tolerated.
    @Test
    void shouldReceiveMessageWithUnexpectedEventType() {

        Map<String, Object> message = message();
        message.put("eventType", "REMINDER_COMPLETED");

        assertDoesNotThrow(() -> consumer.receiveReminder(message));
    }

    // Tests that a string note id is tolerated by the listener.
    @Test
    void shouldReceiveMessageWithStringNoteId() {

        Map<String, Object> message = message();
        message.put("noteId", "17");

        assertDoesNotThrow(() -> consumer.receiveReminder(message));
    }
}
