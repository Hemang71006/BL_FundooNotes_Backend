package com.fundoonotes.security;

import org.junit.jupiter.api.Test;

import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.BadCredentialsException;

import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.json.JsonMapper;
import tools.jackson.databind.JsonNode;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Project Name : Fundoo Notes Backend
 * Module       : Security - Standard Error Response Test
 * Author       : Hemang
 * Date         : 14-11-2026
 *
 * Description:
 * Verifies that security failures are rendered with the same JSON error body
 * as the global exception handler. Confirms the HTTP status, fixed public
 * message, request path, JSON content type, and that sensitive exception
 * details are never leaked to the client.
 */

class SecurityErrorResponseWriterTest {

    private final ObjectMapper objectMapper =
            JsonMapper.builder().findAndAddModules().build();

    // Tests the standard 401 body written for an unauthenticated request.
    @Test
    void authenticationEntryPointShouldWriteStandardUnauthorizedBody()
            throws Exception {

        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setRequestURI("/api/notes");

        MockHttpServletResponse response = new MockHttpServletResponse();

        SecurityErrorResponseWriter.authenticationEntryPoint(objectMapper)
                .commence(
                        request,
                        response,
                        new BadCredentialsException("sensitive-detail")
                );

        assertEquals(401, response.getStatus());

        JsonNode body = objectMapper.readTree(response.getContentAsString());

        assertEquals(401, body.get("status").asInt());
        assertEquals("Unauthorized", body.get("error").asText());
        assertEquals("Unauthorized", body.get("message").asText());
        assertEquals("/api/notes", body.get("path").asText());
        assertEquals(0, body.get("validationErrors").size());
        assertFalse(response.getContentAsString().contains("sensitive-detail"));
    }

    // Tests the standard 403 body written for an access-denied request.
    @Test
    void accessDeniedHandlerShouldWriteStandardForbiddenBody()
            throws Exception {

        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setRequestURI("/api/admin");

        MockHttpServletResponse response = new MockHttpServletResponse();

        SecurityErrorResponseWriter.accessDeniedHandler(objectMapper)
                .handle(
                        request,
                        response,
                        new AccessDeniedException("sensitive-detail")
                );

        assertEquals(403, response.getStatus());

        JsonNode body = objectMapper.readTree(response.getContentAsString());

        assertEquals(403, body.get("status").asInt());
        assertEquals("Forbidden", body.get("error").asText());
        assertEquals("Forbidden", body.get("message").asText());
        assertEquals("/api/admin", body.get("path").asText());
        assertEquals(0, body.get("validationErrors").size());
        assertFalse(response.getContentAsString().contains("sensitive-detail"));
    }

    // Tests that the 401 response is serialized as JSON with UTF-8 encoding.
    @Test
    void authenticationEntryPointShouldUseJsonContentType()
            throws Exception {

        MockHttpServletResponse response = new MockHttpServletResponse();

        SecurityErrorResponseWriter.authenticationEntryPoint(objectMapper)
                .commence(
                        new MockHttpServletRequest(),
                        response,
                        new BadCredentialsException("ignored")
                );

        assertTrue(response.getContentType().contains("application/json"));
        assertEquals("UTF-8", response.getCharacterEncoding());
    }

    // Tests that the 403 response is serialized as JSON with UTF-8 encoding.
    @Test
    void accessDeniedHandlerShouldUseJsonContentType() throws Exception {

        MockHttpServletResponse response = new MockHttpServletResponse();

        SecurityErrorResponseWriter.accessDeniedHandler(objectMapper)
                .handle(
                        new MockHttpServletRequest(),
                        response,
                        new AccessDeniedException("ignored")
                );

        assertTrue(response.getContentType().contains("application/json"));
        assertEquals("UTF-8", response.getCharacterEncoding());
    }

    // Tests that the entry point factory rejects a null object mapper.
    @Test
    void authenticationEntryPointShouldRejectNullMapper() {

        assertThrows(NullPointerException.class,
                () -> SecurityErrorResponseWriter
                        .authenticationEntryPoint(null));
    }

    // Tests that the low-level writer rejects a null response.
    @Test
    void writeShouldRejectNullResponse() {

        assertThrows(NullPointerException.class,
                () -> SecurityErrorResponseWriter.write(
                        objectMapper, null, 401, "Unauthorized", "/api"));
    }
}
