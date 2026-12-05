package com.fundoonotes.messaging.rabbitmq;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.DirectExchange;
import org.springframework.amqp.core.Queue;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Project Name : Fundoo Notes Backend
 * Module       : RabbitMQ Messaging - Configuration Test
 * Author       : Hemang
 * Date         : 14-11-2026
 *
 * Description:
 * Tests the RabbitMQ configuration beans.
 * Verifies the durable queue, direct exchange, and binding created with the
 * configured names and routing key.
 */

class RabbitMQConfigTest {

    // Configuration under test.
    private RabbitMQConfig rabbitMQConfig;

    // Creates a fresh configuration before each test.
    @BeforeEach
    void setUp() {

        rabbitMQConfig = new RabbitMQConfig();
    }

    // Tests that the exchange uses the configured name.
    @Test
    void reminderExchangeUsesConfiguredName() {

        DirectExchange exchange = rabbitMQConfig.reminderExchange("fundoo.notes.exchange");

        assertEquals("fundoo.notes.exchange", exchange.getName());
    }

    // Tests that the exchange is durable and not auto-deleted.
    @Test
    void reminderExchangeIsDurable() {

        DirectExchange exchange = rabbitMQConfig.reminderExchange("fundoo.notes.exchange");

        assertTrue(exchange.isDurable());
        assertFalse(exchange.isAutoDelete());
    }

    // Tests that the queue uses the configured name.
    @Test
    void reminderQueueUsesConfiguredName() {

        Queue queue = rabbitMQConfig.reminderQueue("reminder.queue");

        assertEquals("reminder.queue", queue.getName());
    }

    // Tests that the queue is durable.
    @Test
    void reminderQueueIsDurable() {

        assertTrue(rabbitMQConfig.reminderQueue("reminder.queue").isDurable());
    }

    // Tests that the binding connects the queue to the exchange with a key.
    @Test
    void reminderBindingUsesQueueExchangeAndRoutingKey() {

        Queue queue = rabbitMQConfig.reminderQueue("reminder.queue");
        DirectExchange exchange = rabbitMQConfig.reminderExchange("fundoo.notes.exchange");

        Binding binding = rabbitMQConfig.reminderBinding(
                queue,
                exchange,
                "reminder.requested"
        );

        assertEquals("reminder.queue", binding.getDestination());
        assertEquals("fundoo.notes.exchange", binding.getExchange());
        assertEquals("reminder.requested", binding.getRoutingKey());
    }

    // Tests that the binding destination type is a queue.
    @Test
    void reminderBindingDestinationIsQueue() {

        Queue queue = rabbitMQConfig.reminderQueue("reminder.queue");
        DirectExchange exchange = rabbitMQConfig.reminderExchange("fundoo.notes.exchange");

        Binding binding = rabbitMQConfig.reminderBinding(
                queue,
                exchange,
                "reminder.requested"
        );

        assertEquals(Binding.DestinationType.QUEUE, binding.getDestinationType());
    }
}
