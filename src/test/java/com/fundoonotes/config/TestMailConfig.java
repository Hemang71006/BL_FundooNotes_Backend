package com.fundoonotes.config;

import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.mail.javamail.JavaMailSender;
import org.mockito.Mockito;

/**
 * Project Name : Fundoo Notes Backend
 * Module       : Test Support - Mail Configuration
 * Author       : Hemang
 * Date         : 14-11-2026
 *
 * Description:
 * Provides a mock JavaMailSender for Spring context tests.
 * This is a shared test configuration, so it intentionally contains no tests.
 */

@TestConfiguration
public class TestMailConfig {

    @Bean
    public JavaMailSender javaMailSender() {
        return Mockito.mock(JavaMailSender.class);
    }
}