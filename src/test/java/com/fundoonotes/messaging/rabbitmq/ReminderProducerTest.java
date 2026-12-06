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

import java.time.LocalDateTime;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;

/**
 * Project Name : Fundoo Notes Backend
 * Module       : RabbitMQ Messaging - Producer Test
 * Author       : Hemang
 * Date         : 14-11-2026
 *
 * Description:
 * Tests the reminder event producer.
 * Verifies exchange and routing key usage, the published payload fields, JSON
 * friendly reminder time conversion, and propagation of broker failures.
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

    // Tests that the note and user identifiers are published.
    @Test
    void shouldPublishNoteAndUserIdentifiers() {

        reminderProducer.publishReminder(event());

        Map<String, Object> message = publishedPayload();

        assertEquals(15L, message.get("noteId"));
        assertEquals(5L, message.get("userId"));
    }

    // Tests that the user email and note title are published.
    @Test
    void shouldPublishUserEmailAndNoteTitle() {

        reminderProducer.publishReminder(event());

        Map<String, Object> message = publishedPayload();

        assertEquals("hemang@example.com", message.get("userEmail"));
        assertEquals("Test Note", message.get("noteTitle"));
    }

    // Tests that the reminder time is published as an ISO string.
    @Test
    void shouldPublishReminderTimeAsString() {

        reminderProducer.publishReminder(event());

        Map<String, Object> message = publishedPayload();

        assertEquals("2026-11-14T10:30", message.get("reminderAt"));
    }

    // Tests that the event type identifies a reminder request.
    @Test
    void shouldPublishReminderRequestedEventType() {

        reminderProducer.publishReminder(event());

        Map<String, Object> message = publishedPayload();

        assertEquals("REMINDER_REQUESTED", message.get("eventType"));
        assertEquals(6, message.size());
    }

    // Tests that each event is published with its own identifiers.
    @Test
    void shouldPublishEachEventIndependently() {

        ReminderEvent first = new ReminderEvent(
                21L, 8L, "first@example.com", "First",
                LocalDateTime.of(2026, 11, 15, 9, 0));

        reminderProducer.publishReminder(first);

        Map<String, Object> message = publishedPayload();

        assertEquals(21L, message.get("noteId"));
        assertEquals(8L, message.get("userId"));
    }

    // Tests that broker failures propagate to the caller.
    @Test
    void shouldPropagateBrokerFailure() {

        doThrow(new AmqpException("broker down"))
                .when(rabbitTemplate)
                .convertAndSend(any(String.class), any(String.class), any(Object.class));

        assertThrows(AmqpException.class,
                () -> reminderProducer.publishReminder(event()));
    }
}
