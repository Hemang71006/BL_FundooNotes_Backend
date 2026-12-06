package com.fundoonotes.dto.request;

import com.fundoonotes.util.ReminderTime;

import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Project Name : Fundoo Notes Backend
 * Module       : RabbitMQ Messaging - Reminder Request Validation Test
 * Author       : Hemang
 * Date         : 14-11-2026
 *
 * Description:
 * Tests the validation constraints on the ReminderRequest DTO.
 * Verifies that the reminder time is required and must be in the future.
 */

class ReminderRequestValidationTest {

    // Provides the Jakarta Validator used to check DTO constraints.
    private Validator validator;

    // Builds the validator before every test.
    @BeforeEach
    void setUp() {

        validator = Validation.buildDefaultValidatorFactory().getValidator();
    }

    // Builds a request with the supplied reminder time.
    private ReminderRequest request(LocalDateTime reminderAt) {

        ReminderRequest request = new ReminderRequest();
        request.setReminderAt(reminderAt);
        return request;
    }

    // Returns the violations for a request.
    private Set<ConstraintViolation<ReminderRequest>> violations(
            ReminderRequest request) {

        return validator.validate(request);
    }

    // Tests that a future reminder time is accepted.
    @Test
    void futureReminderTimeIsAccepted() {

        assertEquals(0,
                violations(request(ReminderTime.now().plusHours(2))).size());
    }

    // Tests that a far future reminder time is accepted.
    @Test
    void farFutureReminderTimeIsAccepted() {

        assertEquals(0,
                violations(request(ReminderTime.now().plusYears(1))).size());
    }

    // Tests that a past reminder time is rejected.
    @Test
    void pastReminderTimeIsRejected() {

        assertEquals(1,
                violations(request(ReminderTime.now().minusDays(1))).size());
    }

    // Tests that a reminder time just ahead of the Kolkata clock is accepted.
    @Test
    void nearFutureReminderTimeIsAccepted() {

        assertEquals(0,
                violations(request(ReminderTime.now().plusMinutes(1))).size());
    }

    // Tests that a reminder time just behind the Kolkata clock is rejected.
    @Test
    void nearPastReminderTimeIsRejected() {

        assertEquals(1,
                violations(request(ReminderTime.now().minusMinutes(1))).size());
    }

    // Tests that a missing reminder time is rejected.
    @Test
    void missingReminderTimeIsRejected() {

        // A null value violates both the not-null and future constraints.
        assertEquals(2, violations(request(null)).size());
    }

    // Tests that violations always point at the reminderAt field.
    @Test
    void violationsPointAtReminderAtField() {

        Set<ConstraintViolation<ReminderRequest>> result =
                violations(request(null));

        assertTrue(result.stream().allMatch(violation ->
                violation.getPropertyPath().toString().equals("reminderAt")));
    }

    // Tests that a past reminder reports the custom future message.
    @Test
    void pastReminderReportsFutureMessage() {

        Set<ConstraintViolation<ReminderRequest>> result =
                violations(request(ReminderTime.now().minusDays(1)));

        assertFalse(result.isEmpty());
        assertEquals(
                "Reminder date and time must be in the future",
                result.iterator().next().getMessage());
    }
}
