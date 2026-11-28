package com.fundoonotes.config;

import java.util.Locale;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import jakarta.mail.internet.AddressException;
import jakarta.mail.internet.InternetAddress;

/*
 * Project Name : Fundoo Notes Backend
 * Description  : Validates the shared mail sender address at startup.
 * Author       : Hemang
 * Date         : 28-11-2026
 */
@Component
public class MailConfigurationValidator {

    static final String LOCAL_DEFAULT_FROM = "noreply@fundoonotes.local";

    private final String fromEmail;

    public MailConfigurationValidator(
            @Value("${app.mail.from:}") String fromEmail,
            @Value("${spring.profiles.active:local}") String activeProfiles) {

        String candidate = fromEmail == null ? "" : fromEmail.trim();

        if (!StringUtils.hasText(candidate)) {
            throw new IllegalStateException(
                    "app.mail.from is not configured; set MAIL_FROM to a valid sender address"
            );
        }

        if (LOCAL_DEFAULT_FROM.equals(candidate) && !isLocalProfile(activeProfiles)) {
            throw new IllegalStateException(
                    "The local mail sender fallback is not allowed outside local profiles; set MAIL_FROM explicitly"
            );
        }

        try {
            new InternetAddress(candidate, true).validate();
        } catch (AddressException exception) {
            throw new IllegalStateException(
                    "app.mail.from is not a valid email address",
                    exception
            );
        }

        this.fromEmail = candidate;
    }

    public String getFromEmail() {
        return fromEmail;
    }

    private boolean isLocalProfile(String activeProfiles) {
        if (!StringUtils.hasText(activeProfiles)) {
            return true;
        }

        for (String profile : activeProfiles.split(",")) {
            String normalized = profile.trim().toLowerCase(Locale.ROOT);
            if ("local".equals(normalized)
                    || "dev".equals(normalized)
                    || "test".equals(normalized)) {
                return true;
            }
        }

        return false;
    }
}
