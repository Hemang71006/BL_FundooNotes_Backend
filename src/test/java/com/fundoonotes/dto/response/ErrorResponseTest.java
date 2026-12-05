package com.fundoonotes.dto.response;

import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Project Name : Fundoo Notes Backend
 * Module       : Global Exception Handling - Error Response DTO Test
 * Author       : Hemang
 * Date         : 14-11-2026
 *
 * Description:
 * Tests the ErrorResponse DTO returned by the global exception handler.
 * Verifies that the constructor and getters expose the timestamp, status,
 * error, message, path, and validation error details correctly.
 */

class ErrorResponseTest {

    // Tests that the all-args constructor sets every field.
    @Test
    void constructorSetsAllFields() {

        Instant timestamp = Instant.parse("2026-11-14T10:30:00Z");
        Map<String, String> errors = new LinkedHashMap<>();
        errors.put("email", "Please provide a valid email address");

        ErrorResponse response = new ErrorResponse(
                timestamp, 400, "Bad Request", "Request validation failed",
                "/api/users/register", errors);

        assertEquals(timestamp, response.getTimestamp());
        assertEquals(400, response.getStatus());
        assertEquals("Bad Request", response.getError());
        assertEquals("Request validation failed", response.getMessage());
        assertEquals("/api/users/register", response.getPath());
        assertEquals(errors, response.getValidationErrors());
    }

    // Tests that the timestamp getter returns the assigned value.
    @Test
    void getTimestampReturnsAssignedValue() {

        Instant timestamp = Instant.parse("2026-11-14T10:30:00Z");

        ErrorResponse response = new ErrorResponse(
                timestamp, 500, "Internal Server Error", "Unexpected", "/api/notes", Map.of());

        assertEquals(timestamp, response.getTimestamp());
    }

    // Tests that the status getter returns the assigned code.
    @Test
    void getStatusReturnsAssignedValue() {

        ErrorResponse response = new ErrorResponse(
                Instant.now(), 404, "Not Found", "Missing", "/api/notes/9", Map.of());

        assertEquals(404, response.getStatus());
    }

    // Tests that the validation errors map is retained.
    @Test
    void validationErrorsAreRetained() {

        Map<String, String> errors = Map.of("title", "Note title is required");

        ErrorResponse response = new ErrorResponse(
                Instant.now(), 400, "Bad Request", "Request validation failed",
                "/api/notes", errors);

        assertEquals(1, response.getValidationErrors().size());
        assertEquals("Note title is required", response.getValidationErrors().get("title"));
    }

    // Tests that a null validation error map is allowed.
    @Test
    void nullValidationErrorsAreAllowed() {

        ErrorResponse response = new ErrorResponse(
                Instant.now(), 409, "Conflict", "Conflict", "/api/labels", null);

        assertNull(response.getValidationErrors());
    }

    // Tests that the message and path getters return the assigned values.
    @Test
    void messageAndPathGettersReturnAssignedValues() {

        ErrorResponse response = new ErrorResponse(
                Instant.now(), 401, "Unauthorized", "Authentication required",
                "/api/notes", Map.of());

        assertEquals("Authentication required", response.getMessage());
        assertEquals("/api/notes", response.getPath());
    }
}
