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

class ColorRequestValidationTest {

    private static ValidatorFactory factory;
    private static Validator validator;

    @BeforeAll
    static void setUp() {
        factory = Validation.buildDefaultValidatorFactory();
        validator = factory.getValidator();
    }

    @AfterAll
    static void tearDown() {
        factory.close();
    }

    @Test
    void noteRequestAcceptsHexColorAndEmptyColor() {
        NoteRequest request = new NoteRequest();
        request.setTitle("Note");
        request.setColor("#a1B2c3");
        assertTrue(validator.validate(request).isEmpty());

        request.setColor("");
        assertTrue(validator.validate(request).isEmpty());
    }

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
