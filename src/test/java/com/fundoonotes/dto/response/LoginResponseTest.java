package com.fundoonotes.dto.response;

import com.fundoonotes.dto.response.LoginResponse;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Project Name : Fundoo Notes Backend
 * Module       : Authentication - Login Response DTO Test
 * Author       : Hemang
 * Date         : 14-11-2026
 *
 * Description:
 * Tests the LoginResponse DTO returned after successful authentication.
 * Verifies that the all-args constructor sets all fields and that each
 * getter returns the correct token and user information.
 */

class LoginResponseTest {

    // Tests that the all-args constructor sets all fields correctly.
    @Test
    void constructorSetsAllFields() {

        LoginResponse response = new LoginResponse(
                "test-jwt-token",
                "Bearer",
                "hemang@example.com",
                "Login successful"
        );

        assertEquals("test-jwt-token", response.getToken());
        assertEquals("Bearer", response.getTokenType());
        assertEquals("hemang@example.com", response.getEmail());
        assertEquals("Login successful", response.getMessage());
    }

    // Tests that the token getter returns the assigned value.
    @Test
    void getTokenReturnsAssignedValue() {

        LoginResponse response = new LoginResponse("abc-token", "Bearer", "a@b.com", "ok");

        assertEquals("abc-token", response.getToken());
    }

    // Tests that the tokenType getter returns the assigned value.
    @Test
    void getTokenTypeReturnsAssignedValue() {

        LoginResponse response = new LoginResponse("abc-token", "Bearer", "a@b.com", "ok");

        assertEquals("Bearer", response.getTokenType());
    }

    // Tests that the email getter returns the assigned value.
    @Test
    void getEmailReturnsAssignedValue() {

        LoginResponse response = new LoginResponse("abc-token", "Bearer", "hemang@example.com", "ok");

        assertEquals("hemang@example.com", response.getEmail());
    }

    // Tests that the message getter returns the assigned value.
    @Test
    void getMessageReturnsAssignedValue() {

        LoginResponse response = new LoginResponse("abc-token", "Bearer", "a@b.com", "Login successful");

        assertEquals("Login successful", response.getMessage());
    }
}
