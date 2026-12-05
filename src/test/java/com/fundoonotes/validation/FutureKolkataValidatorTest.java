package com.fundoonotes.validation;

import com.fundoonotes.util.ReminderTime;

import jakarta.validation.ConstraintValidatorContext;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;

/**
 * Project Name : Fundoo Notes Backend
 * Module       : Reminder Integration - Future Kolkata Validator Test
 * Author       : Hemang
 * Date         : 14-11-2026
 *
 * Description:
 * Tests the custom future time validator.
 * Verifies that future timestamps pass, and that past, current, and null
 * values are rejected against the Asia/Kolkata clock.
 */

class FutureKolkataValidatorTest {

    // Validator under test.
    private final FutureKolkataValidator validator =
            new FutureKolkataValidator();

    // Context passed to the validator; it is not used by the implementation.
    private final ConstraintValidatorContext context =
            mock(ConstraintValidatorContext.class);

    // Tests that a clearly future timestamp is valid.
    @Test
    void futureTimestampIsValid() {

        assertTrue(validator.isValid(ReminderTime.now().plusHours(1), context));
    }

    // Tests that a clearly past timestamp is invalid.
    @Test
    void pastTimestampIsInvalid() {

        assertFalse(validator.isValid(ReminderTime.now().minusHours(1), context));
    }

    // Tests that the current instant is not considered future.
    @Test
    void currentTimestampIsInvalid() {

        assertFalse(validator.isValid(ReminderTime.now().minusSeconds(1), context));
    }

    // Tests that a null timestamp is invalid.
    @Test
    void nullTimestampIsInvalid() {

        assertFalse(validator.isValid(null, context));
    }

    // Tests that a far future timestamp is valid.
    @Test
    void farFutureTimestampIsValid() {

        assertTrue(validator.isValid(ReminderTime.now().plusYears(1), context));
    }

    // Tests that a timestamp one minute ahead is valid.
    @Test
    void oneMinuteAheadIsValid() {

        assertTrue(validator.isValid(ReminderTime.now().plusMinutes(1), context));
    }
}
