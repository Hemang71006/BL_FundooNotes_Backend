package com.fundoonotes.validation;

import com.fundoonotes.util.ReminderTime;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Project Name : Fundoo Notes Backend
 * Module       : Reminder Integration - Future Kolkata Validator Tests
 * Author       : Hemang
 * Date         : 14-11-2026
 *
 * Description:
 * Tests the custom bean validation constraint used by reminder requests.
 * Verifies that reminder wall-clock values must be in the future according
 * to the Asia/Kolkata clock.
 */

class FutureKolkataValidatorTest {

    // Validator under test.
    private FutureKolkataValidator validator;

    // Creates a fresh validator for every test.
    @BeforeEach
    void setUp() {

        validator = new FutureKolkataValidator();
    }

    // Tests that a null reminder time is invalid.
    @Test
    void rejectsNullValue() {

        assertFalse(validator.isValid(null, null));
    }

    // Tests that a past reminder time is invalid.
    @Test
    void rejectsPastValue() {

        assertFalse(validator.isValid(
                ReminderTime.now().minusMinutes(1), null));
    }

    // Tests that a future reminder time is valid.
    @Test
    void acceptsFutureValue() {

        assertTrue(validator.isValid(
                ReminderTime.now().plusMinutes(5), null));
    }

    // Tests that a far future reminder time is valid.
    @Test
    void acceptsFarFutureValue() {

        assertTrue(validator.isValid(
                ReminderTime.now().plusYears(1), null));
    }

    // Tests that a reminder value one second in the future is valid.
    @Test
    void acceptsNearFutureValue() {

        assertTrue(validator.isValid(
                LocalDateTime.now(ReminderTime.ZONE).plusSeconds(2), null));
    }
}
