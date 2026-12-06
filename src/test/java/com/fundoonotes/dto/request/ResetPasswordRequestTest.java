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
 * Tests the validation constraints on the token-based ResetPasswordRequest DTO.
 * Verifies the required reset token and the minimum new password length.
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
        request.setToken("reset-token");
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

    // Tests that a blank reset token produces a violation.
    @Test
    void blankTokenProducesViolation() {

        ResetPasswordRequest request = validRequest();
        request.setToken("   ");

        assertEquals(1, violations(request).size());
    }

    // Tests that a missing reset token produces a violation.
    @Test
    void missingTokenProducesViolation() {

        ResetPasswordRequest request = validRequest();
        request.setToken(null);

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

    // Tests that a blank new password produces violations.
    @Test
    void blankPasswordProducesViolations() {

        ResetPasswordRequest request = validRequest();
        request.setNewPassword("   ");

        assertTrue(violations(request).size() >= 1);
    }
}
