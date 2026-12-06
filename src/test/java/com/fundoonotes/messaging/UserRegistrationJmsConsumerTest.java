package com.fundoonotes.messaging;

import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;

/**
 * Project Name : Fundoo Notes Backend
 * Module       : JMS Messaging - User Registration Consumer Test
 * Author       : Hemang
 * Date         : 14-11-2026
 *
 * Description:
 * Tests the JMS consumer that logs user registration events.
 * Verifies that complete and partial messages are handled without errors.
 */

class UserRegistrationJmsConsumerTest {

    // Consumer under test.
    private final UserRegistrationJmsConsumer consumer =
            new UserRegistrationJmsConsumer();

    // Tests that a complete registration message is consumed safely.
    @Test
    void shouldConsumeCompleteRegistrationMessage() {

        Map<String, Object> message = new HashMap<>();
        message.put("eventType", "USER_REGISTERED");
        message.put("userId", 11L);

        assertDoesNotThrow(() -> consumer.receiveRegistrationMessage(message));
    }

    // Tests that a message with a string user id is consumed safely.
    @Test
    void shouldConsumeStringUserId() {

        Map<String, Object> message = new HashMap<>();
        message.put("eventType", "USER_REGISTERED");
        message.put("userId", "11");

        assertDoesNotThrow(() -> consumer.receiveRegistrationMessage(message));
    }

    // Tests that a message without a user id is consumed safely.
    @Test
    void shouldConsumeMessageWithoutUserId() {

        Map<String, Object> message = new HashMap<>();
        message.put("eventType", "USER_REGISTERED");

        assertDoesNotThrow(() -> consumer.receiveRegistrationMessage(message));
    }

    // Tests that a message without an event type is consumed safely.
    @Test
    void shouldConsumeMessageWithoutEventType() {

        Map<String, Object> message = new HashMap<>();
        message.put("userId", 11L);

        assertDoesNotThrow(() -> consumer.receiveRegistrationMessage(message));
    }

    // Tests that an empty message is consumed safely.
    @Test
    void shouldConsumeEmptyMessage() {

        assertDoesNotThrow(
                () -> consumer.receiveRegistrationMessage(Map.of()));
    }

    // Tests that a message with a null user id is consumed safely.
    @Test
    void shouldConsumeNullUserId() {

        Map<String, Object> message = new HashMap<>();
        message.put("eventType", "USER_REGISTERED");
        message.put("userId", null);

        assertDoesNotThrow(() -> consumer.receiveRegistrationMessage(message));
    }
}
