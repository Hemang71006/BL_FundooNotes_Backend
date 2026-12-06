package com.fundoonotes.config;

import jakarta.servlet.http.HttpServletResponse;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertNotNull;

/**
 * Project Name : Fundoo Notes Backend
 * Module       : Logging and Debugging - Interceptor Test
 * Author       : Hemang
 * Date         : 14-11-2026
 *
 * Description:
 * Tests the request logging interceptor.
 * Verifies that request timing is recorded, that completed requests are
 * logged, and that failures and missing timing data are handled safely.
 */

class RequestLoggingInterceptorTest {

    // The interceptor under test.
    private RequestLoggingInterceptor interceptor;

    // Creates a fresh interceptor before each test.
    @BeforeEach
    void setUp() {

        interceptor = new RequestLoggingInterceptor();
    }

    // Tests that preHandle allows the request to continue.
    @Test
    void preHandleReturnsTrue() {

        MockHttpServletRequest request = new MockHttpServletRequest();
        MockHttpServletResponse response = new MockHttpServletResponse();

        boolean result = interceptor.preHandle(request, response, new Object());

        org.junit.jupiter.api.Assertions.assertTrue(result);
    }

    // Tests that preHandle records the request start time attribute.
    @Test
    void preHandleRecordsRequestStartTime() {

        MockHttpServletRequest request = new MockHttpServletRequest();
        MockHttpServletResponse response = new MockHttpServletResponse();

        interceptor.preHandle(request, response, new Object());

        assertNotNull(request.getAttribute("requestStartTime"));
    }

    // Tests that a completed successful request is logged without error.
    @Test
    void afterCompletionHandlesSuccessfulRequest() {

        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/notes");
        MockHttpServletResponse response = new MockHttpServletResponse();
        response.setStatus(HttpServletResponse.SC_OK);

        interceptor.preHandle(request, response, new Object());

        assertDoesNotThrow(() -> interceptor.afterCompletion(
                request, response, new Object(), null));
    }

    // Tests that a request that failed with an exception is logged safely.
    @Test
    void afterCompletionHandlesException() {

        MockHttpServletRequest request = new MockHttpServletRequest("POST", "/api/notes");
        MockHttpServletResponse response = new MockHttpServletResponse();
        response.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);

        interceptor.preHandle(request, response, new Object());

        Exception exception = new RuntimeException("Test exception");

        assertDoesNotThrow(() -> interceptor.afterCompletion(
                request, response, new Object(), exception));
    }

    // Tests that completion works when no start time was recorded.
    @Test
    void afterCompletionWithoutStartTimeDoesNotThrow() {

        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/users/1");
        MockHttpServletResponse response = new MockHttpServletResponse();

        assertDoesNotThrow(() -> interceptor.afterCompletion(
                request, response, new Object(), null));
    }

    // Tests that an unexpected start time attribute type is handled safely.
    @Test
    void afterCompletionWithInvalidStartTimeDoesNotThrow() {

        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/labels");
        MockHttpServletResponse response = new MockHttpServletResponse();
        request.setAttribute("requestStartTime", "not-a-long");

        assertDoesNotThrow(() -> interceptor.afterCompletion(
                request, response, new Object(), null));
    }
}
