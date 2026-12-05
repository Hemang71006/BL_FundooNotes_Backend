package com.fundoonotes.messaging.rabbitmq;

import org.junit.jupiter.api.Test;

import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.DirectExchange;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.support.converter.JacksonJsonMessageConverter;
import org.springframework.amqp.support.converter.MessageConverter;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Project Name : Fundoo Notes Backend
 * Module       : Reminder Integration - RabbitMQ Configuration Test
 * Author       : Hemang
 * Date         : 14-11-2026
 *
 * Description:
 * Tests the RabbitMQ infrastructure beans.
 * Verifies the JSON message converter, durable queue and exchange, and the
 * binding that connects them using the configured routing key.
 */

class RabbitMQConfigTest {

    // Configuration under test.
    private final RabbitMQConfig config = new RabbitMQConfig();

    // Tests that the message converter serializes messages as JSON.
    @Test
    void messageConverterIsJacksonJsonConverter() {

        MessageConverter converter = config.rabbitMessageConverter();

        assertInstanceOf(JacksonJsonMessageConverter.class, converter);
    }

    // Tests that the reminder exchange uses the configured name.
    @Test
    void reminderExchangeUsesConfiguredName() {

        DirectExchange exchange = config.reminderExchange("fundoo.notes.exchange");

        assertEquals("fundoo.notes.exchange", exchange.getName());
        assertTrue(exchange.isDurable());
    }

    // Tests that the reminder queue uses the configured name.
    @Test
    void reminderQueueUsesConfiguredName() {

        Queue queue = config.reminderQueue("fundoo.notes.reminder.queue");

        assertEquals("fundoo.notes.reminder.queue", queue.getName());
        assertTrue(queue.isDurable());
    }

    // Tests that the binding connects the queue to the exchange with a key.
    @Test
    void reminderBindingUsesQueueExchangeAndRoutingKey() {

        Queue queue = config.reminderQueue("fundoo.notes.reminder.queue");
        DirectExchange exchange = config.reminderExchange("fundoo.notes.exchange");

        Binding binding = config.reminderBinding(
                queue, exchange, "reminder.requested");

        assertEquals("fundoo.notes.reminder.queue", binding.getDestination());
        assertEquals("fundoo.notes.exchange", binding.getExchange());
        assertEquals("reminder.requested", binding.getRoutingKey());
    }

    // Tests that the binding destination type is a queue.
    @Test
    void reminderBindingDestinationIsQueue() {

        Binding binding = config.reminderBinding(
                config.reminderQueue("fundoo.notes.reminder.queue"),
                config.reminderExchange("fundoo.notes.exchange"),
                "reminder.requested");

        assertEquals(Binding.DestinationType.QUEUE, binding.getDestinationType());
    }

    // Tests that two exchanges with different names are independent.
    @Test
    void reminderExchangeReflectsDifferentNames() {

        assertEquals("a.exchange", config.reminderExchange("a.exchange").getName());
        assertEquals("b.exchange", config.reminderExchange("b.exchange").getName());
    }
}
