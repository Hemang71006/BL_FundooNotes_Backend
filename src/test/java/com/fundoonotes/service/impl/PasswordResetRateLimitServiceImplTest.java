
package com.fundoonotes.service.impl;

import com.fundoonotes.redis.RedisService;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.redis.RedisConnectionFailureException;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.time.Duration;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;

/**
 * Project Name : Fundoo Notes Backend
 * Module       : Password Recovery - Rate Limit Service Test
 * Author       : Hemang
 * Date         : 14-11-2026
 *
 * Description:
 * Tests the per-email and per-IP fixed-window throttling for password resets.
 * Verifies boundary behaviour, hashed subjects, unreliable-IP handling, and
 * fail-closed behaviour when Redis is unavailable.
 */

@ExtendWith(MockitoExtension.class)
class PasswordResetRateLimitServiceImplTest {

    private static final String EMAIL_NAMESPACE = "password-reset:email";
    private static final String IP_NAMESPACE = "password-reset:ip";
    private static final Duration WINDOW = Duration.ofMinutes(15);

    @Mock
    private RedisService redisService;

    private PasswordResetRateLimitServiceImpl service;

    @BeforeEach
    void setUp() {
        service = new PasswordResetRateLimitServiceImpl(
                redisService,
                5L,
                20L,
                15L
        );
    }

    @Test
    void shouldAllowRequestsBelowConfiguredLimits() {

        when(redisService.consumeRateLimit(
                eq(EMAIL_NAMESPACE), anyString(), eq(WINDOW)))
                .thenReturn(1L);
        when(redisService.consumeRateLimit(
                eq(IP_NAMESPACE), anyString(), eq(WINDOW)))
                .thenReturn(1L);

        assertDoesNotThrow(() ->
                service.enforceForgotPasswordLimit(
                        "user@example.com",
                        "203.0.113.10"
                )
        );

        verify(redisService).consumeRateLimit(
                eq(EMAIL_NAMESPACE), anyString(), eq(WINDOW));
        verify(redisService).consumeRateLimit(
                eq(IP_NAMESPACE), anyString(), eq(WINDOW));
    }

    @Test
    void shouldAllowRequestsExactlyAtConfiguredLimits() {

        when(redisService.consumeRateLimit(
                eq(EMAIL_NAMESPACE), anyString(), eq(WINDOW)))
                .thenReturn(5L);
        when(redisService.consumeRateLimit(
                eq(IP_NAMESPACE), anyString(), eq(WINDOW)))
                .thenReturn(20L);

        assertDoesNotThrow(() ->
                service.enforceForgotPasswordLimit(
                        "user@example.com",
                        "203.0.113.10"
                )
        );
    }

    @Test
    void shouldRejectRequestExceedingEmailLimit() {

        when(redisService.consumeRateLimit(
                eq(EMAIL_NAMESPACE), anyString(), eq(WINDOW)))
                .thenReturn(6L);

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> service.enforceForgotPasswordLimit(
                        "user@example.com",
                        "203.0.113.10"
                )
        );

        assertEquals(HttpStatus.TOO_MANY_REQUESTS, exception.getStatusCode());
        assertEquals(
                "Too many password reset requests. Please try again later.",
                exception.getReason()
        );

