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
 * Tests the validation constraints on the ResetPasswordRequest DTO.
 * Verifies that a token is required and that the new password respects the
 * minimum length while a valid request passes validation.
 */

class ResetPasswordRequestTest {

    // Provides the Jakarta Validator used to check DTO constraints.
    private Validator validator;

    // Builds the validator before every test.
    @BeforeEach
    void setUp() {

        validator = Validation.buildDefaultValidatorFactory().getValidator();
    }

    // Returns the number of constraint violations for a given request.
    private int violations(ResetPasswordRequest request) {

        Set<ConstraintViolation<ResetPasswordRequest>> result = validator.validate(request);
        return result.size();
    }

    // Tests that a valid token and password produce no violations.
    @Test
    void validRequestHasNoViolations() {

        ResetPasswordRequest request = new ResetPasswordRequest();
        request.setToken("raw-token");
        request.setNewPassword("Password@123");

        assertEquals(0, violations(request));
    }

    // Tests that a blank token produces a violation.
    @Test
    void blankTokenProducesViolation() {

        ResetPasswordRequest request = new ResetPasswordRequest();
        request.setToken("   ");
        request.setNewPassword("Password@123");

        assertTrue(violations(request) > 0);
    }

    // Tests that a null token produces a violation.
    @Test
    void nullTokenProducesViolation() {

        ResetPasswordRequest request = new ResetPasswordRequest();
        request.setToken(null);
        request.setNewPassword("Password@123");

        assertTrue(violations(request) > 0);
    }

    // Tests that a blank new password produces a violation.
    @Test
    void blankNewPasswordProducesViolation() {

        ResetPasswordRequest request = new ResetPasswordRequest();
        request.setToken("raw-token");
        request.setNewPassword("   ");

        assertTrue(violations(request) > 0);
    }

    // Tests that a password shorter than eight characters is rejected.
    @Test
    void shortNewPasswordProducesViolation() {

        ResetPasswordRequest request = new ResetPasswordRequest();
        request.setToken("raw-token");
        request.setNewPassword("short");

        assertTrue(violations(request) > 0);
    }

    // Tests that an exactly eight character password is accepted.
    @Test
    void eightCharacterPasswordIsAccepted() {

        ResetPasswordRequest request = new ResetPasswordRequest();
        request.setToken("raw-token");
        request.setNewPassword("12345678");

        assertEquals(0, violations(request));
    }
}
