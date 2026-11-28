
package com.fundoonotes.service.impl;

import com.fundoonotes.redis.RedisService;
import com.fundoonotes.service.PasswordResetRateLimitService;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.time.Duration;
import java.util.Locale;
import java.util.regex.Pattern;

/**
 * Project Name : Fundoo Notes Backend
 * Module       : Password Recovery - Rate Limiting
 * Author       : Hemang
 * Date         : 28-11-2026
 *
 * Description:
 * Enforces configurable email- and IP-based limits on password reset OTP
 * requests. Counters are stored in Redis with a fixed expiry window and are
 * keyed by hashed subjects so raw email addresses and IPs are not persisted.
 * Redis failures fail closed so protection is never silently disabled.
 */
@Service
public class PasswordResetRateLimitServiceImpl
        implements PasswordResetRateLimitService {

    private static final Logger logger =
            LoggerFactory.getLogger(PasswordResetRateLimitServiceImpl.class);

    private static final String EMAIL_NAMESPACE = "password-reset:email";
    private static final String IP_NAMESPACE = "password-reset:ip";

    private static final String LIMIT_MESSAGE =
            "Too many password reset requests. Please try again later.";
    private static final String UNAVAILABLE_MESSAGE =
            "Password reset is temporarily unavailable";

    private static final Pattern IP_PATTERN =
            Pattern.compile("^[0-9A-Fa-f:.%]{1,45}$");

    private final RedisService redisService;
    private final long emailLimit;
    private final long ipLimit;
    private final Duration window;

    public PasswordResetRateLimitServiceImpl(
            RedisService redisService,
            @Value("${app.password-reset.rate-limit.email-limit:5}")
            long emailLimit,
            @Value("${app.password-reset.rate-limit.ip-limit:20}")
            long ipLimit,
            @Value("${app.password-reset.rate-limit.window-minutes:15}")
            long windowMinutes
    ) {
        if (emailLimit <= 0 || ipLimit <= 0 || windowMinutes <= 0) {
            throw new IllegalStateException(
                    "Password reset rate limit values must be positive"
            );
        }

        this.redisService = redisService;
        this.emailLimit = emailLimit;
        this.ipLimit = ipLimit;
        this.window = Duration.ofMinutes(windowMinutes);
    }

    @Override
    public void enforceForgotPasswordLimit(String email, String clientIp) {

        String normalizedEmail = email == null
                ? ""
                : email.trim().toLowerCase(Locale.ROOT);

        try {
            String emailSubject = RedisService.hashValue(
                    EMAIL_NAMESPACE + ":" + normalizedEmail
            );

            long emailCount = redisService.consumeRateLimit(
                    EMAIL_NAMESPACE,
                    emailSubject,
                    window
            );

            if (emailCount > emailLimit) {
                throw tooManyRequests();
            }

            String normalizedIp = normalizeIpAddress(clientIp);

            if (normalizedIp != null) {
                String ipSubject = RedisService.hashValue(
                        IP_NAMESPACE + ":" + normalizedIp
                );

                long ipCount = redisService.consumeRateLimit(
                        IP_NAMESPACE,
                        ipSubject,
                        window
                );

                if (ipCount > ipLimit) {
                    throw tooManyRequests();
                }
            }

        } catch (ResponseStatusException exception) {
            throw exception;

        } catch (RuntimeException exception) {
            logger.error(
                    "Password reset rate limit failed; request rejected "
                            + "(errorType={})",
                    exception.getClass().getSimpleName()
            );
            throw new ResponseStatusException(
                    HttpStatus.SERVICE_UNAVAILABLE,
                    UNAVAILABLE_MESSAGE
            );
        }
    }

    private ResponseStatusException tooManyRequests() {
        return new ResponseStatusException(
                HttpStatus.TOO_MANY_REQUESTS,
                LIMIT_MESSAGE
        );
    }

    private String normalizeIpAddress(String clientIp) {
        if (clientIp == null) {
            return null;
        }

        String normalized = clientIp.trim();

        if (normalized.isEmpty()
                || "unknown".equalsIgnoreCase(normalized)
                || !IP_PATTERN.matcher(normalized).matches()) {
            return null;
        }

        return normalized;
    }
}
