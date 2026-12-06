package com.fundoonotes.redis;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Duration;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

/**
 * Project Name : Fundoo Notes Backend
 * Module       : Redis Integration - Server Test
 * Author       : Hemang
 * Date         : 14-11-2026
 *
 * Description:
 * Verifies Redis operations against the actual Redis server.
 * Covers OTP storage, lookup, overwrite and deletion, and blacklist handling.
 */

@SpringBootTest(properties = {
        // Provide test-only mail settings so the context does not depend on .env values.
        "spring.mail.host=localhost",
        "spring.mail.port=2525",
        "spring.mail.username=test@example.com",
        "spring.mail.password=test-password",
        "app.mail.from=no-reply@fundoonotes.test"
})
class RedisIntegrationTest {

    @Autowired
    private RedisService redisService;

    // Builds a unique email so parallel runs do not collide.
    private String uniqueEmail() {
        return "redis-" + UUID.randomUUID() + "@example.com";
    }

    // Verifies OTP storage, retrieval, and deletion in Redis.
    @Test
    void shouldStoreRetrieveAndDeleteOtp() {
        String email = uniqueEmail();

        redisService.storeOtp(email, "456789", Duration.ofMinutes(5));

        assertEquals("456789", redisService.getOtp(email));

        redisService.deleteOtp(email);

        assertNull(redisService.getOtp(email));
    }

    // Verifies OTP lookup is case-insensitive on the email address.
    @Test
    void shouldLookUpOtpIgnoringEmailCase() {
        String email = uniqueEmail();

        redisService.storeOtp(email.toLowerCase(), "111222", Duration.ofMinutes(5));

        assertEquals("111222", redisService.getOtp(email.toUpperCase()));
    }

    // Verifies storing an OTP again replaces the previous value.
    @Test
    void shouldOverwriteOtpOnSecondStore() {
        String email = uniqueEmail();

        redisService.storeOtp(email, "111111", Duration.ofMinutes(5));
        redisService.storeOtp(email, "222222", Duration.ofMinutes(5));

        assertEquals("222222", redisService.getOtp(email));
    }

    // Verifies deleting an OTP that does not exist is harmless.
    @Test
    void shouldDeleteMissingOtpSafely() {
        assertDoesNotThrow(
                () -> redisService.deleteOtp(uniqueEmail()));
    }

    // Verifies JWT blacklist storage and removal in Redis.
    @Test
    void shouldBlacklistAndRemoveToken() {
        String token = "test-token-" + UUID.randomUUID();

        redisService.blacklistToken(token, Duration.ofMinutes(10));

        assertTrue(redisService.isTokenBlacklisted(token));

        redisService.removeBlacklistedToken(token);

        assertFalse(redisService.isTokenBlacklisted(token));
    }

    // Verifies an expired or zero validity blacklist request is ignored.
    @Test
    void shouldIgnoreBlacklistWithZeroValidity() {
        String token = "test-token-" + UUID.randomUUID();

        redisService.blacklistToken(token, Duration.ZERO);

        assertFalse(redisService.isTokenBlacklisted(token));
    }
}
