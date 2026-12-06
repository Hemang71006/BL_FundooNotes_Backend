package com.fundoonotes.service.impl;

import com.fundoonotes.entity.PasswordResetToken;
import com.fundoonotes.entity.User;
import com.fundoonotes.repository.PasswordResetTokenRepository;
import com.fundoonotes.repository.UserRepository;
import com.fundoonotes.service.PasswordResetEmailService;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

/**
 * Project Name : Fundoo Notes Backend
 * Module       : Password Recovery - Service Implementation Test
 * Author       : Hemang
 * Date         : 14-11-2026
 *
 * Description:
 * Tests the token-based password reset service.
 * Verifies token generation, email dispatch, token hashing, expiry handling,
 * reuse protection, and secure password updates.
 */

@ExtendWith(MockitoExtension.class)
class PasswordResetServiceImplTest {

    // Mock repository used to look up registered users.
    @Mock
    private UserRepository userRepository;

    // Mock repository used to persist reset tokens.
    @Mock
    private PasswordResetTokenRepository tokenRepository;

    // Mock encoder used to hash the new password.
    @Mock
    private PasswordEncoder passwordEncoder;

    // Mock email service that receives the reset link.
    @Mock
    private PasswordResetEmailService emailService;

    // Service under test.
    private PasswordResetServiceImpl passwordResetService;

    // Builds a user with the supplied id and email.
    private User user(Long id, String email) {

        User user = new User();
        user.setId(id);
        user.setEmail(email);
        user.setPassword("old-encoded-password");
        return user;
    }

    // Builds a reset token for the supplied user.
    private PasswordResetToken token(User user, boolean used, LocalDateTime expiresAt) {

        PasswordResetToken token = new PasswordResetToken();
        token.setUser(user);
        token.setUsed(used);
        token.setExpiresAt(expiresAt);
        token.setTokenHash("stored-hash");
        return token;
    }

    // Creates the service and injects the configured properties.
    @BeforeEach
    void setUp() {

        passwordResetService = new PasswordResetServiceImpl(
                userRepository,
                tokenRepository,
                passwordEncoder,
                emailService
        );

        ReflectionTestUtils.setField(
                passwordResetService, "resetUrl",
                "https://fundoonotes.test/reset-password");

        ReflectionTestUtils.setField(
                passwordResetService, "expirationMinutes", 15L);
    }

    // Tests that an unknown email is ignored without sending mail.
    @Test
    void requestResetForUnknownEmailDoesNothing() {

        when(userRepository.findByEmail("unknown@example.com"))
                .thenReturn(Optional.empty());

        assertDoesNotThrow(
                () -> passwordResetService.requestPasswordReset("unknown@example.com"));

        verify(tokenRepository, never()).save(any(PasswordResetToken.class));
        verifyNoInteractions(emailService);
    }

    // Tests that the email is normalized before the lookup.
    @Test
    void requestResetNormalizesEmail() {

        when(userRepository.findByEmail("hemang@example.com"))
                .thenReturn(Optional.empty());

        passwordResetService.requestPasswordReset("  HEMANG@Example.COM  ");

        verify(userRepository).findByEmail("hemang@example.com");
    }

    // Tests that previous tokens are removed before a new one is created.
    @Test
    void requestResetDeletesPreviousTokens() {

        User user = user(7L, "hemang@example.com");

        when(userRepository.findByEmail("hemang@example.com"))
                .thenReturn(Optional.of(user));

        passwordResetService.requestPasswordReset("hemang@example.com");

        verify(tokenRepository).deleteAllByUser_Id(7L);
    }

    // Tests that a hashed token is saved and a reset link is emailed.
    @Test
    void requestResetSavesTokenAndSendsEmail() {

        User user = user(7L, "hemang@example.com");

        when(userRepository.findByEmail("hemang@example.com"))
                .thenReturn(Optional.of(user));

        passwordResetService.requestPasswordReset("hemang@example.com");

        ArgumentCaptor<PasswordResetToken> tokenCaptor =
                ArgumentCaptor.forClass(PasswordResetToken.class);

        verify(tokenRepository).save(tokenCaptor.capture());

        PasswordResetToken saved = tokenCaptor.getValue();

        assertNotNull(saved.getTokenHash());
        assertFalse(saved.getTokenHash().isEmpty());
        assertFalse(saved.isUsed());
        assertSame(user, saved.getUser());
        assertTrue(saved.getExpiresAt().isAfter(LocalDateTime.now()));

        ArgumentCaptor<String> linkCaptor = ArgumentCaptor.forClass(String.class);

        verify(emailService).sendPasswordResetEmail(
                eq("hemang@example.com"), linkCaptor.capture());

        assertTrue(linkCaptor.getValue()
                .startsWith("https://fundoonotes.test/reset-password?token="));
    }

    // Tests that an unknown token is rejected with HTTP 400.
    @Test
    void resetWithUnknownTokenIsRejected() {

        when(tokenRepository.findByTokenHash(anyString()))
                .thenReturn(Optional.empty());

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> passwordResetService.resetPassword("unknown", "Password@123"));

        assertEquals(HttpStatus.BAD_REQUEST, exception.getStatusCode());
    }

    // Tests that an already used token is rejected.
    @Test
    void resetWithUsedTokenIsRejected() {

        PasswordResetToken usedToken = token(
                user(7L, "hemang@example.com"), true,
                LocalDateTime.now().plusMinutes(10));

        when(tokenRepository.findByTokenHash(anyString()))
                .thenReturn(Optional.of(usedToken));

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> passwordResetService.resetPassword("raw", "Password@123"));

        assertEquals(HttpStatus.BAD_REQUEST, exception.getStatusCode());
        assertTrue(exception.getReason().contains("already been used"));
    }

    // Tests that an expired token is rejected.
    @Test
    void resetWithExpiredTokenIsRejected() {

        PasswordResetToken expiredToken = token(
                user(7L, "hemang@example.com"), false,
                LocalDateTime.now().minusMinutes(1));

        when(tokenRepository.findByTokenHash(anyString()))
                .thenReturn(Optional.of(expiredToken));

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> passwordResetService.resetPassword("raw", "Password@123"));

        assertEquals(HttpStatus.BAD_REQUEST, exception.getStatusCode());
        assertTrue(exception.getReason().contains("expired"));
    }

    // Tests that a valid token updates the password and marks the token used.
    @Test
    void resetWithValidTokenUpdatesPassword() {

        User user = user(7L, "hemang@example.com");

        PasswordResetToken validToken = token(
                user, false, LocalDateTime.now().plusMinutes(10));

        when(tokenRepository.findByTokenHash(anyString()))
                .thenReturn(Optional.of(validToken));
        when(passwordEncoder.encode("Password@123"))
                .thenReturn("new-encoded-password");

        passwordResetService.resetPassword("raw-token", "Password@123");

        assertEquals("new-encoded-password", user.getPassword());
        assertTrue(validToken.isUsed());

        verify(userRepository).save(user);
        verify(tokenRepository).save(validToken);
    }
}
