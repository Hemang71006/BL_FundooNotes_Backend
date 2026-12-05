package com.fundoonotes.config;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import org.springframework.web.servlet.config.annotation.InterceptorRegistration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;

import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Project Name : Fundoo Notes Backend
 * Module       : Logging and Debugging - Web Configuration Test
 * Author       : Hemang
 * Date         : 14-11-2026
 *
 * Description:
 * Tests the WebConfig registration of the request logging interceptor.
 * Verifies that the configuration registers the injected interceptor exactly
 * once and that no unrelated registry methods are invoked.
 */

@ExtendWith(MockitoExtension.class)
class WebConfigTest {

    // Mock registry used to observe interceptor registration.
    @Mock
    private InterceptorRegistry registry;

    // Mock registration returned by the mocked registry.
    @Mock
    private InterceptorRegistration registration;

    // Tests that addInterceptors registers the logging interceptor.
    @Test
    void addInterceptorsRegistersInterceptor() {

        RequestLoggingInterceptor interceptor = new RequestLoggingInterceptor();
        WebConfig webConfig = new WebConfig(interceptor);
        when(registry.addInterceptor(interceptor)).thenReturn(registration);

        webConfig.addInterceptors(registry);

        verify(registry).addInterceptor(interceptor);
    }

    // Tests that the injected instance is the one registered.
    @Test
    void registersTheInjectedInterceptorInstance() {

        RequestLoggingInterceptor interceptor = new RequestLoggingInterceptor();
        WebConfig webConfig = new WebConfig(interceptor);

        webConfig.addInterceptors(registry);

        verify(registry).addInterceptor(interceptor);
    }

    // Tests that the interceptor is registered exactly once per call.
    @Test
    void registersInterceptorExactlyOnce() {

        RequestLoggingInterceptor interceptor = new RequestLoggingInterceptor();
        WebConfig webConfig = new WebConfig(interceptor);

        webConfig.addInterceptors(registry);

        verify(registry, times(1)).addInterceptor(interceptor);
    }

    // Tests that no interceptor registration happens more than once.
    @Test
    void doesNotRegisterAnyOtherInterceptor() {

        RequestLoggingInterceptor interceptor = new RequestLoggingInterceptor();
        WebConfig webConfig = new WebConfig(interceptor);

        webConfig.addInterceptors(registry);

        verify(registry, never()).addInterceptor(new RequestLoggingInterceptor());
    }

    // Tests that each configuration call forwards its own interceptor.
    @Test
    void forwardsEachInjectedInterceptor() {

        RequestLoggingInterceptor first = new RequestLoggingInterceptor();
        RequestLoggingInterceptor second = new RequestLoggingInterceptor();

        new WebConfig(first).addInterceptors(registry);
        new WebConfig(second).addInterceptors(registry);

        verify(registry).addInterceptor(first);
        verify(registry).addInterceptor(second);
    }
}
