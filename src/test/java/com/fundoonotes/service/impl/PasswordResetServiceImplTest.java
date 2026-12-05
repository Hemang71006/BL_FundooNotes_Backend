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
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

/**
 * Project Name : Fundoo Notes Backend
 * Module       : Password Recovery - Service Implementation Test
 * Author       : Hemang
 * Date         : 14-11-2026
 *
 * Description:
 * Tests the password recovery business logic.
 * Verifies token generation and storage, privacy for unknown emails, and the
 * validation of used, expired, and invalid reset tokens.
 */

@ExtendWith(MockitoExtension.class)
class PasswordResetServiceImplTest {

    // Creates a mock user repository.
    @Mock
    private UserRepository userRepository;

    // Creates a mock reset token repository.
    @Mock
    private PasswordResetTokenRepository tokenRepository;

    // Creates a mock password encoder.
    @Mock
    private PasswordEncoder passwordEncoder;

    // Creates a mock email service.
    @Mock
    private PasswordResetEmailService emailService;

    // Injects the mocks into the service under test.
    @InjectMocks
    private PasswordResetServiceImpl passwordResetService;

    // Configures the injected configuration values used by the service.
    @BeforeEach
    void setUp() {

        ReflectionTestUtils.setField(passwordResetService, "resetUrl",
                "http://localhost:3000/reset-password");
        ReflectionTestUtils.setField(passwordResetService, "expirationMinutes", 15L);
    }

    // Builds a persisted-looking user with the given email.
    private User user(String email) {

        User user = new User();
        user.setId(1L);
        user.setEmail(email);
        user.setPassword("old-encoded-password");
        return user;
    }

    // Builds a reset token for the given user and expiry state.
    private PasswordResetToken token(User user, boolean used, LocalDateTime expiresAt) {

        PasswordResetToken token = new PasswordResetToken();
        token.setTokenHash("stored-hash");
        token.setUser(user);
        token.setUsed(used);
        token.setExpiresAt(expiresAt);
        return token;
    }

    // Tests that an unknown email does not create a token or send an email.
    @Test
    void requestPasswordResetForUnknownEmailDoesNothing() {

        when(userRepository.findByEmail("missing@example.com")).thenReturn(Optional.empty());

        passwordResetService.requestPasswordReset("missing@example.com");

        verify(tokenRepository, never()).save(any(PasswordResetToken.class));
        verifyNoInteractions(emailService);
    }

    // Tests that the email is normalized before the user lookup.
    @Test
    void requestPasswordResetNormalizesEmail() {

        User user = user("hemang@example.com");
        when(userRepository.findByEmail("hemang@example.com")).thenReturn(Optional.of(user));

        passwordResetService.requestPasswordReset("  HEMANG@EXAMPLE.COM  ");

        verify(userRepository).findByEmail("hemang@example.com");
    }

    // Tests that previous tokens are removed before a new one is created.
    @Test
    void requestPasswordResetDeletesPreviousTokens() {

        User user = user("hemang@example.com");
        when(userRepository.findByEmail("hemang@example.com")).thenReturn(Optional.of(user));

        passwordResetService.requestPasswordReset("hemang@example.com");

        verify(tokenRepository).deleteAllByUser_Id(1L);
    }

    // Tests that a hashed token is stored and an email is sent.
    @Test
    void requestPasswordResetSavesHashedTokenAndSendsEmail() {

        User user = user("hemang@example.com");
        when(userRepository.findByEmail("hemang@example.com")).thenReturn(Optional.of(user));

        passwordResetService.requestPasswordReset("hemang@example.com");

        ArgumentCaptor<PasswordResetToken> captor =
                ArgumentCaptor.forClass(PasswordResetToken.class);
        verify(tokenRepository).save(captor.capture());

        PasswordResetToken saved = captor.getValue();
        assertNotNull(saved.getTokenHash());
        assertFalse(saved.getTokenHash().isBlank());
        assertSame(user, saved.getUser());
        assertFalse(saved.isUsed());
        assertTrue(saved.getExpiresAt().isAfter(LocalDateTime.now()));

        verify(emailService).sendPasswordResetEmail(
                eq("hemang@example.com"), contains("?token="));
    }

    // Tests that an unknown reset token is rejected with HTTP 400.
    @Test
    void resetPasswordWithInvalidTokenThrowsBadRequest() {

        when(tokenRepository.findByTokenHash(anyString())).thenReturn(Optional.empty());

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> passwordResetService.resetPassword("unknown-token", "NewPassword123"));

        assertEquals(400, exception.getStatusCode().value());
    }

    // Tests that an already used token is rejected.
    @Test
    void resetPasswordWithUsedTokenThrowsBadRequest() {

        User user = user("hemang@example.com");
        PasswordResetToken token = token(user, true, LocalDateTime.now().plusMinutes(5));
        when(tokenRepository.findByTokenHash(anyString())).thenReturn(Optional.of(token));

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> passwordResetService.resetPassword("raw-token", "NewPassword123"));

        assertEquals(400, exception.getStatusCode().value());
        verify(userRepository, never()).save(any(User.class));
    }

    // Tests that an expired token is rejected.
    @Test
    void resetPasswordWithExpiredTokenThrowsBadRequest() {

        User user = user("hemang@example.com");
        PasswordResetToken token = token(user, false, LocalDateTime.now().minusMinutes(1));
        when(tokenRepository.findByTokenHash(anyString())).thenReturn(Optional.of(token));

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> passwordResetService.resetPassword("raw-token", "NewPassword123"));

        assertEquals(400, exception.getStatusCode().value());
        verify(userRepository, never()).save(any(User.class));
    }

    // Tests that a valid token updates the password and marks the token used.
    @Test
    void resetPasswordEncodesPasswordAndMarksTokenUsed() {

        User user = user("hemang@example.com");
        PasswordResetToken token = token(user, false, LocalDateTime.now().plusMinutes(5));
        when(tokenRepository.findByTokenHash(anyString())).thenReturn(Optional.of(token));
        when(passwordEncoder.encode("NewPassword123")).thenReturn("new-encoded-password");

        passwordResetService.resetPassword("raw-token", "NewPassword123");

        assertEquals("new-encoded-password", user.getPassword());
        assertTrue(token.isUsed());
        verify(userRepository).save(user);
        verify(tokenRepository).save(token);
    }
}
