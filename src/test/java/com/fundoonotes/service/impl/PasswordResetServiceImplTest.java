package com.fundoonotes.service.impl;

import com.fundoonotes.entity.User;
import com.fundoonotes.redis.RedisService;
import com.fundoonotes.repository.UserRepository;
import com.fundoonotes.service.PasswordResetEmailService;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.web.server.ResponseStatusException;

import java.time.Duration;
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
 * Tests the OTP-based password reset service.
 * Verifies OTP generation, Redis storage, email dispatch, OTP comparison,
 * expiry handling, and secure password updates.
 */

@ExtendWith(MockitoExtension.class)
class PasswordResetServiceImplTest {

    // Mock repository used to look up registered users.
    @Mock
    private UserRepository userRepository;

    // Mock encoder used to hash the new password.
    @Mock
    private PasswordEncoder passwordEncoder;

    // Mock email service that receives the OTP message.
    @Mock
    private PasswordResetEmailService emailService;

    // Mock Redis service that stores and deletes OTP values.
    @Mock
    private RedisService redisService;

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

    // Creates the service and injects the configured expiration property.
    @BeforeEach
    void setUp() {

        passwordResetService = new PasswordResetServiceImpl(
                userRepository,
                passwordEncoder,
                emailService,
                redisService
        );

        ReflectionTestUtils.setField(
                passwordResetService, "expirationMinutes", 15L);
    }

    // Clears any manually managed transaction synchronization state.
    @AfterEach
    void tearDown() {

        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.clearSynchronization();
        }

        TransactionSynchronizationManager.setActualTransactionActive(false);
    }

    // Tests that an unknown email is ignored without storing an OTP.
    @Test
    void requestResetForUnknownEmailDoesNothing() {

        when(userRepository.findByEmail("unknown@example.com"))
                .thenReturn(Optional.empty());

        assertDoesNotThrow(
                () -> passwordResetService.requestPasswordReset("unknown@example.com"));

        verify(redisService, never()).storeOtp(anyString(), anyString(), any());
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

    // Tests that a six-digit OTP is stored in Redis with the configured expiry.
    @Test
    void requestResetStoresSixDigitOtpWithExpiry() {

        User user = user(7L, "hemang@example.com");

        when(userRepository.findByEmail("hemang@example.com"))
                .thenReturn(Optional.of(user));

        passwordResetService.requestPasswordReset("hemang@example.com");

        ArgumentCaptor<String> otpCaptor = ArgumentCaptor.forClass(String.class);

        verify(redisService).storeOtp(
                eq("hemang@example.com"),
                otpCaptor.capture(),
                eq(Duration.ofMinutes(15)));

        String otp = otpCaptor.getValue();

        // The generated OTP must be exactly six numeric digits.
        assertEquals(6, otp.length());
        assertTrue(otp.matches("^[0-9]{6}$"));
    }

    // Tests that the generated OTP is emailed to the registered address.
    @Test
    void requestResetSendsOtpEmail() {

        User user = user(7L, "hemang@example.com");

        when(userRepository.findByEmail("hemang@example.com"))
                .thenReturn(Optional.of(user));

        passwordResetService.requestPasswordReset("hemang@example.com");

        ArgumentCaptor<String> otpCaptor = ArgumentCaptor.forClass(String.class);

        verify(emailService).sendPasswordResetOtp(
                eq("hemang@example.com"), otpCaptor.capture());

        assertTrue(otpCaptor.getValue().matches("^[0-9]{6}$"));
    }

    // Tests that an unknown email is rejected with HTTP 400.
    @Test
    void resetWithUnknownEmailIsRejected() {

        when(userRepository.findByEmail("unknown@example.com"))
                .thenReturn(Optional.empty());

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> passwordResetService.resetPassword(
                        "unknown@example.com", "123456", "Password@123"));

        assertEquals(HttpStatus.BAD_REQUEST, exception.getStatusCode());
        assertTrue(exception.getReason().contains("Invalid or expired OTP"));
    }

    // Tests that a missing stored OTP is rejected.
    @Test
    void resetWithoutStoredOtpIsRejected() {

        User user = user(7L, "hemang@example.com");

        when(userRepository.findByEmail("hemang@example.com"))
                .thenReturn(Optional.of(user));
        when(redisService.getOtp("hemang@example.com")).thenReturn(null);

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> passwordResetService.resetPassword(
                        "hemang@example.com", "123456", "Password@123"));

        assertEquals(HttpStatus.BAD_REQUEST, exception.getStatusCode());
        assertTrue(exception.getReason().contains("expired"));
    }

    // Tests that a mismatched OTP is rejected.
    @Test
    void resetWithWrongOtpIsRejected() {

        User user = user(7L, "hemang@example.com");

        when(userRepository.findByEmail("hemang@example.com"))
                .thenReturn(Optional.of(user));
        when(redisService.getOtp("hemang@example.com")).thenReturn("654321");

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> passwordResetService.resetPassword(
                        "hemang@example.com", "123456", "Password@123"));

        assertEquals(HttpStatus.BAD_REQUEST, exception.getStatusCode());
        assertTrue(exception.getReason().contains("Invalid OTP"));
        verify(passwordEncoder, never()).encode(anyString());
    }

    // Tests that a valid OTP updates the password and deletes the OTP.
    @Test
    void resetWithValidOtpUpdatesPassword() {

        User user = user(7L, "hemang@example.com");

        when(userRepository.findByEmail("hemang@example.com"))
                .thenReturn(Optional.of(user));
        when(redisService.getOtp("hemang@example.com")).thenReturn("123456");
        when(passwordEncoder.encode("Password@123"))
                .thenReturn("new-encoded-password");

        passwordResetService.resetPassword(
                "hemang@example.com", "123456", "Password@123");

        assertEquals("new-encoded-password", user.getPassword());

        verify(userRepository).save(user);
        verify(redisService).deleteOtp("hemang@example.com");
    }

    // Tests that the OTP is deleted only after an active transaction commits.
    @Test
    void resetDeletesOtpAfterCommitWhenTransactionIsActive() {

        User user = user(7L, "hemang@example.com");

        when(userRepository.findByEmail("hemang@example.com"))
                .thenReturn(Optional.of(user));
        when(redisService.getOtp("hemang@example.com")).thenReturn("123456");
        when(passwordEncoder.encode("Password@123"))
                .thenReturn("new-encoded-password");

        TransactionSynchronizationManager.initSynchronization();
        TransactionSynchronizationManager.setActualTransactionActive(true);

        passwordResetService.resetPassword(
                "hemang@example.com", "123456", "Password@123");

        // The OTP must still exist until the surrounding transaction commits.
        verify(redisService, never()).deleteOtp("hemang@example.com");

        for (TransactionSynchronization synchronization :
                TransactionSynchronizationManager.getSynchronizations()) {
            synchronization.afterCommit();
        }

        verify(redisService).deleteOtp("hemang@example.com");
    }
}
