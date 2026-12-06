package com.fundoonotes.dto.request;

import com.fundoonotes.dto.request.LoginRequest;

import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;

import java.util.Set;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Project Name : Fundoo Notes Backend
 * Module       : Authentication - Login Request DTO Test
 * Author       : Hemang
 * Date         : 14-11-2026
 *
 * Description:
 * Tests the validation constraints on the LoginRequest DTO.
 * Verifies that blank or invalid emails and blank passwords are rejected
 * while a valid login request passes validation.
 */

class LoginRequestTest {

    // Provides the Jakarta Validator used to check DTO constraints.
    private Validator validator;

    // Builds the validator before every test.
    @BeforeEach
    void setUp() {

        validator = Validation.buildDefaultValidatorFactory().getValidator();
    }

    // Returns the number of constraint violations for a given request.
    private int violations(LoginRequest request) {

        Set<ConstraintViolation<LoginRequest>> result = validator.validate(request);
        return result.size();
    }

    // Tests that a fully valid login request produces no violations.
    @Test
    void validLoginRequestHasNoViolations() {

        LoginRequest request = new LoginRequest();
        request.setEmail("hemang@example.com");
        request.setPassword("Password@123");

        assertEquals(0, violations(request));
    }

    // Tests that a blank email produces a validation violation.
    @Test
    void blankEmailProducesViolation() {

        LoginRequest request = new LoginRequest();
        request.setEmail("   ");
        request.setPassword("Password@123");

        assertTrue(violations(request) > 0);
    }

    // Tests that an invalid email produces a validation violation.
    @Test
    void invalidEmailProducesViolation() {

        LoginRequest request = new LoginRequest();
        request.setEmail("not-an-email");
        request.setPassword("Password@123");

        assertTrue(violations(request) > 0);
    }

    // Tests that a blank password produces a validation violation.
    @Test
    void blankPasswordProducesViolation() {

        LoginRequest request = new LoginRequest();
        request.setEmail("hemang@example.com");
        request.setPassword("   ");

        assertTrue(violations(request) > 0);
    }

    // Tests that a null email produces a validation violation.
    @Test
    void nullEmailProducesViolation() {

        LoginRequest request = new LoginRequest();
        request.setEmail(null);
        request.setPassword("Password@123");

        assertTrue(violations(request) > 0);
    }

    // Tests that a null password produces a validation violation.
    @Test
    void nullPasswordProducesViolation() {

        LoginRequest request = new LoginRequest();
        request.setEmail("hemang@example.com");
        request.setPassword(null);

        assertTrue(violations(request) > 0);
    }
}
