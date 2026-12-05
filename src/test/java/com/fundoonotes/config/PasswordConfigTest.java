package com.fundoonotes.config;

import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.password.PasswordEncoder;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Project Name : Fundoo Notes Backend
 * Module       : User Management - Password Configuration
 * Author       : Hemang
 * Date         : 14-11-2026
 *
 * Description:
 * Tests the PasswordConfig bean registration.
 */

class PasswordConfigTest {

    @Test
    void passwordEncoderBeanIsNotNull() {
        PasswordConfig config = new PasswordConfig();
        PasswordEncoder encoder = config.passwordEncoder();
        assertNotNull(encoder);
    }

    @Test
    void passwordEncoderUsesBCrypt() {
        PasswordConfig config = new PasswordConfig();
        PasswordEncoder encoder = config.passwordEncoder();
        String encoded = encoder.encode("secret");
        assertTrue(encoder.matches("secret", encoded));
    }

    @Test
    void differentEncodingsProduceDifferentHashes() {
        PasswordConfig config = new PasswordConfig();
        PasswordEncoder encoder = config.passwordEncoder();
        String first = encoder.encode("secret");
        String second = encoder.encode("secret");
        assertNotEquals(first, second);
    }

    @Test
    void wrongPasswordDoesNotMatch() {
        PasswordConfig config = new PasswordConfig();
        PasswordEncoder encoder = config.passwordEncoder();
        String encoded = encoder.encode("secret");
        assertFalse(encoder.matches("wrong", encoded));
    }

    @Test
    void encodedPasswordIsNotEmpty() {
        PasswordConfig config = new PasswordConfig();
        PasswordEncoder encoder = config.passwordEncoder();
        String encoded = encoder.encode("secret");
        assertFalse(encoded.isBlank());
    }
}
