package com.fundoonotes.service.impl;

import com.fundoonotes.entity.EmailVerificationToken;
import com.fundoonotes.entity.User;
import com.fundoonotes.redis.RedisService;
import com.fundoonotes.repository.EmailVerificationTokenRepository;
import com.fundoonotes.repository.UserRepository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.mail.MailSendException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

/**
 * Project Name : Fundoo Notes Backend
 * Module       : Account Email Verification - Service Test
 * Author       : Hemang
 * Date         : 14-11-2026
 *
 * Description:
 * Tests verification-token creation, hashing, delivery, and consumption.
 * Verifies that raw tokens never reach storage, that expired or reused tokens
 * are rejected, and that resend requests are rate limited and non-enumerable.
 */

@ExtendWith(MockitoExtension.class)
class EmailVerificationServiceImplTest {

    private static final String VERIFICATION_URL =
            "http://localhost:5173/verify-email";

    @Mock
    private UserRepository userRepository;

    @Mock
    private EmailVerificationTokenRepository tokenRepository;

    @Mock
    private JavaMailSender mailSender;

    @Mock
    private RedisService redisService;

    private EmailVerificationServiceImpl service;

    @BeforeEach
    void setUp() {
        service = new EmailVerificationServiceImpl(
                userRepository,
                tokenRepository,
                mailSender,
                redisService,
                "noreply@example.com",
                VERIFICATION_URL,
                24,
                5,
                20,
                15
        );
    }

    @Test
    void sendVerificationEmailStoresOnlyHashAndMailsUsableLink() {
        User user = pendingUser();
        when(tokenRepository.save(any(EmailVerificationToken.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        service.sendVerificationEmail(user);

        verify(tokenRepository).deleteAllByUser_Id(1L);

        ArgumentCaptor<EmailVerificationToken> tokenCaptor =
                ArgumentCaptor.forClass(EmailVerificationToken.class);
        verify(tokenRepository).save(tokenCaptor.capture());

        ArgumentCaptor<SimpleMailMessage> mailCaptor =
                ArgumentCaptor.forClass(SimpleMailMessage.class);
        verify(mailSender).send(mailCaptor.capture());

        String body = mailCaptor.getValue().getText();
        assertTrue(body.contains(VERIFICATION_URL));

        Matcher matcher = Pattern.compile("token=([A-Za-z0-9_-]+)")
                .matcher(body);
        assertTrue(matcher.find());

        String rawToken = matcher.group(1);
        assertEquals(
                RedisService.hashValue(rawToken),
                tokenCaptor.getValue().getTokenHash()
        );
        assertNotEquals(rawToken, tokenCaptor.getValue().getTokenHash());
        assertFalse(body.contains(tokenCaptor.getValue().getTokenHash()));
        assertEquals(user, tokenCaptor.getValue().getUser());
    }

    @Test
    void sendVerificationEmailSkipsVerifiedAndLegacyAccounts() {
        User verified = pendingUser();
        verified.setEmailVerified(true);

        service.sendVerificationEmail(verified);

        verifyNoInteractions(mailSender);
        verify(tokenRepository, never()).save(any());
    }

    @Test
    void sendVerificationEmailFailsWhenMailCannotBeDelivered() {
        User user = pendingUser();
        doThrow(new MailSendException("offline"))
                .when(mailSender).send(any(SimpleMailMessage.class));

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> service.sendVerificationEmail(user)
        );

        assertEquals(HttpStatus.SERVICE_UNAVAILABLE, exception.getStatusCode());
        assertTrue(exception.getReason().contains("Unable to send verification email"));
    }

    @Test
    void verifyEmailActivatesUserAndConsumesToken() {
        User user = pendingUser();
        EmailVerificationToken token = pendingToken(user, "raw-token");

        when(tokenRepository.findByTokenHash(RedisService.hashValue("raw-token")))
                .thenReturn(Optional.of(token));

        service.verifyEmail("  raw-token  ");

        assertTrue(user.getEmailVerified());
        assertNotNull(token.getUsedAt());
        verify(userRepository).save(user);
        verify(tokenRepository).saveAndFlush(token);
    }

    @Test
    void verifyEmailRejectsUnknownToken() {
        when(tokenRepository.findByTokenHash(anyString()))
                .thenReturn(Optional.empty());

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> service.verifyEmail("unknown")
        );

        assertEquals(HttpStatus.BAD_REQUEST, exception.getStatusCode());
        verify(userRepository, never()).save(any());
    }

    @Test
    void verifyEmailRejectsAlreadyUsedToken() {
        User user = pendingUser();
        EmailVerificationToken token = pendingToken(user, "used-token");
        token.setUsedAt(LocalDateTime.now());

        when(tokenRepository.findByTokenHash(RedisService.hashValue("used-token")))
                .thenReturn(Optional.of(token));

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> service.verifyEmail("used-token")
        );

        assertEquals(HttpStatus.BAD_REQUEST, exception.getStatusCode());
        assertFalse(user.getEmailVerified());
    }

