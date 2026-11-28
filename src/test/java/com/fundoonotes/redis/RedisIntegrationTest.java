package com.fundoonotes.redis;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Duration;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

// Verifies Redis operations against the actual Redis server.
@SpringBootTest
class RedisIntegrationTest {

    @Autowired
    private RedisService redisService;

    // Verifies OTP storage, retrieval, and deletion in Redis.
    @Test
    void shouldStoreRetrieveAndDeleteOtp() {
        String email = "redis-" + UUID.randomUUID() + "@example.com";

        redisService.storeOtp(email, "456789", Duration.ofMinutes(5));

        assertEquals("456789", redisService.getOtp(email));

        redisService.deleteOtp(email);

        assertEquals(null, redisService.getOtp(email));
    }

    // Verifies that a rate-limit counter increments and resets after expiry.
    @Test
    void shouldIncrementAndExpireRateLimitCounter() throws InterruptedException {
        String namespace = "test-rate-limit-" + UUID.randomUUID();
        String subject = UUID.randomUUID().toString();
        Duration window = Duration.ofMillis(1000);

        assertEquals(
                1L,
                redisService.consumeRateLimit(namespace, subject, window)
        );
        assertEquals(
                2L,
                redisService.consumeRateLimit(namespace, subject, window)
        );

        Thread.sleep(1200);

        assertEquals(
                1L,
                redisService.consumeRateLimit(namespace, subject, window)
        );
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
}