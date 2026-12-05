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
 * Module       : Label Management - Request DTO Test
 * Author       : Hemang
 * Date         : 14-11-2026
 *
 * Description:
 * Tests the validation constraints on the LabelRequest DTO.
 * Verifies that blank or over-length names and over-length colors are
 * rejected while a valid label request passes validation.
 */

class LabelRequestTest {

    // Provides the Jakarta Validator used to check DTO constraints.
    private Validator validator;

    // Builds the validator before every test.
    @BeforeEach
    void setUp() {

        validator = Validation.buildDefaultValidatorFactory().getValidator();
    }

    // Returns the number of constraint violations for a given request.
    private int violations(LabelRequest request) {

        Set<ConstraintViolation<LabelRequest>> result = validator.validate(request);
        return result.size();
    }

    // Tests that a valid label request produces no violations.
    @Test
    void validLabelRequestHasNoViolations() {

        LabelRequest request = new LabelRequest();
        request.setName("Work");
        request.setColor("#ff0000");

        assertEquals(0, violations(request));
    }

    // Tests that a blank name produces a validation violation.
    @Test
    void blankNameProducesViolation() {

        LabelRequest request = new LabelRequest();
        request.setName("   ");

        assertTrue(violations(request) > 0);
    }

    // Tests that a null name produces a validation violation.
    @Test
    void nullNameProducesViolation() {

        LabelRequest request = new LabelRequest();
        request.setName(null);

        assertTrue(violations(request) > 0);
    }

    // Tests that a name over fifty characters produces a violation.
    @Test
    void nameExceedingMaxLengthProducesViolation() {

        LabelRequest request = new LabelRequest();
        request.setName("A".repeat(51));

        assertTrue(violations(request) > 0);
    }

    // Tests that a color over seven characters produces a violation.
    @Test
    void colorExceedingMaxLengthProducesViolation() {

        LabelRequest request = new LabelRequest();
        request.setName("Work");
        request.setColor("#12345678");

        assertTrue(violations(request) > 0);
    }

    // Tests that a null color is allowed because it is optional.
    @Test
    void nullColorIsAllowed() {

        LabelRequest request = new LabelRequest();
        request.setName("Work");
        request.setColor(null);

        assertEquals(0, violations(request));
    }
}
