package com.fundoonotes.service.impl;

import com.fundoonotes.entity.User;
import com.fundoonotes.redis.RedisService;
import com.fundoonotes.repository.UserRepository;
import com.fundoonotes.service.PasswordResetEmailService;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.mail.MailParseException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.server.ResponseStatusException;

import java.time.Duration;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PasswordResetServiceImplTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private PasswordResetEmailService emailService;

    @Mock
    private RedisService redisService;

    private PasswordResetServiceImpl service;

    @BeforeEach
    void setUp() {
        service = new PasswordResetServiceImpl(
                userRepository,
                passwordEncoder,
                emailService,
                redisService
        );
        ReflectionTestUtils.setField(service, "expirationMinutes", 15L);
    }

    @Test
    void shouldStoreAndSendOtpForRegisteredEmail() {
        when(userRepository.findByEmail("user@example.com"))
                .thenReturn(Optional.of(new User()));

        service.requestPasswordReset("  User@Example.com  ");

        ArgumentCaptor<String> otpCaptor = ArgumentCaptor.forClass(String.class);
        verify(redisService).storeOtp(
                eq("user@example.com"),
                otpCaptor.capture(),
                eq(Duration.ofMinutes(15))
        );
        assertTrue(otpCaptor.getValue().matches("\\d{6}"));
        verify(emailService).sendPasswordResetOtp(
                "user@example.com",
                otpCaptor.getValue()
        );
    }

    @Test
    void shouldKeepGenericResponseForUnknownEmail() {
        when(userRepository.findByEmail("missing@example.com"))
                .thenReturn(Optional.empty());

        assertDoesNotThrow(() ->
                service.requestPasswordReset("missing@example.com")
        );

        verifyNoInteractions(redisService, emailService);
    }

    @Test
    void shouldDiscardStoredOtpWhenEmailDeliveryFails() {
        when(userRepository.findByEmail("user@example.com"))
                .thenReturn(Optional.of(new User()));
        doThrow(new MailParseException("delivery failed"))
                .when(emailService)
                .sendPasswordResetOtp(eq("user@example.com"), anyString());

        assertDoesNotThrow(() ->
                service.requestPasswordReset("user@example.com")
        );

        verify(redisService).deleteOtp("user@example.com");
    }

    @Test
    void shouldResetPasswordWhenOtpIsValid() {
        User user = new User();
        user.setEmail("user@example.com");
        when(userRepository.findByEmail("user@example.com"))
                .thenReturn(Optional.of(user));
        when(redisService.getOtp("user@example.com")).thenReturn("123456");
        when(passwordEncoder.encode("NewPassword@123")).thenReturn("encoded-password");

        service.resetPassword("User@Example.com", "123456", "NewPassword@123");

        assertEquals("encoded-password", user.getPassword());
        verify(userRepository).save(user);
        verify(redisService).deleteOtp("user@example.com");
    }

    @Test
    void shouldRejectIncorrectOtp() {
        when(userRepository.findByEmail("user@example.com"))
                .thenReturn(Optional.of(new User()));
        when(redisService.getOtp("user@example.com")).thenReturn("123456");

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> service.resetPassword(
                        "user@example.com",
                        "654321",
                        "NewPassword@123"
                )
        );

        assertEquals(HttpStatus.BAD_REQUEST, exception.getStatusCode());
        verify(userRepository, never()).save(any(User.class));
    }

    @Test
    void shouldRejectExpiredOtp() {
        when(userRepository.findByEmail("user@example.com"))
                .thenReturn(Optional.of(new User()));
        when(redisService.getOtp("user@example.com")).thenReturn(null);

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> service.resetPassword(
                        "user@example.com",
                        "123456",
                        "NewPassword@123"
                )
        );

        assertEquals(HttpStatus.BAD_REQUEST, exception.getStatusCode());
        verify(userRepository, never()).save(any(User.class));
    }

    @Test
    void shouldRejectUnknownEmailDuringReset() {
        when(userRepository.findByEmail("missing@example.com"))
                .thenReturn(Optional.empty());

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> service.resetPassword(
                        "missing@example.com",
                        "123456",
                        "NewPassword@123"
                )
        );

        assertEquals(HttpStatus.BAD_REQUEST, exception.getStatusCode());
        verifyNoInteractions(redisService);
    }
}
