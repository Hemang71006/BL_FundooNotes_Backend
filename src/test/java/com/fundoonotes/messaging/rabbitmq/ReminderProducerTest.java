package com.fundoonotes.messaging.rabbitmq;

import com.fundoonotes.event.ReminderEvent;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.amqp.AmqpException;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.core.MessageProperties;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.amqp.support.converter.MessageConverter;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyMap;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;

/**
 * Project Name : Fundoo Notes Backend
 * Module       : Reminder Integration - RabbitMQ Producer Test
 * Author       : Hemang
 * Date         : 14-11-2026
 *
 * Description:
 * Tests the reminder event producer.
 * Verifies exchange and routing key usage, the published payload shape, JSON
 * conversion, and resilience when the broker rejects a publish.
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
    private Map<?, ?> publishedPayload() {

        ArgumentCaptor<Object> captor =
                ArgumentCaptor.forClass(Object.class);

        verify(rabbitTemplate).convertAndSend(
                eq("fundoo.notes.exchange"),
                eq("reminder.requested"),
                captor.capture()
        );

        return (Map<?, ?>) captor.getValue();
    }

    // Tests that the reminder event is published with its identifier.
    @Test
    void shouldPublishReminderEvent() {

        reminderProducer.publishReminder(new ReminderEvent(25L));

        Map<?, ?> message = publishedPayload();

        assertEquals(25L, message.get("reminderId"));
        assertEquals("REMINDER_REQUESTED", message.get("eventType"));
    }

    // Tests that reminder messages are serialized as JSON.
    @Test
    void shouldSerializeReminderMessagesAsJson() {

        MessageConverter converter =
                new RabbitMQConfig().rabbitMessageConverter();
        Message message = converter.toMessage(
                Map.of(
                        "reminderId", 25L,
                        "eventType", "REMINDER_REQUESTED"
                ),
                new MessageProperties()
        );

        assertEquals(
                MessageProperties.CONTENT_TYPE_JSON,
                message.getMessageProperties().getContentType()
        );

        Map<?, ?> convertedMessage =
                (Map<?, ?>) converter.fromMessage(message);
        assertEquals(25, convertedMessage.get("reminderId"));
        assertEquals("REMINDER_REQUESTED", convertedMessage.get("eventType"));
    }

    // Tests that the published payload carries exactly the expected fields.
    @Test
    void shouldPublishOnlyReminderIdAndEventType() {

        reminderProducer.publishReminder(new ReminderEvent(77L));

        Map<?, ?> message = publishedPayload();

        assertEquals(2, message.size());
        assertTrue(message.containsKey("reminderId"));
        assertTrue(message.containsKey("eventType"));
    }

    // Tests that each event keeps its own identifier.
    @Test
    void shouldPublishEachEventIdentifier() {

        ReminderEvent first = new ReminderEvent(101L);

        reminderProducer.publishReminder(first);

        ArgumentCaptor<Object> captor =
                ArgumentCaptor.forClass(Object.class);
        verify(rabbitTemplate).convertAndSend(
                eq("fundoo.notes.exchange"),
                eq("reminder.requested"),
                captor.capture()
        );

        assertEquals(101L, ((Map<?, ?>) captor.getValue()).get("reminderId"));
    }

    // Tests that a broker failure is swallowed so the commit still succeeds.
    @Test
    void shouldSwallowBrokerFailure() {

        doThrow(new AmqpException("broker down"))
                .when(rabbitTemplate)
                .convertAndSend(any(String.class), any(String.class), anyMap());

        assertDoesNotThrow(
                () -> reminderProducer.publishReminder(new ReminderEvent(88L)));
    }

    // Tests that an event without an identifier is rejected before publishing.
    @Test
    void shouldRejectNullIdentifier() {

        assertThrows(NullPointerException.class,
                () -> reminderProducer.publishReminder(new ReminderEvent(null)));
    }
}
