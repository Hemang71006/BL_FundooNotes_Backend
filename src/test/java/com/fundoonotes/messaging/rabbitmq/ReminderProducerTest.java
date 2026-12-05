package com.fundoonotes.messaging.rabbitmq;

import com.fundoonotes.event.ReminderEvent;
import java.time.LocalDateTime;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.amqp.rabbit.core.RabbitTemplate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;

/**
 * Project Name : Fundoo Notes Backend
 * Module       : RabbitMQ Messaging - Producer Test
 * Author       : Hemang
 * Date         : 14-11-2026
 *
 * Description:
 * Tests reminder event publishing through RabbitTemplate.
 * Verifies the exchange, routing key, message fields, and that each event is
 * published exactly once.
 */
@ExtendWith(MockitoExtension.class)
class ReminderProducerTest {

    // Mock RabbitTemplate used to observe outgoing messages.
    @Mock
    private RabbitTemplate rabbitTemplate;

    // Producer under test.
    private ReminderProducer reminderProducer;

    // Builds the producer with fixed exchange and routing key values.
    @BeforeEach
    void setUp() {

        reminderProducer = new ReminderProducer(
                rabbitTemplate,
                "fundoo.notes.exchange",
                "reminder.requested"
        );
    }

    // Builds a sample reminder event with a fixed timestamp.
    private ReminderEvent sampleEvent(long noteId, long userId) {

        return new ReminderEvent(
                noteId,
                userId,
                "test@example.com",
                "Test Note",
                LocalDateTime.of(2026, 11, 20, 10, 30)
        );
    }

    // Captures the message sent to RabbitMQ.
    private Map<?, ?> captureMessage() {

        ArgumentCaptor<Object> captor = ArgumentCaptor.forClass(Object.class);

        verify(rabbitTemplate).convertAndSend(
                eq("fundoo.notes.exchange"),
                eq("reminder.requested"),
                captor.capture()
        );

        assertInstanceOf(Map.class, captor.getValue());

        return (Map<?, ?>) captor.getValue();
    }

    // Tests that publishing sends a message using the configured route.
    @Test
    void shouldPublishReminderEvent() {

        reminderProducer.publishReminder(sampleEvent(15L, 5L));

        verify(rabbitTemplate).convertAndSend(
                eq("fundoo.notes.exchange"),
                eq("reminder.requested"),
                org.mockito.ArgumentMatchers.any(Object.class)
        );
    }

    // Tests that the message contains the note and user identifiers.
    @Test
    void messageContainsIdentifiers() {

        reminderProducer.publishReminder(sampleEvent(15L, 5L));

        Map<?, ?> message = captureMessage();

        assertEquals(15L, message.get("noteId"));
        assertEquals(5L, message.get("userId"));
    }

    // Tests that the message contains the user email and note title.
    @Test
    void messageContainsEmailAndTitle() {

        reminderProducer.publishReminder(sampleEvent(16L, 6L));

        Map<?, ?> message = captureMessage();

        assertEquals("test@example.com", message.get("userEmail"));
        assertEquals("Test Note", message.get("noteTitle"));
    }

    // Tests that the reminder time is serialized as a string.
    @Test
    void messageContainsReminderTime() {

        reminderProducer.publishReminder(sampleEvent(17L, 7L));

        assertEquals(
                "2026-11-20T10:30",
                captureMessage().get("reminderAt")
        );
    }

    // Tests that the message contains the reminder event type.
    @Test
    void messageContainsEventType() {

        reminderProducer.publishReminder(sampleEvent(18L, 8L));

        assertEquals("REMINDER_REQUESTED", captureMessage().get("eventType"));
    }

    // Tests that the message contains exactly six fields.
    @Test
    void messageContainsExpectedNumberOfFields() {

        reminderProducer.publishReminder(sampleEvent(19L, 9L));

        assertEquals(6, captureMessage().size());
    }

    // Tests that each event results in a single publish call.
    @Test
    void eachEventIsPublishedExactlyOnce() {

        reminderProducer.publishReminder(sampleEvent(20L, 10L));

        verify(rabbitTemplate, times(1)).convertAndSend(
                eq("fundoo.notes.exchange"),
                eq("reminder.requested"),
                org.mockito.ArgumentMatchers.any(Object.class)
        );
    }
}
