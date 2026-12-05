package com.fundoonotes.config;

import org.junit.jupiter.api.Test;

import org.springframework.scheduling.TaskScheduler;
import org.springframework.scheduling.concurrent.ThreadPoolTaskScheduler;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Project Name : Fundoo Notes Backend
 * Module       : Reminder Integration - Scheduler Configuration Test
 * Author       : Hemang
 * Date         : 14-11-2026
 *
 * Description:
 * Tests the scheduler configuration used for reminder processing.
 * Verifies the thread pool size, thread naming, and graceful shutdown
 * settings of the task scheduler bean.
 */

class ReminderSchedulerConfigTest {

    // Tests that a task scheduler bean is created.
    @Test
    void reminderTaskSchedulerIsNotNull() {

        assertNotNull(new ReminderSchedulerConfig().reminderTaskScheduler());
    }

    // Tests that the scheduler is a thread pool scheduler.
    @Test
    void reminderTaskSchedulerUsesThreadPoolImplementation() {

        assertInstanceOf(
                ThreadPoolTaskScheduler.class,
                new ReminderSchedulerConfig().reminderTaskScheduler());
    }

    // Tests that the scheduler exposes the TaskScheduler contract.
    @Test
    void reminderTaskSchedulerImplementsTaskScheduler() {

        assertInstanceOf(
                TaskScheduler.class,
                new ReminderSchedulerConfig().reminderTaskScheduler());
    }

    // Tests that the scheduler uses four worker threads.
    @Test
    void reminderTaskSchedulerUsesConfiguredPoolSize() {

        ThreadPoolTaskScheduler scheduler =
                (ThreadPoolTaskScheduler)
                        new ReminderSchedulerConfig().reminderTaskScheduler();

        assertEquals(4, scheduler.getPoolSize());
    }

    // Tests that reminder threads use the configured name prefix.
    @Test
    void reminderTaskSchedulerUsesConfiguredThreadPrefix() {

        ThreadPoolTaskScheduler scheduler =
                (ThreadPoolTaskScheduler)
                        new ReminderSchedulerConfig().reminderTaskScheduler();

        assertEquals("fundoo-reminder-", scheduler.getThreadNamePrefix());
    }

    // Tests that the scheduler waits for running tasks during shutdown.
    @Test
    void reminderTaskSchedulerWaitsForTasksOnShutdown() {

        ThreadPoolTaskScheduler scheduler =
                (ThreadPoolTaskScheduler)
                        new ReminderSchedulerConfig().reminderTaskScheduler();

        Boolean waits = (Boolean) org.springframework.test.util.ReflectionTestUtils
                .getField(scheduler, "waitForTasksToCompleteOnShutdown");

        assertTrue(Boolean.TRUE.equals(waits));
    }
}
