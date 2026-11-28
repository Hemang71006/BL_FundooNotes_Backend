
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

/*
 * Project Name : Fundoo Notes Backend
 * Description  : Verifies standard API error bodies for security failures.
 * Author       : Hemang
 * Date         : 28-11-2026
 */
class SecurityErrorResponseWriterTest {

    private final ObjectMapper objectMapper =
            JsonMapper.builder().findAndAddModules().build();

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
}
