package com.fundoonotes.messaging.rabbitmq;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.fundoonotes.service.impl.ReminderProcessor;

import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

/**
 * Project Name : Fundoo Notes Backend
 * Module       : Reminder Integration - RabbitMQ Consumer Test
 * Author       : Hemang
 * Date         : 14-11-2026
 *
 * Description:
 * Tests the RabbitMQ reminder consumer.
 * Verifies reminder ids are forwarded to the processor, invalid payloads are
 * discarded, numeric strings are accepted, and processor errors do not leak
 * back into the broker listener.
 */

class ReminderConsumerTest {

    // Mock processor that owns the actual delivery flow.
    private ReminderProcessor reminderProcessor;

    // Consumer under test.
    private ReminderConsumer consumer;

    // Creates the consumer with a fresh mock processor.
    @BeforeEach
    void setUp() {

        reminderProcessor = mock(ReminderProcessor.class);
        consumer = new ReminderConsumer(reminderProcessor);
    }

    // Builds a reminder wake-up message with the supplied id value.
    private Map<String, Object> message(Object reminderId) {

        Map<String, Object> message = new HashMap<>();
        message.put("reminderId", reminderId);
        message.put("eventType", "REMINDER_REQUESTED");
        return message;
    }

    // Tests that a long reminder id is forwarded to the processor.
    @Test
    void shouldScheduleReminderMessage() {

        consumer.receiveReminder(message(25L));

        verify(reminderProcessor).processReminder(eq(25L));
    }

    // Tests that a numeric string id is converted and processed.
    @Test
    void shouldAcceptNumericStringReminderId() {

        consumer.receiveReminder(message("42"));

        verify(reminderProcessor).processReminder(eq(42L));
    }

    // Tests that a message without a reminder id is discarded.
    @Test
    void shouldDiscardMessageWithoutReminderId() {

        Map<String, Object> message = new HashMap<>();
        message.put("eventType", "REMINDER_REQUESTED");

        assertDoesNotThrow(() -> consumer.receiveReminder(message));

        verifyNoInteractions(reminderProcessor);
    }

    // Tests that a non-numeric reminder id is discarded.
    @Test
    void shouldDiscardNonNumericReminderId() {

        assertDoesNotThrow(() -> consumer.receiveReminder(message("abc")));

        verifyNoInteractions(reminderProcessor);
    }

    // Tests that a processor failure propagates to the broker listener.
    @Test
    void shouldPropagateProcessorFailure() {

        doThrow(new IllegalStateException("delivery failed"))
                .when(reminderProcessor).processReminder(anyLong());

        assertThrows(IllegalStateException.class,
                () -> consumer.receiveReminder(message(31L)));

        verify(reminderProcessor).processReminder(eq(31L));
    }

    // Tests that each message is processed independently.
    @Test
    void shouldProcessEachMessageIndependently() {

        consumer.receiveReminder(message(1L));
        consumer.receiveReminder(message(2L));

        verify(reminderProcessor).processReminder(eq(1L));
        verify(reminderProcessor).processReminder(eq(2L));
        verify(reminderProcessor, times(2)).processReminder(anyLong());
    }
}
