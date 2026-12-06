package com.fundoonotes.messaging.rabbitmq;

import com.fundoonotes.service.impl.ReminderProcessor;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.*;

/**
 * Project Name : Fundoo Notes Backend
 * Module       : Reminder Integration - Consumer Test
 * Author       : Hemang
 * Date         : 14-11-2026
 *
 * Description:
 * Tests the reminder queue consumer that wakes up the delivery processor.
 * Verifies identifier parsing, invalid payload handling, and delegation to
 * the persisted reminder processor.
 */

@ExtendWith(MockitoExtension.class)
class ReminderConsumerTest {

    // Mock processor that performs the durable reminder work.
    @Mock
    private ReminderProcessor reminderProcessor;

    // Consumer under test.
    private ReminderConsumer consumer;

    // Creates the consumer with the mocked processor.
    @BeforeEach
    void setUp() {

        consumer = new ReminderConsumer(reminderProcessor);
    }

    // Builds a wake-up message with the supplied identifier value.
    private Map<String, Object> message(Object reminderId) {

        return Map.of(
                "reminderId", reminderId,
                "eventType", "REMINDER_REQUESTED"
        );
    }

    // Tests that a numeric identifier is forwarded to the processor.
    @Test
    void forwardsReminderIdToProcessor() {

        consumer.receiveReminder(message(21L));

        verify(reminderProcessor).processReminder(21L);
    }

    // Tests that a string identifier from JSON is parsed as a number.
    @Test
    void parsesStringReminderId() {

        consumer.receiveReminder(message("42"));

        verify(reminderProcessor).processReminder(42L);
    }

    // Tests that a missing identifier discards the message silently.
    @Test
    void discardsMessageWithoutReminderId() {

        assertDoesNotThrow(() -> consumer.receiveReminder(
                Map.of("eventType", "REMINDER_REQUESTED")));

        verifyNoInteractions(reminderProcessor);
    }

    // Tests that a non-numeric identifier discards the message.
    @Test
    void discardsMessageWithNonNumericReminderId() {

        assertDoesNotThrow(() -> consumer.receiveReminder(message("not-a-number")));

        verifyNoInteractions(reminderProcessor);
    }

    // Tests that processor failures are not swallowed.
    @Test
    void propagatesProcessorFailure() {

        doThrow(new IllegalStateException("processing failed"))
                .when(reminderProcessor).processReminder(21L);

        assertThrows(IllegalStateException.class,
                () -> consumer.receiveReminder(message(21L)));
    }

    // Tests that every wake-up message is processed independently.
    @Test
    void processesEachMessageIndependently() {

        consumer.receiveReminder(message(21L));
        consumer.receiveReminder(message(22L));

        verify(reminderProcessor).processReminder(21L);
        verify(reminderProcessor).processReminder(22L);
    }
}
