package com.fundoonotes.messaging.rabbitmq;

import org.junit.jupiter.api.Test;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.DirectExchange;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.core.MessageProperties;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.rabbit.core.RabbitAdmin;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Project Name : Fundoo Notes Backend
 * Module       : Reminder Integration - RabbitMQ JSON Integration Test
 * Author       : Hemang
 * Date         : 14-11-2026
 *
 * Description:
 * Verifies JSON reminder messages through a real RabbitMQ broker.
 * Declares isolated queues per test, confirms JSON conversion, and checks
 * binding, routing, and payload round trips end to end.
 */

@SpringBootTest
class RabbitMQJsonIntegrationTest {

    // Template used to publish and consume messages.
    @Autowired
    private RabbitTemplate rabbitTemplate;

    // Admin used to declare and clean up test topology.
    @Autowired
    private RabbitAdmin rabbitAdmin;

    // Builds a unique suffix so parallel tests do not collide.
    private String suffix() {
        return UUID.randomUUID().toString().substring(0, 8);
    }

    // Declares an isolated queue and exchange pair for one test.
    private Queue declareQueue(String suffix) {

        Queue queue = new Queue("fundoo.test.json." + suffix, true, false, false);
        rabbitAdmin.declareQueue(queue);
        return queue;
    }

    // Declares an isolated direct exchange for one test.
    private DirectExchange declareExchange(String suffix) {

        DirectExchange exchange =
                new DirectExchange("fundoo.test.exchange." + suffix, false, true);
        rabbitAdmin.declareExchange(exchange);
        return exchange;
    }

    // Tests that a reminder wake-up round trips as JSON.
    @Test
    void shouldRoundTripReminderWakeUpAsJson() {

        String suffix = suffix();
        Queue queue = new Queue("fundoo.test.json." + suffix, true, false, false);
        DirectExchange exchange =
                new DirectExchange("fundoo.test.exchange." + suffix, false, true);

        try {
            rabbitAdmin.declareExchange(exchange);
            rabbitAdmin.declareQueue(queue);
            rabbitAdmin.declareBinding(
                    BindingBuilder.bind(queue)
                            .to(exchange)
                            .with("test.key"));

            Map<String, Object> payload = Map.of(
                    "reminderId", 25L,
                    "eventType", "REMINDER_REQUESTED"
            );

            rabbitTemplate.convertAndSend(
                    exchange.getName(),
                    "test.key",
                    payload
            );

            Message message =
                    rabbitTemplate.receive(queue.getName(), 10_000);

            assertNotNull(message);
            assertEquals(
                    MessageProperties.CONTENT_TYPE_JSON,
                    message.getMessageProperties().getContentType());

            String body = new String(message.getBody(), StandardCharsets.UTF_8);
            assertFalse(body.contains("CollSer"));
            assertFalse(body.contains("com.fundoonotes"));

            Object converted =
                    rabbitTemplate.getMessageConverter().fromMessage(message);
            assertNotNull(converted);

            @SuppressWarnings("unchecked")
            Map<String, Object> convertedMap = (Map<String, Object>) converted;

            assertEquals(
                    Set.of("reminderId", "eventType"),
                    convertedMap.keySet());
            assertEquals(25, convertedMap.get("reminderId"));
            assertEquals(
                    "REMINDER_REQUESTED",
                    convertedMap.get("eventType"));
        } finally {
            rabbitAdmin.deleteQueue(queue.getName());
            rabbitAdmin.deleteExchange(exchange.getName());
        }
    }

    // Tests that a declared queue is queryable through the admin.
    @Test
    void shouldDeclareQueueVisibleToAdmin() {

        String suffix = suffix();
        Queue queue = declareQueue(suffix);

        try {
            assertNotNull(rabbitAdmin.getQueueProperties(queue.getName()));
        } finally {
            rabbitAdmin.deleteQueue(queue.getName());
        }
    }

    // Tests that a message is only routed with the bound routing key.
    @Test
    void shouldNotRouteMessageWithWrongRoutingKey() {

        String suffix = suffix();
        Queue queue = declareQueue(suffix);
        DirectExchange exchange = declareExchange(suffix);

        try {
            rabbitAdmin.declareBinding(
                    BindingBuilder.bind(queue).to(exchange).with("correct.key"));

            rabbitTemplate.convertAndSend(
                    exchange.getName(), "wrong.key", Map.of("reminderId", 1L));

            assertNull(rabbitTemplate.receive(queue.getName(), 500));

            rabbitTemplate.convertAndSend(
                    exchange.getName(), "correct.key", Map.of("reminderId", 2L));

            assertNotNull(rabbitTemplate.receive(queue.getName(), 2_000));
        } finally {
            rabbitAdmin.deleteQueue(queue.getName());
            rabbitAdmin.deleteExchange(exchange.getName());
        }
    }

    // Tests that two messages are received in publish order.
    @Test
    void shouldReceiveMessagesInPublishOrder() {

        String suffix = suffix();
        Queue queue = declareQueue(suffix);
        DirectExchange exchange = declareExchange(suffix);

        try {
            rabbitAdmin.declareBinding(
                    BindingBuilder.bind(queue).to(exchange).with("order.key"));

            rabbitTemplate.convertAndSend(
                    exchange.getName(), "order.key", Map.of("reminderId", 10L));
            rabbitTemplate.convertAndSend(
                    exchange.getName(), "order.key", Map.of("reminderId", 11L));

            Message first = rabbitTemplate.receive(queue.getName(), 5_000);
            Message second = rabbitTemplate.receive(queue.getName(), 5_000);

            assertNotNull(first);
            assertNotNull(second);

            @SuppressWarnings("unchecked")
            Map<String, Object> firstMap = (Map<String, Object>)
                    rabbitTemplate.getMessageConverter().fromMessage(first);
            @SuppressWarnings("unchecked")
            Map<String, Object> secondMap = (Map<String, Object>)
                    rabbitTemplate.getMessageConverter().fromMessage(second);

            assertEquals(10, firstMap.get("reminderId"));
            assertEquals(11, secondMap.get("reminderId"));
        } finally {
            rabbitAdmin.deleteQueue(queue.getName());
            rabbitAdmin.deleteExchange(exchange.getName());
        }
    }

    // Tests that the message body is valid UTF-8 JSON text.
    @Test
    void shouldProduceReadableJsonBody() {

        String suffix = suffix();
        Queue queue = declareQueue(suffix);
        DirectExchange exchange = declareExchange(suffix);

        try {
            rabbitAdmin.declareBinding(
                    BindingBuilder.bind(queue).to(exchange).with("json.key"));

            rabbitTemplate.convertAndSend(
                    exchange.getName(), "json.key",
                    Map.of("reminderId", 42L, "eventType", "REMINDER_REQUESTED"));

            Message message = rabbitTemplate.receive(queue.getName(), 5_000);
            assertNotNull(message);

            String body = new String(message.getBody(), StandardCharsets.UTF_8);

            assertTrue(body.startsWith("{"));
            assertTrue(body.contains("reminderId"));
            assertTrue(body.contains("REMINDER_REQUESTED"));
        } finally {
            rabbitAdmin.deleteQueue(queue.getName());
            rabbitAdmin.deleteExchange(exchange.getName());
        }
    }
}