    @Test
    void verifyEmailRejectsExpiredToken() {
        User user = pendingUser();
        EmailVerificationToken token = pendingToken(user, "expired-token");
        token.setExpiresAt(LocalDateTime.now().minusMinutes(1));

        when(tokenRepository.findByTokenHash(RedisService.hashValue("expired-token")))
                .thenReturn(Optional.of(token));

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> service.verifyEmail("expired-token")
        );

        assertEquals(HttpStatus.BAD_REQUEST, exception.getStatusCode());
        assertFalse(user.getEmailVerified());
    }

    @Test
    void resendSendsNewLinkOnlyToPendingAccounts() {
        User user = pendingUser();
        when(redisService.consumeRateLimit(anyString(), anyString(), any()))
                .thenReturn(1L);
        when(userRepository.findByEmail("hemang@example.com"))
                .thenReturn(Optional.of(user));
        when(tokenRepository.save(any(EmailVerificationToken.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        service.resendVerificationEmail("  HEMANG@EXAMPLE.COM  ", "127.0.0.1");

        verify(redisService, times(2)).consumeRateLimit(anyString(), anyString(), any());
        verify(mailSender).send(any(SimpleMailMessage.class));
    }

    @Test
    void resendDoesNotRevealUnknownAccount() {
        when(redisService.consumeRateLimit(anyString(), anyString(), any()))
                .thenReturn(1L);
        when(userRepository.findByEmail("missing@example.com"))
                .thenReturn(Optional.empty());

        assertDoesNotThrow(() -> service.resendVerificationEmail(
                "missing@example.com",
                "127.0.0.1"
        ));

        verifyNoInteractions(mailSender);
    }

    @Test
    void resendRejectsRequestsOverLimit() {
        when(redisService.consumeRateLimit(anyString(), anyString(), any()))
                .thenReturn(6L);

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> service.resendVerificationEmail("hemang@example.com", "127.0.0.1")
        );

        assertEquals(HttpStatus.TOO_MANY_REQUESTS, exception.getStatusCode());
        verifyNoInteractions(mailSender);
        verifyNoInteractions(userRepository);
    }

    private User pendingUser() {
        User user = new User();
        user.setId(1L);
        user.setFirstName("Hemang");
        user.setLastName("Shah");
        user.setEmail("hemang@example.com");
        user.setPassword("encoded-password");
        user.setEmailVerified(false);
        return user;
    }

    private EmailVerificationToken pendingToken(User user, String rawToken) {
        EmailVerificationToken token = new EmailVerificationToken();
        token.setUser(user);
        token.setTokenHash(RedisService.hashValue(rawToken));
        token.setCreatedAt(LocalDateTime.now());
        token.setExpiresAt(LocalDateTime.now().plusHours(1));
        return token;
    }
}
