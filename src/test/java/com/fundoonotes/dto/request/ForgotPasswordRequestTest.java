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
 * Module       : Password Recovery - Forgot Password Request Test
 * Author       : Hemang
 * Date         : 14-11-2026
 *
 * Description:
 * Tests the validation constraints on the ForgotPasswordRequest DTO.
 * Verifies that missing or malformed email addresses are rejected while a
 * valid email address passes validation.
 */

class ForgotPasswordRequestTest {

    // Provides the Jakarta Validator used to check DTO constraints.
    private Validator validator;

    // Builds the validator before every test.
    @BeforeEach
    void setUp() {

        validator = Validation.buildDefaultValidatorFactory().getValidator();
    }

    // Returns the number of constraint violations for a given request.
    private int violations(ForgotPasswordRequest request) {

        Set<ConstraintViolation<ForgotPasswordRequest>> result = validator.validate(request);
        return result.size();
    }

    // Tests that a valid email address produces no violations.
    @Test
    void validEmailHasNoViolations() {

        ForgotPasswordRequest request = new ForgotPasswordRequest();
        request.setEmail("hemang@example.com");

        assertEquals(0, violations(request));
    }

    // Tests that a blank email produces a violation.
    @Test
    void blankEmailProducesViolation() {

        ForgotPasswordRequest request = new ForgotPasswordRequest();
        request.setEmail("   ");

        assertTrue(violations(request) > 0);
    }

    // Tests that a null email produces a violation.
    @Test
    void nullEmailProducesViolation() {

        ForgotPasswordRequest request = new ForgotPasswordRequest();
        request.setEmail(null);

        assertTrue(violations(request) > 0);
    }

    // Tests that a malformed email address produces a violation.
    @Test
    void malformedEmailProducesViolation() {

        ForgotPasswordRequest request = new ForgotPasswordRequest();
        request.setEmail("not-an-email");

        assertTrue(violations(request) > 0);
    }

    // Tests that an email without a domain produces a violation.
    @Test
    void emailWithoutDomainProducesViolation() {

        ForgotPasswordRequest request = new ForgotPasswordRequest();
        request.setEmail("hemang@");

        assertTrue(violations(request) > 0);
    }
}
