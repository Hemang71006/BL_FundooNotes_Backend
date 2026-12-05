package com.fundoonotes.dto.request;

import com.fundoonotes.util.ReminderTime;

import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;

import java.util.Set;
import java.util.TimeZone;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/*
 * Project Name : Fundoo Notes Backend
 * Description  : Verifies reminder validation uses Asia/Kolkata consistently.
 * Author       : Hemang
 * Date         : 14-11-2026
 */
class ReminderRequestValidationTest {

    @Test
    void shouldValidateAgainstKolkataWhenJvmUsesAnotherZone() {

        TimeZone originalTimeZone = TimeZone.getDefault();

        try {
            TimeZone.setDefault(TimeZone.getTimeZone("UTC"));

            try (ValidatorFactory factory =
                         Validation.buildDefaultValidatorFactory()) {

                Validator validator = factory.getValidator();

                ReminderRequest pastRequest = new ReminderRequest();
                pastRequest.setReminderAt(
                        ReminderTime.now().minusMinutes(30));

                Set<ConstraintViolation<ReminderRequest>> violations =
                        validator.validate(pastRequest);

                assertEquals(1, violations.size());
                assertEquals(
                        "reminderAt",
                        violations.iterator().next()
                                .getPropertyPath().toString());
                assertEquals(
                        "Reminder date and time must be in the future",
                        violations.iterator().next().getMessage());

                ReminderRequest futureRequest = new ReminderRequest();
                futureRequest.setReminderAt(
                        ReminderTime.now().plusMinutes(30));

                assertTrue(validator.validate(futureRequest).isEmpty());
            }
        } finally {
            TimeZone.setDefault(originalTimeZone);
        }
    }

    // Tests that a missing reminder time violates the not-null rule.
    @Test
    void shouldRejectMissingReminderTime() {

        Validator validator =
                Validation.buildDefaultValidatorFactory().getValidator();

        ReminderRequest request = new ReminderRequest();
        request.setReminderAt(null);

        Set<ConstraintViolation<ReminderRequest>> violations =
                validator.validate(request);

        // A null value violates both the not-null and future-time constraints.
        assertEquals(2, violations.size());
        assertTrue(violations.stream().allMatch(violation ->
                violation.getPropertyPath().toString().equals("reminderAt")));
    }

    // Tests that a future time is accepted without any violations.
    @Test
    void shouldAcceptFutureReminderTime() {

        Validator validator =
                Validation.buildDefaultValidatorFactory().getValidator();

        ReminderRequest request = new ReminderRequest();
        request.setReminderAt(ReminderTime.now().plusHours(2));

        assertTrue(validator.validate(request).isEmpty());
    }

    // Tests that a timestamp one day in the past is rejected.
    @Test
    void shouldRejectPastReminderTime() {

        Validator validator =
                Validation.buildDefaultValidatorFactory().getValidator();

        ReminderRequest request = new ReminderRequest();
        request.setReminderAt(ReminderTime.now().minusDays(1));

        assertTrue(validator.validate(request).size() == 1);
    }

    // Tests that a far future reminder time is accepted.
    @Test
    void shouldAcceptFarFutureReminderTime() {

        Validator validator =
                Validation.buildDefaultValidatorFactory().getValidator();

        ReminderRequest request = new ReminderRequest();
        request.setReminderAt(ReminderTime.now().plusYears(1));

        assertTrue(validator.validate(request).isEmpty());
    }
}
