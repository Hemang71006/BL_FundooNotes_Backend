package com.fundoonotes.messaging.rabbitmq;

import com.fundoonotes.event.ReminderEvent;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import org.springframework.amqp.AmqpException;
import org.springframework.amqp.rabbit.core.RabbitTemplate;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;

/**
 * Project Name : Fundoo Notes Backend
 * Module       : Reminder Integration - Producer Test
 * Author       : Hemang
 * Date         : 14-11-2026
 *
 * Description:
 * Tests the after-commit reminder producer.
 * Verifies the minimal wake-up payload, exchange and routing key usage, and
 * resilience when the broker is unavailable.
 */

@ExtendWith(MockitoExtension.class)
class ReminderProducerTest {

    // Mock template used to capture published messages.
    @Mock
    private RabbitTemplate rabbitTemplate;

    // Producer under test.
    private ReminderProducer reminderProducer;

    // Creates the producer with fixed exchange and routing key values.
    @BeforeEach
    void setUp() {

        reminderProducer = new ReminderProducer(
                rabbitTemplate,
                "fundoo.notes.exchange",
                "reminder.requested"
        );
    }

    // Captures the payload published to the broker.
    @SuppressWarnings("unchecked")
    private Map<String, Object> publishedPayload() {

        ArgumentCaptor<Object> captor = ArgumentCaptor.forClass(Object.class);

        verify(rabbitTemplate).convertAndSend(
                eq("fundoo.notes.exchange"),
                eq("reminder.requested"),
                captor.capture());

        return (Map<String, Object>) captor.getValue();
    }

    // Tests that the reminder identifier is published.
    @Test
    void publishesReminderId() {

        reminderProducer.publishReminder(new ReminderEvent(15L));

        assertEquals(15L, publishedPayload().get("reminderId"));
    }

    // Tests that the event type identifies a reminder request.
    @Test
    void publishesReminderRequestedEventType() {

        reminderProducer.publishReminder(new ReminderEvent(15L));

        assertEquals("REMINDER_REQUESTED", publishedPayload().get("eventType"));
    }

    // Tests that only the wake-up fields are published.
    @Test
    void publishesOnlyWakeUpFields() {

        reminderProducer.publishReminder(new ReminderEvent(15L));

        assertEquals(2, publishedPayload().size());
    }

    // Tests that the configured exchange and routing key are used.
    @Test
    void usesConfiguredExchangeAndRoutingKey() {

        reminderProducer.publishReminder(new ReminderEvent(15L));

        verify(rabbitTemplate).convertAndSend(
                eq("fundoo.notes.exchange"),
                eq("reminder.requested"),
                any(Object.class));
    }

    // Tests that every event is published with its own identifier.
    @Test
    void publishesEachEventIndependently() {

        reminderProducer.publishReminder(new ReminderEvent(21L));

        assertEquals(21L, publishedPayload().get("reminderId"));
    }

    // Tests that a broker failure is swallowed for durable recovery.
    @Test
    void swallowsBrokerFailure() {

        doThrow(new AmqpException("broker down"))
                .when(rabbitTemplate)
                .convertAndSend(any(String.class), any(String.class), any(Object.class));

        assertDoesNotThrow(
                () -> reminderProducer.publishReminder(new ReminderEvent(15L)));
    }
}
