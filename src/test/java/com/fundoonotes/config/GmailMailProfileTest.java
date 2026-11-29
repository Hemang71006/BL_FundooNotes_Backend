package com.fundoonotes.config;

import org.junit.jupiter.api.Test;
import org.springframework.core.io.ClassPathResource;

import java.io.IOException;
import java.io.InputStream;
import java.util.Properties;

import static org.junit.jupiter.api.Assertions.assertEquals;

class GmailMailProfileTest {

    @Test
    void gmailProfileUsesGmailHostPort587AndAuthenticatedStartTls() throws IOException {
        Properties properties = new Properties();
        try (InputStream input = new ClassPathResource("application-gmail.properties").getInputStream()) {
            properties.load(input);
        }

        assertEquals("smtp.gmail.com", properties.getProperty("spring.mail.host"));
        assertEquals("587", properties.getProperty("spring.mail.port"));
        assertEquals("true", properties.getProperty("spring.mail.properties.mail.smtp.auth"));
        assertEquals("true", properties.getProperty("spring.mail.properties.mail.smtp.starttls.enable"));
        assertEquals("true", properties.getProperty("spring.mail.properties.mail.smtp.starttls.required"));
    }
}
