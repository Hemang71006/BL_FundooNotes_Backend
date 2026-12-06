package com.fundoonotes.messaging;

import com.fundoonotes.event.UserRegisteredEvent;

import jakarta.jms.Queue;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import org.springframework.jms.core.JmsTemplate;

import java.time.LocalDateTime;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

/**
 * Project Name : Fundoo Notes Backend
 * Module       : JMS Messaging - Producer Test
 * Author       : Hemang
 * Date         : 14-11-2026
 *
 * Description:
 * Tests the user registration JMS producer.
 * Verifies that registration events are converted into queue messages with
 * the expected user id, event type, and timestamp, and that the message is
 * sent exactly once per event.
 */

@ExtendWith(MockitoExtension.class)
class UserRegistrationJmsProducerTest {

    // Mock JMS template used to observe outgoing messages.
    @Mock
    private JmsTemplate jmsTemplate;

    // Mock queue representing the configured registration destination.
    @Mock
    private Queue userRegistrationQueue;

    // Injects the mocks into the producer under test.
    @InjectMocks
    private UserRegistrationJmsProducer producer;

    // Builds a sample event with a fixed timestamp.
    private UserRegisteredEvent sampleEvent(long userId) {

        return new UserRegisteredEvent(
                userId,
                LocalDateTime.of(2026, 11, 15, 10, 30)
        );
    }

    // Captures the message sent to the registration queue.
    private Map<?, ?> captureMessage() {

        ArgumentCaptor<Object> captor = ArgumentCaptor.forClass(Object.class);

        verify(jmsTemplate).convertAndSend(eq(userRegistrationQueue), captor.capture());

        assertInstanceOf(Map.class, captor.getValue());

        return (Map<?, ?>) captor.getValue();
    }

    // Tests that publishing an event sends a message to the queue.
    @Test
    void shouldPublishRegistrationEventToQueue() {

        producer.publishRegistrationEvent(sampleEvent(10L));

        verify(jmsTemplate).convertAndSend(
                eq(userRegistrationQueue),
                any(Object.class)
        );
    }

    // Tests that the message contains the user id.
    @Test
    void messageContainsUserId() {

        producer.publishRegistrationEvent(sampleEvent(21L));

        assertEquals(21L, captureMessage().get("userId"));
    }

    // Tests that the message contains the user registered event type.
    @Test
    void messageContainsEventType() {

        producer.publishRegistrationEvent(sampleEvent(22L));

        assertEquals("USER_REGISTERED", captureMessage().get("eventType"));
    }

    // Tests that the registration timestamp is serialized as a string.
    @Test
    void messageContainsIsoTimestamp() {

        producer.publishRegistrationEvent(sampleEvent(23L));

        assertEquals("2026-11-15T10:30", captureMessage().get("registeredAt"));
    }

    // Tests that the message contains exactly three fields.
    @Test
    void messageContainsExpectedNumberOfFields() {

        producer.publishRegistrationEvent(sampleEvent(24L));

        assertEquals(3, captureMessage().size());
    }

    // Tests that each published event results in a single send.
    @Test
    void eachEventIsSentExactlyOnce() {

        producer.publishRegistrationEvent(sampleEvent(25L));

        verify(jmsTemplate, times(1)).convertAndSend(
                eq(userRegistrationQueue),
                any(Object.class)
        );
    }
}
