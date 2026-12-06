package com.fundoonotes.entity;

import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Project Name : Fundoo Notes Backend
 * Module       : Password Recovery - Token Entity Test
 * Author       : Hemang
 * Date         : 14-11-2026
 *
 * Description:
 * Tests the PasswordResetToken entity fields and lifecycle behavior.
 * Verifies getters and setters, the default unused state, the owning user
 * association, and the pre-persist creation timestamp.
 */

class PasswordResetTokenTest {

    // Tests that the token id can be assigned and retrieved.
    @Test
    void tokenIdCanBeSetAndRetrieved() {

        PasswordResetToken token = new PasswordResetToken();
        token.setId(10L);

        assertEquals(10L, token.getId());
    }

    // Tests that the token hash can be assigned and retrieved.
    @Test
    void tokenHashCanBeSetAndRetrieved() {

        PasswordResetToken token = new PasswordResetToken();
        token.setTokenHash("sha-256-hash");

        assertEquals("sha-256-hash", token.getTokenHash());
    }

    // Tests that the owning user can be assigned and retrieved.
    @Test
    void tokenUserCanBeSetAndRetrieved() {

        User user = new User();
        user.setEmail("hemang@example.com");

        PasswordResetToken token = new PasswordResetToken();
        token.setUser(user);

        assertSame(user, token.getUser());
    }

    // Tests that the expiry timestamp can be assigned and retrieved.
    @Test
    void expiryCanBeSetAndRetrieved() {

        LocalDateTime expiry = LocalDateTime.of(2026, 11, 14, 10, 30);
        PasswordResetToken token = new PasswordResetToken();
        token.setExpiresAt(expiry);

        assertEquals(expiry, token.getExpiresAt());
    }

    // Tests that a new token is not marked as used.
    @Test
    void newTokenIsNotUsed() {

        PasswordResetToken token = new PasswordResetToken();

        assertFalse(token.isUsed());

        token.setUsed(true);
        assertTrue(token.isUsed());
    }

    // Tests that the pre-persist callback sets the creation timestamp.
    @Test
    void setCreationTimePopulatesCreatedAt() {

        PasswordResetToken token = new PasswordResetToken();
        assertNull(token.getCreatedAt());

        token.setCreationTime();

        assertNotNull(token.getCreatedAt());
    }
}
