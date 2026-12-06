package com.fundoonotes.config;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.springframework.cache.CacheManager;
import org.springframework.data.redis.cache.RedisCacheManager;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.serializer.StringRedisSerializer;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.mock;

/**
 * Project Name : Fundoo Notes Backend
 * Module       : Redis Caching - Configuration Test
 * Author       : Hemang
 * Date         : 14-11-2026
 *
 * Description:
 * Tests the Redis configuration beans.
 * Verifies the string template serializers, the connection factory wiring,
 * and the Redis-backed cache manager with its named caches.
 */

class RedisConfigTest {

    // Configuration under test.
    private RedisConfig redisConfig;

    // Mock connection factory shared by the bean methods.
    private RedisConnectionFactory connectionFactory;

    // Creates a fresh configuration and mock connection factory.
    @BeforeEach
    void setUp() {

        redisConfig = new RedisConfig();
        connectionFactory = mock(RedisConnectionFactory.class);
    }

    // Tests that the Redis template uses string key serialization.
    @Test
    void redisTemplateUsesStringKeySerializer() {

        RedisTemplate<String, String> template =
                redisConfig.redisTemplate(connectionFactory);

        assertInstanceOf(StringRedisSerializer.class, template.getKeySerializer());
    }

    // Tests that the Redis template uses string value serialization.
    @Test
    void redisTemplateUsesStringValueSerializer() {

        RedisTemplate<String, String> template =
                redisConfig.redisTemplate(connectionFactory);

        assertInstanceOf(StringRedisSerializer.class, template.getValueSerializer());
    }

    // Tests that the Redis template uses string hash serializers.
    @Test
    void redisTemplateUsesStringHashSerializers() {

        RedisTemplate<String, String> template =
                redisConfig.redisTemplate(connectionFactory);

        assertInstanceOf(StringRedisSerializer.class, template.getHashKeySerializer());
        assertInstanceOf(StringRedisSerializer.class, template.getHashValueSerializer());
    }

    // Tests that the Redis template is connected to the supplied factory.
    @Test
    void redisTemplateUsesConnectionFactory() {

        RedisTemplate<String, String> template =
                redisConfig.redisTemplate(connectionFactory);

        assertSame(connectionFactory, template.getConnectionFactory());
    }

    // Tests that the cache manager is the Redis implementation.
    @Test
    void cacheManagerIsRedisCacheManager() {

        CacheManager cacheManager = redisConfig.cacheManager(connectionFactory);

        assertInstanceOf(RedisCacheManager.class, cacheManager);
    }

    // Tests that the cache manager exposes the application cache names.
    @Test
    void cacheManagerCreatesNamedCaches() {

        CacheManager cacheManager = redisConfig.cacheManager(connectionFactory);

        assertNotNull(cacheManager.getCache("activeNotes"));
        assertNotNull(cacheManager.getCache("archivedNotes"));
        assertNotNull(cacheManager.getCache("trashedNotes"));
        assertNotNull(cacheManager.getCache("noteById"));
    }
}
