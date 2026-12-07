package com.fundoonotes.config;

import com.fundoonotes.config.PasswordConfig;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Project Name : Fundoo Notes Backend
 * Module       : User Management - Password Configuration Test
 * Author       : Hemang
 * Date         : 14-11-2026
 *
 * Description:
 * Tests the PasswordConfig class that configures the PasswordEncoder bean.
 * Verifies that a BCrypt encoder is created and that password hashing and
 * matching work as expected for user authentication.
 */

class PasswordConfigTest {

    // Provides the config class whose bean method is under test.
    private PasswordConfig passwordConfig;

    // Creates a fresh config instance before every test.
    @BeforeEach
    void setUp() {

        passwordConfig = new PasswordConfig();
    }

    // Verifies that the password encoder bean is not null.
    @Test
    void passwordEncoderShouldNotBeNull() {

        PasswordEncoder encoder = passwordConfig.passwordEncoder();

        assertNotNull(encoder);
    }

    // Verifies that the configured encoder is a BCrypt implementation.
    @Test
    void passwordEncoderShouldBeBCryptImplementation() {

        PasswordEncoder encoder = passwordConfig.passwordEncoder();

        assertTrue(encoder instanceof BCryptPasswordEncoder);
    }

    // Verifies that encoding a password produces a non-empty hash.
    @Test
    void encodeShouldReturnNonEmptyHashedPassword() {

        PasswordEncoder encoder = passwordConfig.passwordEncoder();

        String encoded = encoder.encode("MyPassword123");

        assertNotNull(encoded);
        assertFalse(encoded.isBlank());
        assertNotEquals("MyPassword123", encoded);
    }

    // Verifies that the encoder matches the correct password to its hash.
    @Test
    void matchesShouldReturnTrueForCorrectPassword() {

        PasswordEncoder encoder = passwordConfig.passwordEncoder();

        String encoded = encoder.encode("MyPassword123");

        assertTrue(encoder.matches("MyPassword123", encoded));
    }

    // Verifies that the encoder rejects a wrong password.
    @Test
    void matchesShouldReturnFalseForWrongPassword() {

        PasswordEncoder encoder = passwordConfig.passwordEncoder();

        String encoded = encoder.encode("MyPassword123");

        assertFalse(encoder.matches("WrongPassword", encoded));
    }

    // Verifies that encoding the same password twice produces different hashes due to salt.
    @Test
    void encodeShouldGenerateDifferentHashesForSamePassword() {

        PasswordEncoder encoder = passwordConfig.passwordEncoder();

        String firstHash = encoder.encode("MyPassword123");
        String secondHash = encoder.encode("MyPassword123");

        assertNotEquals(firstHash, secondHash);
        assertTrue(encoder.matches("MyPassword123", firstHash));
        assertTrue(encoder.matches("MyPassword123", secondHash));
    }
}
