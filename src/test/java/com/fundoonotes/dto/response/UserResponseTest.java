package com.fundoonotes.dto.response;

import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Project Name : Fundoo Notes Backend
 * Module       : User Management - Response DTO
 * Author       : Hemang
 * Date         : 14-11-2026
 *
 * Description:
 * Tests UserResponse DTO.
 */

class UserResponseTest {

    @Test
    void constructorSetsFields() {
        LocalDateTime now = LocalDateTime.now();
        UserResponse response = new UserResponse(1L, "Hemang", "Shah", "hemang@example.com", now);
        assertEquals(1L, response.getId());
        assertEquals("Hemang", response.getFirstName());
        assertEquals("Shah", response.getLastName());
        assertEquals("hemang@example.com", response.getEmail());
        assertEquals(now, response.getCreatedAt());
    }

    @Test
    void idCanBeRetrieved() {
        UserResponse response = new UserResponse(2L, "A", "B", "a@b.com", LocalDateTime.now());
        assertEquals(2L, response.getId());
    }

    @Test
    void firstNameCanBeRetrieved() {
        UserResponse response = new UserResponse(1L, "Hemang", "Shah", "hemang@example.com", LocalDateTime.now());
        assertEquals("Hemang", response.getFirstName());
    }

    @Test
    void emailCanBeRetrieved() {
        UserResponse response = new UserResponse(1L, "Hemang", "Shah", "hemang@example.com", LocalDateTime.now());
        assertEquals("hemang@example.com", response.getEmail());
    }

    @Test
    void createdAtCanBeRetrieved() {
        LocalDateTime now = LocalDateTime.now();
        UserResponse response = new UserResponse(1L, "Hemang", "Shah", "hemang@example.com", now);
        assertEquals(now, response.getCreatedAt());
    }
}
