package com.fundoonotes.dto.request;

import com.fundoonotes.dto.request.RegisterRequest;

import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;

import java.util.Set;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Project Name : Fundoo Notes Backend
 * Module       : User Management - Register Request DTO Test
 * Author       : Hemang
 * Date         : 14-11-2026
 *
 * Description:
 * Tests the validation constraints on the RegisterRequest DTO.
 * Verifies that blank names, invalid emails, and short passwords
 * are rejected while a valid registration request passes validation.
 */

class RegisterRequestTest {

    // Provides the Jakarta Validator used to check DTO constraints.
    private Validator validator;

    // Builds the validator before every test.
    @BeforeEach
    void setUp() {

        validator = Validation.buildDefaultValidatorFactory().getValidator();
    }

    // Returns the number of constraint violations for a given request.
    private int violations(RegisterRequest request) {

        Set<ConstraintViolation<RegisterRequest>> result = validator.validate(request);
        return result.size();
    }

    // Tests that a fully valid register request produces no violations.
    @Test
    void validRegisterRequestHasNoViolations() {

        RegisterRequest request = new RegisterRequest();
        request.setFirstName("Hemang");
        request.setLastName("Shah");
        request.setEmail("hemang@example.com");
        request.setPassword("MyPassword123");

        assertEquals(0, violations(request));
    }

    // Tests that a blank first name produces a validation violation.
    @Test
    void blankFirstNameProducesViolation() {

        RegisterRequest request = new RegisterRequest();
        request.setFirstName("   ");
        request.setLastName("Shah");
        request.setEmail("hemang@example.com");
        request.setPassword("MyPassword123");

        assertTrue(violations(request) > 0);
    }

    // Tests that a blank last name produces a validation violation.
    @Test
    void blankLastNameProducesViolation() {

        RegisterRequest request = new RegisterRequest();
        request.setFirstName("Hemang");
        request.setLastName("   ");
        request.setEmail("hemang@example.com");
        request.setPassword("MyPassword123");

        assertTrue(violations(request) > 0);
    }

    // Tests that an invalid email produces a validation violation.
    @Test
    void invalidEmailProducesViolation() {

        RegisterRequest request = new RegisterRequest();
        request.setFirstName("Hemang");
        request.setLastName("Shah");
        request.setEmail("not-an-email");
        request.setPassword("MyPassword123");

        assertTrue(violations(request) > 0);
    }

    // Tests that a password shorter than eight characters produces a violation.
    @Test
    void shortPasswordProducesViolation() {

        RegisterRequest request = new RegisterRequest();
        request.setFirstName("Hemang");
        request.setLastName("Shah");
        request.setEmail("hemang@example.com");
        request.setPassword("123");

        assertTrue(violations(request) > 0);
    }

    // Tests that a blank email produces a validation violation.
    @Test
    void blankEmailProducesViolation() {

        RegisterRequest request = new RegisterRequest();
        request.setFirstName("Hemang");
        request.setLastName("Shah");
        request.setEmail("   ");
        request.setPassword("MyPassword123");

        assertTrue(violations(request) > 0);
    }
}
