package com.fundoonotes.dto.response;

import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Project Name : Fundoo Notes Backend
 * Module       : User Management - User Response DTO Test
 * Author       : Hemang
 * Date         : 14-11-2026
 *
 * Description:
 * Tests the UserResponse DTO returned after successful registration.
 * Verifies that the all-args constructor sets all fields, including the new
 * email verification flag, without exposing the password.
 */

class UserResponseTest {

    private static final LocalDateTime CREATED_AT =
            LocalDateTime.of(2026, 11, 14, 10, 30);

    // Tests that the all-args constructor sets all fields correctly.
    @Test
    void constructorSetsAllFields() {

        UserResponse response = new UserResponse(
                1L, "Hemang", "Shah", "hemang@example.com", CREATED_AT, false);

        assertEquals(1L, response.getId());
        assertEquals("Hemang", response.getFirstName());
        assertEquals("Shah", response.getLastName());
        assertEquals("hemang@example.com", response.getEmail());
        assertEquals(CREATED_AT, response.getCreatedAt());
        assertFalse(response.isEmailVerified());
    }

    // Tests that the id getter returns the assigned value.
    @Test
    void getIdReturnsAssignedValue() {

        UserResponse response = new UserResponse(
                42L, "A", "B", "a@b.com", CREATED_AT, true);

        assertEquals(42L, response.getId());
    }

    // Tests that the firstName getter returns the assigned value.
    @Test
    void getFirstNameReturnsAssignedValue() {

        UserResponse response = new UserResponse(
                1L, "Hemang", "Shah", "hemang@example.com", CREATED_AT, true);

        assertEquals("Hemang", response.getFirstName());
    }

    // Tests that the email getter returns the assigned value.
    @Test
    void getEmailReturnsAssignedValue() {

        UserResponse response = new UserResponse(
                1L, "Hemang", "Shah", "hemang@example.com", CREATED_AT, true);

        assertEquals("hemang@example.com", response.getEmail());
    }

    // Tests that the createdAt getter returns the assigned value.
    @Test
    void getCreatedAtReturnsAssignedValue() {

        UserResponse response = new UserResponse(
                1L, "Hemang", "Shah", "hemang@example.com", CREATED_AT, true);

        assertEquals(CREATED_AT, response.getCreatedAt());
    }

    // Tests that the verification flag is exposed to the client.
    @Test
    void exposesEmailVerifiedFlag() {

        UserResponse verified = new UserResponse(
                1L, "Hemang", "Shah", "hemang@example.com", CREATED_AT, true);
        UserResponse pending = new UserResponse(
                2L, "Hemang", "Shah", "other@example.com", CREATED_AT, false);

        assertTrue(verified.isEmailVerified());
        assertFalse(pending.isEmailVerified());
    }

    // Tests that the response does not expose the user's password field.
    @Test
    void responseDoesNotExposePassword() {

        UserResponse response = new UserResponse(
                1L, "Hemang", "Shah", "hemang@example.com", CREATED_AT, true);

        boolean hasPasswordField = java.util.Arrays
                .stream(response.getClass().getDeclaredFields())
                .anyMatch(field -> field.getName().equals("password"));

        assertFalse(hasPasswordField);
    }
}
