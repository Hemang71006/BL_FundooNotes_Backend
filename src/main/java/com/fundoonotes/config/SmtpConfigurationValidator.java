package com.fundoonotes.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

/*
 * Project Name : Fundoo Notes Backend
 * Description  : Validates Gmail SMTP configuration at startup so deployments fail
 *                fast instead of silently sending through an unauthenticated host.
 * Author       : Hemang
 * Date         : 29-11-2026
 */
@Component
public class SmtpConfigurationValidator {

    static final String GMAIL_HOST = "smtp.gmail.com";

    private final boolean gmailHost;
    private final boolean authEnabled;
    private final boolean startTlsEnabled;
    private final boolean credentialsPresent;

    public SmtpConfigurationValidator(
            @Value("${spring.mail.host:}") String host,
            @Value("${spring.mail.properties.mail.smtp.auth:false}") boolean authEnabled,
            @Value("${spring.mail.properties.mail.smtp.starttls.enable:false}") boolean startTlsEnabled,
            @Value("${spring.mail.username:}") String username,
            @Value("${spring.mail.password:}") String password) {

        String normalizedHost = host == null ? "" : host.trim();
        this.gmailHost = GMAIL_HOST.equalsIgnoreCase(normalizedHost);
        this.authEnabled = authEnabled;
        this.startTlsEnabled = startTlsEnabled;
        this.credentialsPresent = StringUtils.hasText(username) && StringUtils.hasText(password);

        if (!gmailHost) {
            return;
        }

        if (!authEnabled || !startTlsEnabled) {
            throw new IllegalStateException(
                    "Gmail SMTP requires authentication and STARTTLS; set "
                            + "MAIL_SMTP_AUTH=true and MAIL_SMTP_STARTTLS_ENABLE=true"
            );
        }

        if (!credentialsPresent) {
            throw new IllegalStateException(
                    "Gmail SMTP requires MAIL_USERNAME and MAIL_PASSWORD "
                            + "(a Google App Password) to be configured"
            );
        }
    }

    public boolean isGmailHost() {
        return gmailHost;
    }
}
