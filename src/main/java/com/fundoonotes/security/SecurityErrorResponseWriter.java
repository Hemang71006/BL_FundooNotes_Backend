
package com.fundoonotes.security;

import com.fundoonotes.dto.response.ErrorResponse;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Map;
import java.util.Objects;

import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.security.web.access.AccessDeniedHandler;

import tools.jackson.databind.ObjectMapper;

/**
 * Project Name : Fundoo Notes Backend
 * Module       : Security - Standard API Error Responses
 * Author       : Hemang
 * Date         : 28-11-2026
 *
 * Description:
 * Writes Spring Security authentication and authorization failures using the
 * same ErrorResponse structure produced by the application's global handler.
 * Fixed, non-sensitive messages are used so security implementation details
 * are never exposed to clients.
 */
public final class SecurityErrorResponseWriter {

    private static final String UNAUTHORIZED_MESSAGE = "Unauthorized";
    private static final String FORBIDDEN_MESSAGE = "Forbidden";

    private SecurityErrorResponseWriter() {
        // Utility class.
    }

    public static AuthenticationEntryPoint authenticationEntryPoint(
            ObjectMapper objectMapper
    ) {
        Objects.requireNonNull(objectMapper, "objectMapper must not be null");

        return (request, response, authenticationException) ->
                write(
                        objectMapper,
                        response,
                        HttpStatus.UNAUTHORIZED.value(),
                        UNAUTHORIZED_MESSAGE,
                        request.getRequestURI()
                );
    }

    public static AccessDeniedHandler accessDeniedHandler(
            ObjectMapper objectMapper
    ) {
        Objects.requireNonNull(objectMapper, "objectMapper must not be null");

        return (request, response, accessDeniedException) ->
                write(
                        objectMapper,
                        response,
                        HttpStatus.FORBIDDEN.value(),
                        FORBIDDEN_MESSAGE,
                        request.getRequestURI()
                );
    }

    public static void write(
            ObjectMapper objectMapper,
            HttpServletResponse response,
            int status,
            String message,
            String path
    ) throws IOException {

        Objects.requireNonNull(objectMapper, "objectMapper must not be null");
        Objects.requireNonNull(response, "response must not be null");

        HttpStatus httpStatus = HttpStatus.valueOf(status);

        ErrorResponse errorResponse = new ErrorResponse(
                Instant.now(),
                status,
                httpStatus.getReasonPhrase(),
                message,
                path,
                Map.of()
        );

        response.setStatus(status);
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.setCharacterEncoding(StandardCharsets.UTF_8.name());
        response.getWriter().write(
                objectMapper.writeValueAsString(errorResponse)
        );
    }
}
