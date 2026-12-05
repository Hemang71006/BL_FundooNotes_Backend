package com.fundoonotes.dto.request;

import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Project Name : Fundoo Notes Backend
 * Module       : User Management - Request DTO
 * Author       : Hemang
 * Date         : 14-11-2026
 *
 * Description:
 * Tests validation rules of RegisterRequest.
 */

class RegisterRequestTest {

    private static Validator validator;

    @BeforeAll
    static void setup() {
        ValidatorFactory factory = Validation.buildDefaultValidatorFactory();
        validator = factory.getValidator();
    }

    @Test
    void validRequestHasNoViolations() {
        RegisterRequest request = new RegisterRequest();
        request.setFirstName("Hemang");
        request.setLastName("Shah");
        request.setEmail("hemang@example.com");
        request.setPassword("MyPassword123");
        Set<ConstraintViolation<RegisterRequest>> violations = validator.validate(request);
        assertTrue(violations.isEmpty());
    }

    @Test
    void blankFirstNameIsInvalid() {
        RegisterRequest request = new RegisterRequest();
        request.setFirstName(" ");
        request.setLastName("Shah");
        request.setEmail("hemang@example.com");
        request.setPassword("MyPassword123");
        assertFalse(validator.validate(request).isEmpty());
    }

    @Test
    void invalidEmailIsInvalid() {
        RegisterRequest request = new RegisterRequest();
        request.setFirstName("Hemang");
        request.setLastName("Shah");
        request.setEmail("invalid");
        request.setPassword("MyPassword123");
        assertFalse(validator.validate(request).isEmpty());
    }

    @Test
    void shortPasswordIsInvalid() {
        RegisterRequest request = new RegisterRequest();
        request.setFirstName("Hemang");
        request.setLastName("Shah");
        request.setEmail("hemang@example.com");
        request.setPassword("123");
        assertFalse(validator.validate(request).isEmpty());
    }

    @Test
    void gettersAndSettersWork() {
        RegisterRequest request = new RegisterRequest();
        request.setFirstName("Hemang");
        assertEquals("Hemang", request.getFirstName());
    }
}
