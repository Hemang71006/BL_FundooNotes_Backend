package com.fundoonotes.entity;

import com.fundoonotes.entity.User;

import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Project Name : Fundoo Notes Backend
 * Module       : User Management - Entity Test
 * Author       : Hemang
 * Date         : 14-11-2026
 *
 * Description:
 * Tests the User entity fields and the automatic creation timestamp.
 * Verifies that getters and setters work and that createdAt is populated
 * before the entity is persisted.
 */

class UserTest {

    // Tests that the user id can be assigned and retrieved.
    @Test
    void userIdCanBeSetAndRetrieved() {

        User user = new User();
        user.setId(1L);

        assertEquals(1L, user.getId());
    }

    // Tests that the first name can be set and retrieved.
    @Test
    void userFirstNameCanBeSetAndRetrieved() {

        User user = new User();
        user.setFirstName("Hemang");

        assertEquals("Hemang", user.getFirstName());
    }

    // Tests that the last name can be set and retrieved.
    @Test
    void userLastNameCanBeSetAndRetrieved() {

        User user = new User();
        user.setLastName("Shah");

        assertEquals("Shah", user.getLastName());
    }

    // Tests that the email can be set and retrieved.
    @Test
    void userEmailCanBeSetAndRetrieved() {

        User user = new User();
        user.setEmail("hemang@example.com");

        assertEquals("hemang@example.com", user.getEmail());
    }

    // Tests that the createdAt timestamp is set by the pre-persist callback.
    @Test
    void createdAtIsSetBeforePersist() {

        User user = new User();
        user.setFirstName("Hemang");
        user.setLastName("Shah");
        user.setEmail("hemang@example.com");
        user.setPassword("encoded-password");

        // Simulate the JPA PrePersist callback.
        user.setCreationTime();

        assertNotNull(user.getCreatedAt());
        assertTrue(user.getCreatedAt().isBefore(LocalDateTime.now().plusSeconds(1)));
    }
}
