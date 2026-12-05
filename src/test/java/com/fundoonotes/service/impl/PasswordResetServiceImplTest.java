package com.fundoonotes.service.impl;

import com.fundoonotes.entity.User;
import com.fundoonotes.redis.RedisService;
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

import java.time.Duration;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

/**
 * Project Name : Fundoo Notes Backend
 * Module       : Password Recovery - Service Test
 * Author       : Hemang
 * Date         : 14-11-2026
 *
 * Description:
 * Tests the OTP-based password recovery service.
 * Verifies secure OTP generation and storage, privacy for unknown emails, and
 * rejection of missing or incorrect OTPs before the password is changed.
 */

@ExtendWith(MockitoExtension.class)
class PasswordResetServiceImplTest {

    // Mock user repository.
    @Mock
    private UserRepository userRepository;

    // Mock password encoder.
    @Mock
    private PasswordEncoder passwordEncoder;

    // Mock email service.
    @Mock
    private PasswordResetEmailService emailService;

    // Mock Redis service that stores OTP values.
    @Mock
    private RedisService redisService;

    // Service under test.
    @InjectMocks
    private PasswordResetServiceImpl service;

    // Configures the injected expiry value.
    @BeforeEach
    void setUp() {

        ReflectionTestUtils.setField(service, "expirationMinutes", 15L);
    }

    // Builds a user with the supplied email.
    private User user(String email) {

        User user = new User();
        user.setId(1L);
        user.setEmail(email);
        user.setPassword("old-encoded-password");
        return user;
    }

    // Tests that an unknown email does not store an OTP or send email.
    @Test
    void requestPasswordResetForUnknownEmailDoesNothing() {

        when(userRepository.findByEmail("missing@example.com"))
                .thenReturn(Optional.empty());

        service.requestPasswordReset("missing@example.com");

        verify(redisService, never()).storeOtp(anyString(), anyString(), any(Duration.class));
        verifyNoInteractions(emailService);
    }

    // Tests that the email is normalized before lookup and storage.
    @Test
    void requestPasswordResetNormalizesEmail() {

        when(userRepository.findByEmail("hemang@example.com"))
                .thenReturn(Optional.of(user("hemang@example.com")));

        service.requestPasswordReset("  HEMANG@EXAMPLE.COM  ");

        verify(userRepository).findByEmail("hemang@example.com");
        verify(redisService).storeOtp(eq("hemang@example.com"), anyString(),
                eq(Duration.ofMinutes(15)));
    }

    // Tests that the stored OTP is exactly six digits and emailed.
    @Test
    void requestPasswordResetStoresAndEmailsSixDigitOtp() {

        when(userRepository.findByEmail("hemang@example.com"))
                .thenReturn(Optional.of(user("hemang@example.com")));

        service.requestPasswordReset("hemang@example.com");

        ArgumentCaptor<String> otpCaptor = ArgumentCaptor.forClass(String.class);

        verify(redisService).storeOtp(
                eq("hemang@example.com"), otpCaptor.capture(), any(Duration.class));

        String otp = otpCaptor.getValue();

        assertNotNull(otp);
        assertTrue(otp.matches("[0-9]{6}"));

        verify(emailService).sendPasswordResetOtp("hemang@example.com", otp);
    }

    // Tests that an unknown email is rejected during password reset.
    @Test
    void resetPasswordForUnknownEmailThrowsBadRequest() {

        when(userRepository.findByEmail("missing@example.com"))
                .thenReturn(Optional.empty());

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> service.resetPassword("missing@example.com", "123456", "NewPassword123"));

        assertEquals(400, exception.getStatusCode().value());
    }

    // Tests that a missing stored OTP is rejected.
    @Test
    void resetPasswordWithMissingOtpThrowsBadRequest() {

        when(userRepository.findByEmail("hemang@example.com"))
                .thenReturn(Optional.of(user("hemang@example.com")));
        when(redisService.getOtp("hemang@example.com")).thenReturn(null);

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> service.resetPassword("hemang@example.com", "123456", "NewPassword123"));

        assertEquals(400, exception.getStatusCode().value());
    }

    // Tests that an incorrect OTP is rejected.
    @Test
    void resetPasswordWithIncorrectOtpThrowsBadRequest() {

        User user = user("hemang@example.com");

        when(userRepository.findByEmail("hemang@example.com"))
                .thenReturn(Optional.of(user));
        when(redisService.getOtp("hemang@example.com")).thenReturn("654321");

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> service.resetPassword("hemang@example.com", "123456", "NewPassword123"));

        assertEquals(400, exception.getStatusCode().value());
        verify(userRepository, never()).save(any(User.class));
    }

    // Tests that a valid OTP updates the encoded password and deletes the OTP.
    @Test
    void resetPasswordWithValidOtpUpdatesPassword() {

        User user = user("hemang@example.com");

        when(userRepository.findByEmail("hemang@example.com"))
                .thenReturn(Optional.of(user));
        when(redisService.getOtp("hemang@example.com")).thenReturn("123456");
        when(passwordEncoder.encode("NewPassword123")).thenReturn("new-encoded-password");

        service.resetPassword("hemang@example.com", "123456", "NewPassword123");

        assertEquals("new-encoded-password", user.getPassword());
        verify(userRepository).save(user);
        verify(redisService).deleteOtp("hemang@example.com");
    }

    // Tests that an already consumed OTP cannot be reused.
    @Test
    void resetPasswordTwiceWithSameOtpFailsSecondTime() {

        User user = user("hemang@example.com");

        when(userRepository.findByEmail("hemang@example.com"))
                .thenReturn(Optional.of(user));
        when(redisService.getOtp("hemang@example.com"))
                .thenReturn("123456")
                .thenReturn(null);
        when(passwordEncoder.encode(anyString())).thenReturn("encoded");

        service.resetPassword("hemang@example.com", "123456", "NewPassword123");

        assertThrows(
                ResponseStatusException.class,
                () -> service.resetPassword("hemang@example.com", "123456", "NewPassword123"));

        verify(userRepository, times(1)).save(any(User.class));
    }
}
