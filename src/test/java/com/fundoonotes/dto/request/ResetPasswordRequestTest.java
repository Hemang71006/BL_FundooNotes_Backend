package com.fundoonotes.dto.request;

import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Project Name : Fundoo Notes Backend
 * Module       : Password Recovery - Reset Password Request Test
 * Author       : Hemang
 * Date         : 14-11-2026
 *
 * Description:
 * Tests the validation constraints on the OTP-based ResetPasswordRequest DTO.
 * Verifies email format, the six digit OTP rule, and the minimum password
 * length while a valid request passes validation.
 */

class ResetPasswordRequestTest {

    // Provides the Jakarta Validator used to check DTO constraints.
    private Validator validator;

    // Builds the validator before every test.
    @BeforeEach
    void setUp() {

        validator = Validation.buildDefaultValidatorFactory().getValidator();
    }

    // Builds a valid request that individual tests can modify.
    private ResetPasswordRequest validRequest() {

        ResetPasswordRequest request = new ResetPasswordRequest();
        request.setEmail("hemang@example.com");
        request.setOtp("123456");
        request.setNewPassword("Password@123");
        return request;
    }

    // Returns the number of constraint violations for a request.
    private int violations(ResetPasswordRequest request) {

        Set<ConstraintViolation<ResetPasswordRequest>> result = validator.validate(request);
        return result.size();
    }

    // Tests that a valid request produces no violations.
    @Test
    void validRequestHasNoViolations() {

        assertEquals(0, violations(validRequest()));
    }

    // Tests that a malformed email produces a violation.
    @Test
    void malformedEmailProducesViolation() {

        ResetPasswordRequest request = validRequest();
        request.setEmail("not-an-email");

        assertTrue(violations(request) > 0);
    }

    // Tests that a blank email produces a violation.
    @Test
    void blankEmailProducesViolation() {

        ResetPasswordRequest request = validRequest();
        request.setEmail("   ");

        assertTrue(violations(request) > 0);
    }

    // Tests that an OTP with fewer than six digits produces a violation.
    @Test
    void shortOtpProducesViolation() {

        ResetPasswordRequest request = validRequest();
        request.setOtp("12345");

        assertTrue(violations(request) > 0);
    }

    // Tests that a non-numeric OTP produces a violation.
    @Test
    void nonNumericOtpProducesViolation() {

        ResetPasswordRequest request = validRequest();
        request.setOtp("12ab56");

        assertTrue(violations(request) > 0);
    }

    // Tests that a blank OTP produces a violation.
    @Test
    void blankOtpProducesViolation() {

        ResetPasswordRequest request = validRequest();
        request.setOtp("   ");

        assertTrue(violations(request) > 0);
    }

    // Tests that a password shorter than eight characters is rejected.
    @Test
    void shortPasswordProducesViolation() {

        ResetPasswordRequest request = validRequest();
        request.setNewPassword("short");

        assertTrue(violations(request) > 0);
    }

    // Tests that an exactly eight character password is accepted.
    @Test
    void eightCharacterPasswordIsAccepted() {

        ResetPasswordRequest request = validRequest();
        request.setNewPassword("12345678");

        assertEquals(0, violations(request));
    }
}
