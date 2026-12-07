package com.fundoonotes.cache;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.time.Duration;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.cache.Cache;
import org.springframework.cache.CacheManager;

/**
 * Project Name : Fundoo Notes Backend
 * Module       : Caching - Redis Cache Integration Tests
 * Author       : Hemang
 * Date         : 14-11-2026
 *
 * Description:
 * Exercises the Redis-backed cache manager against a running Redis instance.
 * Because the configured cache writer applies writes asynchronously, the tests
 * await the eventual cache state before asserting it.
 */

@SpringBootTest(properties = {
        // Provide test-only mail settings so the context does not depend on .env values.
        "spring.mail.host=localhost",
        "spring.mail.port=2525",
        "spring.mail.username=test@example.com",
        "spring.mail.password=test-password",
        "app.mail.from=no-reply@fundoonotes.test"
})
class RedisCacheIntegrationTest {

    // Maximum time to wait for an asynchronous cache write to become visible.
    private static final Duration WRITE_TIMEOUT = Duration.ofSeconds(5);

    // Delay between cache state polls.
    private static final long POLL_INTERVAL_MILLIS = 50L;

    @Autowired
    private CacheManager cacheManager;

    // Returns the test cache from the Redis-backed cache manager.
    private Cache testCache() {

        Cache cache = cacheManager.getCache("feature12TestCache");

        assertNotNull(cache);
        return cache;
    }

    // Waits until the cache exposes the expected value for the key.
    private void awaitValue(Cache cache, String key, String expected) {

        long deadline = System.nanoTime() + WRITE_TIMEOUT.toNanos();
        String actual = cache.get(key, String.class);

        while (!expected.equals(actual) && System.nanoTime() < deadline) {

            sleep();

            actual = cache.get(key, String.class);
        }

        assertEquals(expected, actual);
    }

    // Waits until the cache no longer exposes a value for the key.
    private void awaitMissing(Cache cache, String key) {

        long deadline = System.nanoTime() + WRITE_TIMEOUT.toNanos();
        Object actual = cache.get(key);

        while (actual != null && System.nanoTime() < deadline) {

            sleep();

            actual = cache.get(key);
        }

        assertNull(actual);
    }

    // Sleeps briefly between cache polls.
    private void sleep() {

        try {
            Thread.sleep(POLL_INTERVAL_MILLIS);
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Interrupted while awaiting cache write", exception);
        }
    }

    // Verifies that a value can be stored and retrieved from Redis cache.
    @Test
    void shouldStoreAndRetrieveCachedValue() {

        Cache cache = testCache();
        String key = UUID.randomUUID().toString();

        cache.put(key, "Fundoo Notes");

        awaitValue(cache, key, "Fundoo Notes");

        cache.evict(key);
    }

    // Verifies that a cached value can be removed.
    @Test
    void shouldEvictCachedValue() {

        Cache cache = testCache();
        String key = UUID.randomUUID().toString();

        cache.put(key, "Temporary Note");
        awaitValue(cache, key, "Temporary Note");

        cache.evict(key);

        awaitMissing(cache, key);
    }

    // Verifies that a later put replaces an existing cached value.
    @Test
    void shouldOverwriteExistingCachedValue() {

        Cache cache = testCache();
        String key = UUID.randomUUID().toString();

        cache.put(key, "First Value");
        awaitValue(cache, key, "First Value");

        cache.put(key, "Second Value");

        awaitValue(cache, key, "Second Value");

        cache.evict(key);
    }

    // Verifies that a missing key resolves to null.
    @Test
    void shouldReturnNullForMissingKey() {

        assertNull(testCache().get(UUID.randomUUID().toString()));
    }

    // Verifies that clearing the cache removes every stored entry.
    @Test
    void shouldClearAllCachedValues() {

        Cache cache = testCache();
        String key = UUID.randomUUID().toString();

        cache.put(key, "Value To Clear");
        awaitValue(cache, key, "Value To Clear");

        cache.clear();

        awaitMissing(cache, key);
    }

    // Verifies that the cache manager provides the expected note caches.
    @Test
    void shouldCreateNoteCaches() {

        assertNotNull(cacheManager.getCache("activeNotes"));
        assertNotNull(cacheManager.getCache("archivedNotes"));
        assertNotNull(cacheManager.getCache("trashedNotes"));
        assertNotNull(cacheManager.getCache("noteById"));
    }
}
