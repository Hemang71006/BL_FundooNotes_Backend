package com.fundoonotes.entity;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Project Name : Fundoo Notes Backend
 * Module       : User Management - Entity
 * Author       : Hemang
 * Date         : 14-11-2026
 *
 * Description:
 * Tests User entity getters and setters.
 */

class UserTest {

    @Test
    void settersAndGettersWork() {
        User user = new User();
        user.setId(1L);
        user.setFirstName("Hemang");
        user.setLastName("Shah");
        user.setEmail("hemang@example.com");
        user.setPassword("encoded");
        assertEquals(1L, user.getId());
        assertEquals("Hemang", user.getFirstName());
        assertEquals("Shah", user.getLastName());
        assertEquals("hemang@example.com", user.getEmail());
        assertEquals("encoded", user.getPassword());
    }

    @Test
    void defaultIdIsNull() {
        User user = new User();
        assertNull(user.getId());
    }

    @Test
    void firstNameCanBeSet() {
        User user = new User();
        user.setFirstName("Test");
        assertEquals("Test", user.getFirstName());
    }

    @Test
    void emailCanBeSet() {
        User user = new User();
        user.setEmail("test@example.com");
        assertEquals("test@example.com", user.getEmail());
    }

    @Test
    void passwordCanBeSet() {
        User user = new User();
        user.setPassword("encoded");
        assertEquals("encoded", user.getPassword());
    }
}
