package com.fundoonotes.dto.request;

import com.fundoonotes.dto.request.NoteRequest;

import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;

import java.util.Set;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Project Name : Fundoo Notes Backend
 * Module       : Notes Management - Request DTO Test
 * Author       : Hemang
 * Date         : 14-11-2026
 *
 * Description:
 * Tests the validation constraints on the NoteRequest DTO.
 * Verifies that blank or over-length titles and descriptions are rejected
 * while a valid note request passes validation.
 */

class NoteRequestTest {

    // Provides the Jakarta Validator used to check DTO constraints.
    private Validator validator;

    // Builds the validator before every test.
    @BeforeEach
    void setUp() {

        validator = Validation.buildDefaultValidatorFactory().getValidator();
    }

    // Returns the number of constraint violations for a given request.
    private int violations(NoteRequest request) {

        Set<ConstraintViolation<NoteRequest>> result = validator.validate(request);
        return result.size();
    }

    // Tests that a fully valid note request produces no violations.
    @Test
    void validNoteRequestHasNoViolations() {

        NoteRequest request = new NoteRequest();
        request.setTitle("Study Java");
        request.setDescription("Learn Spring Boot");

        assertEquals(0, violations(request));
    }

    // Tests that a blank title produces a validation violation.
    @Test
    void blankTitleProducesViolation() {

        NoteRequest request = new NoteRequest();
        request.setTitle("   ");
        request.setDescription("Learn Spring Boot");

        assertTrue(violations(request) > 0);
    }

    // Tests that a null title produces a validation violation.
    @Test
    void nullTitleProducesViolation() {

        NoteRequest request = new NoteRequest();
        request.setTitle(null);
        request.setDescription("Learn Spring Boot");

        assertTrue(violations(request) > 0);
    }

    // Tests that a title exceeding 255 characters produces a violation.
    @Test
    void titleExceedingMaxLengthProducesViolation() {

        NoteRequest request = new NoteRequest();
        request.setTitle("A".repeat(256));
        request.setDescription("Learn Spring Boot");

        assertTrue(violations(request) > 0);
    }

    // Tests that a description exceeding 5000 characters produces a violation.
    @Test
    void descriptionExceedingMaxLengthProducesViolation() {

        NoteRequest request = new NoteRequest();
        request.setTitle("Study Java");
        request.setDescription("A".repeat(5001));

        assertTrue(violations(request) > 0);
    }
}
