package com.fundoonotes.dto.request;

import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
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
                violations(request(LocalDateTime.now().plusHours(2))).size());
    }

    // Tests that a far future reminder time is accepted.
    @Test
    void farFutureReminderTimeIsAccepted() {

        assertEquals(0,
                violations(request(LocalDateTime.now().plusYears(1))).size());
    }

    // Tests that a past reminder time is rejected.
    @Test
    void pastReminderTimeIsRejected() {

        assertEquals(1,
                violations(request(LocalDateTime.now().minusDays(1))).size());
    }

    // Tests that a missing reminder time is rejected.
    @Test
    void missingReminderTimeIsRejected() {

        // A null value violates the not-null constraint.
        assertEquals(1, violations(request(null)).size());
    }

    // Tests that violations always point at the reminderAt field.
    @Test
    void violationsPointAtReminderAtField() {

        Set<ConstraintViolation<ReminderRequest>> result =
                violations(request(null));

        assertTrue(result.stream().allMatch(violation ->
                violation.getPropertyPath().toString().equals("reminderAt")));
    }
}
