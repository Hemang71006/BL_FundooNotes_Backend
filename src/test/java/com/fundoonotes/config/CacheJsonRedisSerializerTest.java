package com.fundoonotes.config;

import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.databind.json.JsonMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.fasterxml.jackson.module.paramnames.ParameterNamesModule;
import com.fundoonotes.dto.response.NoteResponse;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.data.redis.serializer.SerializationException;

import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Project Name : Fundoo Notes Backend
 * Module       : Caching - Redis Serializer Test
 * Author       : Hemang
 * Date         : 14-11-2026
 *
 * Description:
 * Tests the versioned JSON envelope used for Redis cache values.
 * Verifies that supported DTOs round-trip correctly, that unsupported or
 * stale entries are treated as cache misses, and that unsupported value
 * types are rejected instead of being written with polymorphic class names.
 */

class CacheJsonRedisSerializerTest {

    private static final LocalDateTime TIMESTAMP =
            LocalDateTime.of(2026, 11, 14, 10, 30);

    private CacheJsonRedisSerializer serializer;

    // Builds a serializer backed by the same mapper used by RedisConfig.
    @BeforeEach
    void setUp() {

        ObjectMapper objectMapper = JsonMapper.builder()
                .addModule(new JavaTimeModule())
                .addModule(new ParameterNamesModule())
                .disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS)
                .disable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES)
                .build();

        serializer = new CacheJsonRedisSerializer(objectMapper);
    }

    // Tests that a plain string survives a serialize/deserialize round-trip.
    @Test
    void stringRoundTripsThroughEnvelope() {

        byte[] bytes = serializer.serialize("cached-value");
        Object value = serializer.deserialize(bytes);

        assertEquals("cached-value", value);
    }

    // Tests that a single note response preserves all DTO fields.
    @Test
    void noteResponseRoundTripsWithTimestampsAndColor() {

        NoteResponse note = note("Study Java", "#a1B2c3");

        byte[] bytes = serializer.serialize(note);
        Object value = serializer.deserialize(bytes);

        NoteResponse restored = assertInstanceOf(NoteResponse.class, value);
        assertEquals(1L, restored.getId());
        assertEquals("Study Java", restored.getTitle());
        assertEquals("Learn Spring Boot", restored.getDescription());
        assertEquals(TIMESTAMP, restored.getCreatedAt());
        assertEquals(TIMESTAMP, restored.getUpdatedAt());
        assertEquals("#a1B2c3", restored.getColor());
        assertInstanceOf(LocalDateTime.class, restored.getCreatedAt());
    }

    // Tests that a list of notes is restored as a typed list of DTOs.
    @Test
    void noteResponseListRoundTripsAsTypedList() {

        List<NoteResponse> notes = List.of(
                note("First", "#ffffff"),
                note("Second", null)
        );

        byte[] bytes = serializer.serialize(notes);
        Object value = serializer.deserialize(bytes);

        List<?> restored = assertInstanceOf(List.class, value);
        assertEquals(2, restored.size());
        assertInstanceOf(NoteResponse.class, restored.get(0));
        assertEquals("First", ((NoteResponse) restored.get(0)).getTitle());
        assertEquals("Second", ((NoteResponse) restored.get(1)).getTitle());
    }

    // Tests that the stored JSON uses the versioned envelope, not @class names.
    @Test
    void serializedJsonContainsVersionAndTypeInsteadOfClassNames() {

        String json = new String(
                serializer.serialize(note("Study Java", null)),
                StandardCharsets.UTF_8);

        assertTrue(json.contains("\"version\":\"2\""));
        assertTrue(json.contains("\"type\":\"noteResponse\""));
        assertTrue(json.contains("\"value\""));
        assertTrue(!json.contains("@class"));
    }

    // Tests that null/empty input maps to an empty payload and cache miss.
    @Test
    void nullValueSerializesToEmptyBytesAndEmptyBytesDeserializeToNull() {

        assertEquals(0, serializer.serialize(null).length);
        assertNull(serializer.deserialize(null));
        assertNull(serializer.deserialize(new byte[0]));
    }

    // Tests that entries written by an older serializer version are ignored.
    @Test
    void deserializeRejectsUnsupportedVersion() {

        byte[] bytes = "{\"version\":\"1\",\"type\":\"string\",\"value\":\"old\"}"
                .getBytes(StandardCharsets.UTF_8);

        assertNull(serializer.deserialize(bytes));
    }

    // Tests that an unknown allowlisted type is treated as a cache miss.
    @Test
    void deserializeRejectsUnknownType() {

        byte[] bytes = "{\"version\":\"2\",\"type\":\"unknown\",\"value\":{}}"
                .getBytes(StandardCharsets.UTF_8);

        assertNull(serializer.deserialize(bytes));
    }

    // Tests that malformed JSON never breaks the requesting operation.
    @Test
    void deserializeReturnsNullForMalformedJson() {

        byte[] bytes = "not-json".getBytes(StandardCharsets.UTF_8);

        assertNull(serializer.deserialize(bytes));
    }

    // Tests that unsupported cache value types fail fast before writing.
    @Test
    void serializeRejectsUnsupportedType() {

        assertThrows(SerializationException.class,
                () -> serializer.serialize(new Object()));
    }

    private NoteResponse note(String title, String color) {

        return new NoteResponse(
                1L,
                title,
                "Learn Spring Boot",
                false,
                false,
                false,
                TIMESTAMP,
                TIMESTAMP,
                color
        );
    }
}
