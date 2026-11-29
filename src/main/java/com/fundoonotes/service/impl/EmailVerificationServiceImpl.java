package com.fundoonotes.service.impl;

import com.fundoonotes.entity.EmailVerificationToken;
import com.fundoonotes.entity.User;
import com.fundoonotes.redis.RedisService;
import com.fundoonotes.repository.EmailVerificationTokenRepository;
import com.fundoonotes.repository.UserRepository;
import com.fundoonotes.service.EmailVerificationService;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.mail.MailException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.security.SecureRandom;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.Base64;
import java.util.Locale;
import java.util.regex.Pattern;

/*
 * Project Name : Fundoo Notes Backend
 * Description  : Issues, verifies and resends single-use email verification links.
 * Author       : Hemang
 * Date         : 29-11-2026
 */
@Service
public class EmailVerificationServiceImpl implements EmailVerificationService {

    private static final Logger logger =
            LoggerFactory.getLogger(EmailVerificationServiceImpl.class);

    private static final String EMAIL_NAMESPACE = "email-verification:email";
    private static final String IP_NAMESPACE = "email-verification:ip";

    private static final Pattern IP_PATTERN =
            Pattern.compile("^[0-9A-Fa-f:.%]{1,45}$");

    private static final String INVALID_TOKEN_MESSAGE =
            "Invalid or expired verification token";
    private static final String MAIL_FAILURE_MESSAGE =
            "Unable to send verification email. Please try again.";

    private final UserRepository userRepository;
    private final EmailVerificationTokenRepository tokenRepository;
    private final JavaMailSender mailSender;
    private final RedisService redisService;
    private final String fromEmail;
    private final String verificationUrl;
    private final long expirationHours;
    private final long emailLimit;
    private final long ipLimit;
    private final Duration window;
    private final SecureRandom secureRandom = new SecureRandom();

    public EmailVerificationServiceImpl(
            UserRepository userRepository,
            EmailVerificationTokenRepository tokenRepository,
            JavaMailSender mailSender,
            RedisService redisService,
            @Value("${app.mail.from}") String fromEmail,
            @Value("${app.email-verification.url}") String verificationUrl,
            @Value("${app.email-verification.expiration-hours:24}") long expirationHours,
            @Value("${app.email-verification.rate-limit.email-limit:5}") long emailLimit,
            @Value("${app.email-verification.rate-limit.ip-limit:20}") long ipLimit,
            @Value("${app.email-verification.rate-limit.window-minutes:15}") long windowMinutes
    ) {
        if (expirationHours <= 0 || emailLimit <= 0 || ipLimit <= 0 || windowMinutes <= 0) {
            throw new IllegalStateException(
                    "Email verification configuration values must be positive"
            );
        }

        this.userRepository = userRepository;
        this.tokenRepository = tokenRepository;
        this.mailSender = mailSender;
        this.redisService = redisService;
        this.fromEmail = fromEmail;
        this.verificationUrl = verificationUrl;
        this.expirationHours = expirationHours;
        this.emailLimit = emailLimit;
        this.ipLimit = ipLimit;
        this.window = Duration.ofMinutes(windowMinutes);
    }

    @Override
    @Transactional
    public void sendVerificationEmail(User user) {

        if (!Boolean.FALSE.equals(user.getEmailVerified()) || user.getId() == null) {
            return;
        }

        // A resend invalidates every earlier link for this account.
        tokenRepository.deleteAllByUser_Id(user.getId());

        String rawToken = generateToken();

        EmailVerificationToken verificationToken = new EmailVerificationToken();
        verificationToken.setUser(user);
        verificationToken.setTokenHash(RedisService.hashValue(rawToken));
        verificationToken.setExpiresAt(LocalDateTime.now().plusHours(expirationHours));

        tokenRepository.save(verificationToken);

        SimpleMailMessage mail = new SimpleMailMessage();
        mail.setFrom(fromEmail);
        mail.setTo(user.getEmail());
        mail.setSubject("Verify your Fundoo Notes email address");
        mail.setText(
                "Hello " + user.getFirstName() + ",\n\n" +
                        "Please verify your email address to activate your " +
                        "Fundoo Notes account.\n\n" +
                        verificationUrl +
                        (verificationUrl.contains("?") ? "&" : "?") +
                        "token=" + rawToken + "\n\n" +
                        "This link expires in " + expirationHours + " hours and can " +
                        "only be used once.\n\n" +
                        "If you did not create this account, you can ignore this message.\n\n" +
                        "Regards,\nFundoo Notes Team"
        );

        try {
            mailSender.send(mail);
        } catch (MailException exception) {
            // Rolling back the transaction also discards the unused token.
            throw new ResponseStatusException(
                    HttpStatus.SERVICE_UNAVAILABLE,
                    MAIL_FAILURE_MESSAGE
            );
        }
    }

    @Override
    @Transactional
    public void verifyEmail(String token) {

        String rawToken = token == null ? "" : token.trim();

        if (rawToken.isEmpty()) {
            throw invalidToken();
        }

        EmailVerificationToken verificationToken = tokenRepository
                .findByTokenHash(RedisService.hashValue(rawToken))
                .orElseThrow(this::invalidToken);

        LocalDateTime now = LocalDateTime.now();

        if (verificationToken.getUsedAt() != null
                || verificationToken.getExpiresAt().isBefore(now)) {
            throw invalidToken();
        }

        verificationToken.setUsedAt(now);

        User user = verificationToken.getUser();
        user.setEmailVerified(true);
        userRepository.save(user);

        try {
            // Flushing here lets the optimistic version guard reject a concurrent
            // second use of the same link.
            tokenRepository.saveAndFlush(verificationToken);
        } catch (ObjectOptimisticLockingFailureException exception) {
            throw invalidToken();
        }

        logger.info("Email verification completed for userId={}", user.getId());
    }

    @Override
    @Transactional
    public void resendVerificationEmail(String email, String clientIp) {

        String normalizedEmail = email == null
                ? ""
                : email.trim().toLowerCase(Locale.ROOT);

        // Limits are applied before the lookup so responses cannot reveal
        // whether an email address belongs to a registered account.
        enforceRateLimit(normalizedEmail, clientIp);

        User user = userRepository.findByEmail(normalizedEmail).orElse(null);

        if (user != null && Boolean.FALSE.equals(user.getEmailVerified())) {
            sendVerificationEmail(user);
        }
    }

    private String generateToken() {
        byte[] bytes = new byte[32];
        secureRandom.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    private ResponseStatusException invalidToken() {
        return new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                INVALID_TOKEN_MESSAGE
        );
    }

    private void enforceRateLimit(String normalizedEmail, String clientIp) {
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
                    "Email verification rate limit failed; request rejected " +
                            "(errorType={})",
                    exception.getClass().getSimpleName()
            );
            throw new ResponseStatusException(
                    HttpStatus.SERVICE_UNAVAILABLE,
                    "Email verification is temporarily unavailable"
            );
        }
    }

    private ResponseStatusException tooManyRequests() {
        return new ResponseStatusException(
                HttpStatus.TOO_MANY_REQUESTS,
                "Too many verification requests. Please try again later."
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
