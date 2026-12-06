package com.fundoonotes.entity;

import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.Set;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Project Name : Fundoo Notes Backend
 * Module       : Reminder Integration - Reminder Status Tests
 * Author       : Hemang
 * Date         : 14-11-2026
 *
 * Description:
 * Tests the reminder lifecycle state enum.
 * Verifies that every supported state is present exactly once and that all
 * values can be resolved from their persisted names.
 */

class ReminderStatusTest {

    // Tests that the expected lifecycle states are declared.
    @Test
    void declaresExpectedLifecycleStates() {

        Set<String> names = Arrays.stream(ReminderStatus.values())
                .map(Enum::name)
                .collect(Collectors.toSet());

        assertEquals(
                Set.of("PENDING", "PROCESSING", "SENT", "FAILED",
                        "CANCELLED", "COMPLETED"),
                names);
    }

    // Tests that pending is the first lifecycle state.
    @Test
    void pendingIsFirstState() {

        assertEquals(ReminderStatus.PENDING, ReminderStatus.values()[0]);
    }

    // Tests that every state can be resolved by name.
    @Test
    void resolvesEveryStateByName() {

        for (ReminderStatus status : ReminderStatus.values()) {
            assertSame(status, ReminderStatus.valueOf(status.name()));
        }
    }

    // Tests that processing follows pending in the lifecycle.
    @Test
    void processingIsSecondState() {

        assertEquals(ReminderStatus.PROCESSING, ReminderStatus.values()[1]);
    }

    // Tests that there are exactly six lifecycle states.
    @Test
    void declaresSixStates() {

        assertEquals(6, ReminderStatus.values().length);
    }
}
