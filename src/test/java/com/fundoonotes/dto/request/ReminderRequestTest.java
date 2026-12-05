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
 * Module       : RabbitMQ Messaging - Reminder Request Test
 * Author       : Hemang
 * Date         : 14-11-2026
 *
 * Description:
 * Tests the validation constraints on the ReminderRequest DTO.
 * Verifies that a reminder time is mandatory and must be in the future,
 * while valid future timestamps pass validation.
 */

class ReminderRequestTest {

    // Provides the Jakarta Validator used to check DTO constraints.
    private Validator validator;

    // Builds the validator before every test.
    @BeforeEach
    void setUp() {

        validator = Validation.buildDefaultValidatorFactory().getValidator();
    }

    // Returns the number of constraint violations for a request.
    private int violations(ReminderRequest request) {

        Set<ConstraintViolation<ReminderRequest>> result = validator.validate(request);
        return result.size();
    }

    // Tests that a future reminder time produces no violations.
    @Test
    void futureReminderTimeHasNoViolations() {

        ReminderRequest request = new ReminderRequest();
        request.setReminderAt(LocalDateTime.now().plusDays(1));

        assertEquals(0, violations(request));
    }

    // Tests that a null reminder time produces a violation.
    @Test
    void nullReminderTimeProducesViolation() {

        ReminderRequest request = new ReminderRequest();
        request.setReminderAt(null);

        assertTrue(violations(request) > 0);
    }

    // Tests that a past reminder time produces a violation.
    @Test
    void pastReminderTimeProducesViolation() {

        ReminderRequest request = new ReminderRequest();
        request.setReminderAt(LocalDateTime.now().minusDays(1));

        assertTrue(violations(request) > 0);
    }

    // Tests that a reminder time slightly in the past produces a violation.
    @Test
    void slightlyPastReminderTimeProducesViolation() {

        ReminderRequest request = new ReminderRequest();
        request.setReminderAt(LocalDateTime.now().minusMinutes(5));

        assertTrue(violations(request) > 0);
    }

    // Tests that a far-future reminder time is accepted.
    @Test
    void farFutureReminderTimeIsAccepted() {

        ReminderRequest request = new ReminderRequest();
        request.setReminderAt(LocalDateTime.now().plusYears(1));

        assertEquals(0, violations(request));
    }

    // Tests that the reminder time getter returns the assigned value.
    @Test
    void getterReturnsAssignedReminderTime() {

        LocalDateTime reminderAt = LocalDateTime.now().plusHours(2);

        ReminderRequest request = new ReminderRequest();
        request.setReminderAt(reminderAt);

        assertEquals(reminderAt, request.getReminderAt());
    }
}
