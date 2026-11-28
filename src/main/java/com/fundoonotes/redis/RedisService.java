package com.fundoonotes.redis;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Duration;
import java.util.HexFormat;
import java.util.List;

import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.data.redis.core.script.RedisScript;
import org.springframework.data.redis.serializer.GenericToStringSerializer;
import org.springframework.data.redis.serializer.RedisSerializer;
import org.springframework.stereotype.Service;

// Provides reusable operations for storing temporary data in Redis.
@Service
public class RedisService {

    private static final String OTP_PREFIX = "fundoo:otp:";
    private static final String BLACKLIST_PREFIX = "fundoo:blacklist:";
    private static final String RATE_LIMIT_PREFIX = "fundoo:ratelimit:";

    private static final RedisScript<Long> RATE_LIMIT_SCRIPT =
            new DefaultRedisScript<>("""
                    local current = redis.call('INCR', KEYS[1])
                    if current == 1 then
                        redis.call('PEXPIRE', KEYS[1], ARGV[1])
                    end
                    return current
                    """, Long.class);

    private static final RedisSerializer<Long> LONG_SERIALIZER =
            new GenericToStringSerializer<>(Long.class);

    private final RedisTemplate<String, String> redisTemplate;

    // Injects the configured Redis template.
    public RedisService(RedisTemplate<String, String> redisTemplate) {
        this.redisTemplate = redisTemplate;
    }

    // Stores an OTP with an automatic expiration time.
    public void storeOtp(String email, String otp, Duration expiry) {
        redisTemplate.opsForValue().set(
                OTP_PREFIX + email.toLowerCase(),
                otp,
                expiry
        );
    }

    // Retrieves the OTP associated with an email address.
    public String getOtp(String email) {
        return redisTemplate.opsForValue().get(
                OTP_PREFIX + email.toLowerCase()
        );
    }

    // Deletes an OTP after successful verification.
    public void deleteOtp(String email) {
        redisTemplate.delete(OTP_PREFIX + email.toLowerCase());
    }

    // Stores a hashed JWT identifier in the blacklist until its expiry.
    public void blacklistToken(String token, Duration remainingValidity) {
        if (remainingValidity == null || remainingValidity.isZero()
                || remainingValidity.isNegative()) {
            return;
        }

        String tokenHash = hashToken(token);

        redisTemplate.opsForValue().set(
                BLACKLIST_PREFIX + tokenHash,
                "REVOKED",
                remainingValidity
        );
    }

    // Checks whether a JWT token has been blacklisted.
    public boolean isTokenBlacklisted(String token) {
        String tokenHash = hashToken(token);

        return Boolean.TRUE.equals(
                redisTemplate.hasKey(BLACKLIST_PREFIX + tokenHash)
        );
    }

    // Removes a token from the blacklist.
    public void removeBlacklistedToken(String token) {
        String tokenHash = hashToken(token);

        redisTemplate.delete(BLACKLIST_PREFIX + tokenHash);
    }

    // Atomically increments a fixed-window counter and sets its expiry on first use.
    public long consumeRateLimit(
            String namespace,
            String subject,
            Duration window
    ) {
        if (namespace == null || namespace.isBlank()) {
            throw new IllegalArgumentException(
                    "Rate limit namespace must not be blank"
            );
        }

        if (subject == null || subject.isBlank()) {
            throw new IllegalArgumentException(
                    "Rate limit subject must not be blank"
            );
        }

        if (window == null || window.isZero() || window.isNegative()) {
            throw new IllegalArgumentException(
                    "Rate limit window must be positive"
            );
        }

        String key = RATE_LIMIT_PREFIX + namespace + ":" + subject;

        Long count = redisTemplate.execute(
                RATE_LIMIT_SCRIPT,
                LONG_SERIALIZER,
                LONG_SERIALIZER,
                List.of(key),
                window.toMillis()
        );

        if (count == null) {
            throw new IllegalStateException(
                    "Redis rate limit counter returned no value"
            );
        }

        return count;
    }

    // Hashes tokens so the original JWT is not stored in Redis.
    private String hashToken(String token) {
        return hashValue(token);
    }

    // Hashes sensitive subjects before they are used in Redis keys.
    public static String hashValue(String value) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");

            byte[] hash = digest.digest(
                    value.getBytes(StandardCharsets.UTF_8)
            );

            return HexFormat.of().formatHex(hash);

        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException("SHA-256 algorithm is unavailable", exception);
        }
    }
}