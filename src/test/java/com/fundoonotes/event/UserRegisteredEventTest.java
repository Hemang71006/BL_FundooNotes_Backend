package com.fundoonotes.event;

import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Project Name : Fundoo Notes Backend
 * Module       : JMS Messaging - User Registration Event Test
 * Author       : Hemang
 * Date         : 14-11-2026
 *
 * Description:
 * Tests the UserRegisteredEvent record used for asynchronous messaging.
 * Verifies accessor values, equality, hashing, string representation, and
 * tolerance of a missing registration timestamp.
 */

class UserRegisteredEventTest {

    // Tests that the userId accessor returns the supplied value.
    @Test
    void userIdAccessorReturnsValue() {

        UserRegisteredEvent event =
                new UserRegisteredEvent(11L, LocalDateTime.now());

        assertEquals(11L, event.userId());
    }

    // Tests that the registeredAt accessor returns the supplied value.
    @Test
    void registeredAtAccessorReturnsValue() {

        LocalDateTime timestamp = LocalDateTime.of(2026, 11, 14, 9, 15);
        UserRegisteredEvent event = new UserRegisteredEvent(12L, timestamp);

        assertEquals(timestamp, event.registeredAt());
    }

    // Tests that two events with the same values are equal.
    @Test
    void eventsWithSameValuesAreEqual() {

        LocalDateTime timestamp = LocalDateTime.of(2026, 11, 14, 9, 15);

        UserRegisteredEvent first = new UserRegisteredEvent(13L, timestamp);
        UserRegisteredEvent second = new UserRegisteredEvent(13L, timestamp);

        assertEquals(first, second);
        assertEquals(first.hashCode(), second.hashCode());
    }

    // Tests that events with different user ids are not equal.
    @Test
    void eventsWithDifferentIdsAreNotEqual() {

        LocalDateTime timestamp = LocalDateTime.of(2026, 11, 14, 9, 15);

        UserRegisteredEvent first = new UserRegisteredEvent(14L, timestamp);
        UserRegisteredEvent second = new UserRegisteredEvent(15L, timestamp);

        assertNotEquals(first, second);
    }

    // Tests that the string representation contains the user id.
    @Test
    void toStringContainsUserId() {

        UserRegisteredEvent event =
                new UserRegisteredEvent(16L, LocalDateTime.now());

        assertTrue(event.toString().contains("16"));
    }

    // Tests that a null registration timestamp is allowed.
    @Test
    void nullRegisteredAtIsAllowed() {

        UserRegisteredEvent event = new UserRegisteredEvent(17L, null);

        assertNull(event.registeredAt());
    }
}
