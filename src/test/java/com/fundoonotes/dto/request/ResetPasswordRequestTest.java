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
 * Verifies the required email, the six-digit OTP pattern, and the minimum
 * new password length.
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

    // Returns the violations for a request.
    private Set<ConstraintViolation<ResetPasswordRequest>> violations(
            ResetPasswordRequest request) {

        return validator.validate(request);
    }

    // Tests that a valid request produces no violations.
    @Test
    void validRequestHasNoViolations() {

        assertEquals(0, violations(validRequest()).size());
    }

    // Tests that a blank email produces at least one violation.
    @Test
    void blankEmailProducesViolation() {

        ResetPasswordRequest request = validRequest();
        request.setEmail("   ");

        assertTrue(violations(request).size() >= 1);
    }

    // Tests that a malformed email produces a violation.
    @Test
    void malformedEmailProducesViolation() {

        ResetPasswordRequest request = validRequest();
        request.setEmail("not-an-email");

        assertEquals(1, violations(request).size());
    }

    // Tests that a missing OTP produces a violation.
    @Test
    void missingOtpProducesViolation() {

        ResetPasswordRequest request = validRequest();
        request.setOtp(null);

        assertEquals(1, violations(request).size());
    }

    // Tests that an OTP with fewer than six digits is rejected.
    @Test
    void shortOtpProducesViolation() {

        ResetPasswordRequest request = validRequest();
        request.setOtp("12345");

        assertEquals(1, violations(request).size());
    }

    // Tests that an OTP containing non-numeric characters is rejected.
    @Test
    void nonNumericOtpProducesViolation() {

        ResetPasswordRequest request = validRequest();
        request.setOtp("12ab56");

        assertEquals(1, violations(request).size());
    }

    // Tests that a password shorter than eight characters is rejected.
    @Test
    void shortPasswordProducesViolation() {

        ResetPasswordRequest request = validRequest();
        request.setNewPassword("short");

        assertEquals(1, violations(request).size());
    }

    // Tests that an exactly eight character password is accepted.
    @Test
    void eightCharacterPasswordIsAccepted() {

        ResetPasswordRequest request = validRequest();
        request.setNewPassword("12345678");

        assertEquals(0, violations(request).size());
    }

    // Tests that a blank new password produces at least one violation.
    @Test
    void blankPasswordProducesViolations() {

        ResetPasswordRequest request = validRequest();
        request.setNewPassword("   ");

        assertTrue(violations(request).size() >= 1);
    }
}
