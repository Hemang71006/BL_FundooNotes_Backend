package com.fundoonotes.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.fasterxml.jackson.databind.json.JsonMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.module.paramnames.ParameterNamesModule;
import com.fundoonotes.dto.response.NoteResponse;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.springframework.data.redis.serializer.SerializationException;

import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Project Name : Fundoo Notes Backend
 * Module       : Redis Caching - JSON Serializer Test
 * Author       : Hemang
 * Date         : 14-11-2026
 *
 * Description:
 * Tests the versioned Redis cache serializer.
 * Verifies string and note round trips, the JSON envelope, rejection of
 * unsupported values, and cache-miss behavior for incompatible entries.
 */

class CacheJsonRedisSerializerTest {

    // Serializer under test.
    private CacheJsonRedisSerializer serializer;

    // Object mapper with Java time support for DTO timestamps.
    private ObjectMapper objectMapper;

    // Creates a serializer backed by an object mapper matching production.
    @BeforeEach
    void setUp() {

        objectMapper = JsonMapper.builder()
                .addModule(new JavaTimeModule())
                .addModule(new ParameterNamesModule())
                .disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS)
                .build();
        serializer = new CacheJsonRedisSerializer(objectMapper);
    }

    // Builds a sample note response.
    private NoteResponse note() {

        LocalDateTime now = LocalDateTime.of(2026, 11, 28, 10, 30);

        return new NoteResponse(
                1L, "Cached note", "Cached description",
                false, false, false, now, now
        );
    }

    // Tests that a string value round trips through Redis bytes.
    @Test
    void stringValueRoundTrips() {

        byte[] bytes = serializer.serialize("Fundoo Notes");

        assertNotNull(bytes);
        assertEquals("Fundoo Notes", serializer.deserialize(bytes));
    }

    // Tests that a note response round trips with all of its fields.
    @Test
    void noteResponseRoundTrips() {

        NoteResponse original = note();

        NoteResponse restored =
                (NoteResponse) serializer.deserialize(serializer.serialize(original));

        assertNotNull(restored);
        assertEquals(original.getId(), restored.getId());
        assertEquals(original.getTitle(), restored.getTitle());
        assertEquals(original.getCreatedAt(), restored.getCreatedAt());
    }

    // Tests that a list of note responses round trips.
    @Test
    void noteResponseListRoundTrips() {

        byte[] bytes = serializer.serialize(List.of(note()));

        Object restored = serializer.deserialize(bytes);

        assertInstanceOf(List.class, restored);
        assertEquals(1, ((List<?>) restored).size());
        assertInstanceOf(NoteResponse.class, ((List<?>) restored).get(0));
    }

    // Tests that the serialized payload contains the version and type envelope.
    @Test
    void serializedPayloadContainsEnvelope() {

        String json = new String(serializer.serialize(note()));

        assertTrue(json.contains("\"version\":\"2\""));
        assertTrue(json.contains("\"type\":\"noteResponse\""));
        assertTrue(json.contains("\"value\""));
    }

    // Tests that an unsupported value type is rejected.
    @Test
    void unsupportedValueTypeIsRejected() {

        assertThrows(SerializationException.class, () -> serializer.serialize(123));
    }

    // Tests that null and empty values are treated as absent entries.
    @Test
    void nullAndEmptyBytesReturnNull() {

        assertEquals(0, serializer.serialize(null).length);
        assertNull(serializer.deserialize(null));
        assertNull(serializer.deserialize(new byte[0]));
    }

    // Tests that a legacy entry without an envelope is a cache miss.
    @Test
    void legacyEntryIsTreatedAsCacheMiss() {

        byte[] legacy = "[{\"@class\":\"com.fundoonotes.dto.response.NoteResponse\"}]"
                .getBytes();

        assertNull(serializer.deserialize(legacy));
    }

    // Tests that an unlisted type is treated as a cache miss.
    @Test
    void unknownEnvelopeTypeIsTreatedAsCacheMiss() {

        byte[] payload = "{\"version\":\"2\",\"type\":\"evil\",\"value\":{}}"
                .getBytes();

        assertNull(serializer.deserialize(payload));
    }
}