        verify(redisService, never()).consumeRateLimit(
                eq(IP_NAMESPACE), anyString(), any(Duration.class));
    }

    @Test
    void shouldRejectRequestExceedingIpLimit() {

        when(redisService.consumeRateLimit(
                eq(EMAIL_NAMESPACE), anyString(), eq(WINDOW)))
                .thenReturn(1L);
        when(redisService.consumeRateLimit(
                eq(IP_NAMESPACE), anyString(), eq(WINDOW)))
                .thenReturn(21L);

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> service.enforceForgotPasswordLimit(
                        "user@example.com",
                        "203.0.113.10"
                )
        );

        assertEquals(HttpStatus.TOO_MANY_REQUESTS, exception.getStatusCode());
        assertEquals(
                "Too many password reset requests. Please try again later.",
                exception.getReason()
        );
    }

    @Test
    void shouldAllowRequestAgainAfterCounterWindowResets() {

        when(redisService.consumeRateLimit(
                eq(EMAIL_NAMESPACE), anyString(), eq(WINDOW)))
                .thenReturn(6L, 1L);
        when(redisService.consumeRateLimit(
                eq(IP_NAMESPACE), anyString(), eq(WINDOW)))
                .thenReturn(1L);

        assertThrows(
                ResponseStatusException.class,
                () -> service.enforceForgotPasswordLimit(
                        "user@example.com",
                        "203.0.113.10"
                )
        );

        assertDoesNotThrow(() ->
                service.enforceForgotPasswordLimit(
                        "user@example.com",
                        "203.0.113.10"
                )
        );
    }

    @Test
    void shouldUseDifferentHashedSubjectsForDifferentEmailsAndIps() {

        when(redisService.consumeRateLimit(
                eq(EMAIL_NAMESPACE), anyString(), eq(WINDOW)))
                .thenReturn(1L);
        when(redisService.consumeRateLimit(
                eq(IP_NAMESPACE), anyString(), eq(WINDOW)))
                .thenReturn(1L);

        service.enforceForgotPasswordLimit("a@example.com", "203.0.113.10");
        service.enforceForgotPasswordLimit("b@example.com", "203.0.113.11");

        ArgumentCaptor<String> emailSubjects =
                ArgumentCaptor.forClass(String.class);
        ArgumentCaptor<String> ipSubjects =
                ArgumentCaptor.forClass(String.class);

        verify(redisService, org.mockito.Mockito.times(2))
                .consumeRateLimit(
                        eq(EMAIL_NAMESPACE), emailSubjects.capture(), eq(WINDOW));
        verify(redisService, org.mockito.Mockito.times(2))
                .consumeRateLimit(
                        eq(IP_NAMESPACE), ipSubjects.capture(), eq(WINDOW));

        List<String> capturedEmails = emailSubjects.getAllValues();
        List<String> capturedIps = ipSubjects.getAllValues();

        assertEquals(2, capturedEmails.size());
        assertNotEquals(capturedEmails.get(0), capturedEmails.get(1));
        assertNotEquals(capturedIps.get(0), capturedIps.get(1));
    }

    @Test
    void shouldSkipIpBucketWhenIpIsNotReliable() {

        when(redisService.consumeRateLimit(
                eq(EMAIL_NAMESPACE), anyString(), eq(WINDOW)))
                .thenReturn(1L);

        assertDoesNotThrow(() ->
                service.enforceForgotPasswordLimit("user@example.com", "unknown")
        );

        verify(redisService).consumeRateLimit(
                eq(EMAIL_NAMESPACE), anyString(), eq(WINDOW));
        verify(redisService, never()).consumeRateLimit(
                eq(IP_NAMESPACE), anyString(), any(Duration.class));
    }

    @Test
    void shouldFailClosedWhenRedisIsUnavailable() {

        when(redisService.consumeRateLimit(
                eq(EMAIL_NAMESPACE), anyString(), eq(WINDOW)))
                .thenThrow(new RedisConnectionFailureException("Redis is down"));

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> service.enforceForgotPasswordLimit(
                        "user@example.com",
                        "203.0.113.10"
                )
        );

        assertEquals(HttpStatus.SERVICE_UNAVAILABLE, exception.getStatusCode());
        assertEquals(
                "Password reset is temporarily unavailable",
                exception.getReason()
        );

        verify(redisService, never()).consumeRateLimit(
                eq(IP_NAMESPACE), anyString(), any(Duration.class));
        verifyNoMoreInteractions(redisService);
    }

    @Test
    void shouldRejectNonPositiveConfiguration() {

        assertThrows(
                IllegalStateException.class,
                () -> new PasswordResetRateLimitServiceImpl(
                        redisService,
                        0L,
                        20L,
                        15L
                )
        );
    }
}
