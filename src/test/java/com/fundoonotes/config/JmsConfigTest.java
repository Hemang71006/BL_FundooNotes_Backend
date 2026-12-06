package com.fundoonotes.config;

import jakarta.jms.Queue;

import org.apache.activemq.command.ActiveMQQueue;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.springframework.test.util.ReflectionTestUtils;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Project Name : Fundoo Notes Backend
 * Module       : JMS Messaging - Configuration Test
 * Author       : Hemang
 * Date         : 14-11-2026
 *
 * Description:
 * Tests the JMS configuration that declares the user registration queue.
 * Verifies that the configured queue name is applied and that an ActiveMQ
 * queue implementing the JMS Queue contract is returned.
 */

class JmsConfigTest {

    // The configuration under test.
    private JmsConfig jmsConfig;

    // Creates a fresh configuration and assigns the queue name property.
    @BeforeEach
    void setUp() {

        jmsConfig = new JmsConfig();
        ReflectionTestUtils.setField(
                jmsConfig,
                "userRegistrationQueueName",
                "user.registration.queue"
        );
    }

    // Tests that a non-null queue is created.
    @Test
    void userRegistrationQueueIsNotNull() {

        assertNotNull(jmsConfig.userRegistrationQueue());
    }

    // Tests that the queue is an ActiveMQ queue implementation.
    @Test
    void userRegistrationQueueIsActiveMqQueue() {

        assertInstanceOf(ActiveMQQueue.class, jmsConfig.userRegistrationQueue());
    }

    // Tests that the configured queue name is applied to the queue.
    @Test
    void userRegistrationQueueUsesConfiguredName() throws Exception {

        Queue queue = jmsConfig.userRegistrationQueue();

        assertEquals("user.registration.queue", queue.getQueueName());
    }

    // Tests that the queue implements the JMS Queue contract.
    @Test
    void userRegistrationQueueImplementsJmsQueue() {

        assertInstanceOf(Queue.class, jmsConfig.userRegistrationQueue());
    }

    // Tests that changing the configured name changes the queue name.
    @Test
    void userRegistrationQueueReflectsUpdatedConfiguration() throws Exception {

        ReflectionTestUtils.setField(
                jmsConfig,
                "userRegistrationQueueName",
                "custom.registration.queue"
        );

        assertEquals(
                "custom.registration.queue",
                jmsConfig.userRegistrationQueue().getQueueName()
        );
    }
}
