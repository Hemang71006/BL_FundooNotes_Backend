package com.fundoonotes.messaging;

import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;

/**
 * Project Name : Fundoo Notes Backend
 * Module       : JMS Messaging - Consumer Test
 * Author       : Hemang
 * Date         : 14-11-2026
 *
 * Description:
 * Tests the user registration JMS consumer.
 * Verifies that complete and partial registration messages are processed
 * without errors so that malformed events do not break the listener.
 */

class UserRegistrationJmsConsumerTest {

    // The consumer under test.
    private final UserRegistrationJmsConsumer consumer =
            new UserRegistrationJmsConsumer();

    // Builds a complete registration message.
    private Map<String, Object> message() {

        Map<String, Object> message = new HashMap<>();

        message.put("userId", 10L);
        message.put("eventType", "USER_REGISTERED");
        message.put("registeredAt", "2026-11-15T10:30:00");

        return message;
    }

    // Tests that a complete registration message is processed.
    @Test
    void shouldProcessRegistrationMessage() {

        assertDoesNotThrow(() -> consumer.receiveRegistrationMessage(message()));
    }

    // Tests that a message containing only the user id is processed.
    @Test
    void shouldProcessMessageWithOnlyUserId() {

        Map<String, Object> message = new HashMap<>();
        message.put("userId", 11L);

        assertDoesNotThrow(() -> consumer.receiveRegistrationMessage(message));
    }

    // Tests that an empty message is processed without failure.
    @Test
    void shouldProcessEmptyMessage() {

        assertDoesNotThrow(() ->
                consumer.receiveRegistrationMessage(new HashMap<>()));
    }

    // Tests that a null user id does not break the listener.
    @Test
    void shouldProcessMessageWithNullUserId() {

        Map<String, Object> message = new HashMap<>();
        message.put("userId", null);
        message.put("eventType", "USER_REGISTERED");

        assertDoesNotThrow(() -> consumer.receiveRegistrationMessage(message));
    }

    // Tests that different event types are processed safely.
    @Test
    void shouldProcessUnexpectedEventType() {

        Map<String, Object> message = message();
        message.put("eventType", "USER_UPDATED");

        assertDoesNotThrow(() -> consumer.receiveRegistrationMessage(message));
    }

    // Tests that a string user id is tolerated by the listener.
    @Test
    void shouldProcessStringUserId() {

        Map<String, Object> message = new HashMap<>();
        message.put("userId", "12");
        message.put("eventType", "USER_REGISTERED");

        assertDoesNotThrow(() -> consumer.receiveRegistrationMessage(message));
    }
}
