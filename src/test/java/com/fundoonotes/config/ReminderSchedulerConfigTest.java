package com.fundoonotes.config;

import org.junit.jupiter.api.Test;

import org.springframework.scheduling.TaskScheduler;
import org.springframework.scheduling.concurrent.ThreadPoolTaskScheduler;
import org.springframework.test.util.ReflectionTestUtils;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Project Name : Fundoo Notes Backend
 * Module       : Reminder Scheduler Configuration - Test
 * Author       : Hemang
 * Date         : 14-11-2026
 *
 * Description:
 * Tests the task scheduler bean used for delayed reminder delivery.
 * Verifies the scheduler type, pool size, thread naming, graceful shutdown,
 * and termination timeout configuration.
 */

class ReminderSchedulerConfigTest {

    // Configuration under test.
    private final ReminderSchedulerConfig config = new ReminderSchedulerConfig();

    // Tests that the bean exposes the expected TaskScheduler type.
    @Test
    void exposesTaskSchedulerBean() {

        TaskScheduler scheduler = config.reminderTaskScheduler();

        assertNotNull(scheduler);
        assertTrue(scheduler instanceof ThreadPoolTaskScheduler);
    }

    // Tests that the scheduler is configured with a pool of four threads.
    @Test
    void usesConfiguredPoolSize() {

        ThreadPoolTaskScheduler scheduler =
                (ThreadPoolTaskScheduler) config.reminderTaskScheduler();

        assertEquals(4, scheduler.getPoolSize());
    }

    // Tests that reminder threads use the configured name prefix.
    @Test
    void usesConfiguredThreadNamePrefix() {

        ThreadPoolTaskScheduler scheduler =
                (ThreadPoolTaskScheduler) config.reminderTaskScheduler();

        assertEquals("fundoo-reminder-", scheduler.getThreadNamePrefix());
    }

    // Tests that running tasks are allowed to finish during shutdown.
    @Test
    void waitsForTasksToCompleteOnShutdown() {

        ThreadPoolTaskScheduler scheduler =
                (ThreadPoolTaskScheduler) config.reminderTaskScheduler();

        Object waitForTasks = ReflectionTestUtils.getField(
                scheduler, "waitForTasksToCompleteOnShutdown");

        assertEquals(Boolean.TRUE, waitForTasks);
    }

    // Tests that shutdown waits up to thirty seconds for running tasks.
    @Test
    void usesConfiguredAwaitTerminationSeconds() {

        ThreadPoolTaskScheduler scheduler =
                (ThreadPoolTaskScheduler) config.reminderTaskScheduler();

        Object awaitTerminationMillis = ReflectionTestUtils.getField(
                scheduler, "awaitTerminationMillis");

        assertEquals(30000L, awaitTerminationMillis);
    }
}
