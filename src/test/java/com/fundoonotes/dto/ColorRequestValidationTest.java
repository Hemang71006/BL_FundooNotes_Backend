package com.fundoonotes.dto;

import com.fundoonotes.dto.request.LabelRequest;
import com.fundoonotes.dto.request.NoteRequest;

import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Project Name : Fundoo Notes Backend
 * Module       : Notes and Labels - Color Validation Test
 * Author       : Hemang
 * Date         : 14-11-2026
 *
 * Description:
 * Tests the optional color personalization field on note and label requests.
 * Verifies that empty or valid seven-character hex colors are accepted while
 * malformed values are rejected with a clear field-level violation.
 */

class ColorRequestValidationTest {

    private static ValidatorFactory factory;
    private static Validator validator;

    // Creates a shared validator for the DTO constraint tests.
    @BeforeAll
    static void setUp() {
        factory = Validation.buildDefaultValidatorFactory();
        validator = factory.getValidator();
    }

    // Releases the validator factory after the class finishes.
    @AfterAll
    static void tearDown() {
        factory.close();
    }

    // Tests that a note accepts a valid hex color and an empty color.
    @Test
    void noteRequestAcceptsHexColorAndEmptyColor() {
        NoteRequest request = new NoteRequest();
        request.setTitle("Note");
        request.setColor("#a1B2c3");
        assertTrue(validator.validate(request).isEmpty());

        request.setColor("");
        assertTrue(validator.validate(request).isEmpty());
    }

    // Tests that a note rejects a color that is not a hex value.
    @Test
    void noteRequestRejectsMalformedColor() {
        NoteRequest request = new NoteRequest();
        request.setTitle("Note");
        request.setColor("red");

        ConstraintViolation<NoteRequest> violation =
                validator.validate(request).iterator().next();

        assertEquals("color", violation.getPropertyPath().toString());
        assertTrue(violation.getMessage().contains("hex value"));
    }

    // Tests that a hex color without the leading hash is rejected.
    @Test
    void noteRequestRejectsColorWithoutLeadingHash() {
        NoteRequest request = new NoteRequest();
        request.setTitle("Note");
        request.setColor("123456");

        ConstraintViolation<NoteRequest> violation =
                validator.validate(request).iterator().next();

        assertEquals("color", violation.getPropertyPath().toString());
    }

    // Tests that the short three-character hex shorthand is rejected.
    @Test
    void noteRequestRejectsThreeDigitShorthand() {
        NoteRequest request = new NoteRequest();
        request.setTitle("Note");
        request.setColor("#fff");

        assertTrue(validator.validate(request).stream()
                .anyMatch(violation -> violation.getPropertyPath().toString()
                        .equals("color")));
    }

    // Tests that a label accepts a valid hex color and an empty color.
    @Test
    void labelRequestAcceptsHexColorAndEmptyColor() {
        LabelRequest request = new LabelRequest();
        request.setName("Work");
        request.setColor("#A1B2C3");
        assertTrue(validator.validate(request).isEmpty());

        request.setColor("");
        assertTrue(validator.validate(request).isEmpty());
    }

    // Tests that a label rejects a malformed color value.
    @Test
    void labelRequestRejectsMalformedColor() {
        LabelRequest request = new LabelRequest();
        request.setName("Work");
        request.setColor("123456");

        ConstraintViolation<LabelRequest> violation =
                validator.validate(request).iterator().next();

        assertEquals("color", violation.getPropertyPath().toString());
    }
}
