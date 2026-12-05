package com.fundoonotes.entity;

import org.junit.jupiter.api.Test;

import java.util.Arrays;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Project Name : Fundoo Notes Backend
 * Module       : Reminder Integration - Reminder Status Test
 * Author       : Hemang
 * Date         : 14-11-2026
 *
 * Description:
 * Tests the reminder lifecycle enumeration.
 * Verifies the supported states, ordering, and value lookup used by reminder
 * scheduling and delivery code.
 */

class ReminderStatusTest {

    // Tests that all expected lifecycle states exist.
    @Test
    void allLifecycleStatesExist() {

        assertEquals(6, ReminderStatus.values().length);
    }

    // Tests that the values contain every documented state.
    @Test
    void valuesContainEveryState() {

        assertTrue(Arrays.asList(ReminderStatus.values()).containsAll(Arrays.asList(
                ReminderStatus.PENDING,
                ReminderStatus.PROCESSING,
                ReminderStatus.SENT,
                ReminderStatus.FAILED,
                ReminderStatus.CANCELLED,
                ReminderStatus.COMPLETED
        )));
    }

    // Tests that value lookup returns the matching constant.
    @Test
    void valueOfReturnsMatchingConstant() {

        assertEquals(ReminderStatus.PENDING, ReminderStatus.valueOf("PENDING"));
        assertEquals(ReminderStatus.SENT, ReminderStatus.valueOf("SENT"));
    }

    // Tests that an unknown state name is rejected.
    @Test
    void valueOfRejectsUnknownState() {

        assertThrows(IllegalArgumentException.class,
                () -> ReminderStatus.valueOf("UNKNOWN"));
    }

    // Tests that the default lifecycle starts as pending.
    @Test
    void pendingIsTheDefaultState() {

        assertEquals(ReminderStatus.PENDING, ReminderStatus.values()[0]);
    }
}
