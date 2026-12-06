package com.fundoonotes.messaging.rabbitmq;

import org.junit.jupiter.api.Test;

import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.DirectExchange;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.core.MessageProperties;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.rabbit.core.RabbitAdmin;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.amqp.support.converter.JacksonJsonMessageConverter;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Project Name : Fundoo Notes Backend
 * Module       : Reminder Integration - JSON Broker Integration Tests
 * Author       : Hemang
 * Date         : 14-11-2026
 *
 * Description:
 * Verifies reminder wake-up messages through a real RabbitMQ broker.
 * Confirms JSON content type, numeric identifier preservation, absence of
 * Java type metadata, and independent delivery of each wake-up.
 */

@SpringBootTest
class RabbitMQJsonIntegrationTest {

    // Template used to publish and receive JSON messages.
    @Autowired
    private RabbitTemplate rabbitTemplate;

    // Admin used to declare and remove temporary broker resources.
    @Autowired
    private RabbitAdmin rabbitAdmin;

    // Temporary queue and exchange pair.
    private record Broker(Queue queue, DirectExchange exchange) {
    }

    // Declares a unique temporary queue, exchange, and binding.
    private Broker declareBroker() {

        String suffix = UUID.randomUUID().toString().substring(0, 8);
        Queue queue = new Queue("fundoo.test.json." + suffix, true, false, false);
        DirectExchange exchange =
                new DirectExchange("fundoo.test.exchange." + suffix, false, true);

        rabbitAdmin.declareExchange(exchange);
        rabbitAdmin.declareQueue(queue);
        rabbitAdmin.declareBinding(
                BindingBuilder.bind(queue)
                        .to(exchange)
                        .with("test.key"));

        return new Broker(queue, exchange);
    }

    // Removes the temporary broker resources.
    private void deleteBroker(Broker broker) {

        rabbitAdmin.deleteQueue(broker.queue().getName());
        rabbitAdmin.deleteExchange(broker.exchange().getName());
    }

    // Sends a reminder payload and receives the resulting message.
    private Message sendAndReceive(
            Broker broker,
            Map<String, Object> payload) {

        rabbitTemplate.convertAndSend(
                broker.exchange().getName(),
                "test.key",
                payload);

        Message message = rabbitTemplate.receive(broker.queue().getName(), 10_000);

        assertNotNull(message);
        return message;
    }

    // Converts a received message back into a map.
    @SuppressWarnings("unchecked")
    private Map<String, Object> converted(Message message) {

        Object converted = rabbitTemplate.getMessageConverter().fromMessage(message);

        assertInstanceOf(Map.class, converted);
        return (Map<String, Object>) converted;
    }

    // Tests that the round trip uses JSON without Java type metadata.
    @Test
    void shouldRoundTripReminderWakeUpAsJson() {

        Broker broker = declareBroker();

        try {
            Message message = sendAndReceive(broker, Map.of(
                    "reminderId", 25L,
                    "eventType", "REMINDER_REQUESTED"));

            assertEquals(
                    MessageProperties.CONTENT_TYPE_JSON,
                    message.getMessageProperties().getContentType());

            String body = new String(message.getBody(), StandardCharsets.UTF_8);
            assertFalse(body.contains("CollSer"));
            assertFalse(body.contains("com.fundoonotes"));
        } finally {
            deleteBroker(broker);
        }
    }

    // Tests that the reminder identifier stays numeric after conversion.
    @Test
    void shouldPreserveNumericReminderId() {

        Broker broker = declareBroker();

        try {
            Map<String, Object> converted = converted(sendAndReceive(broker, Map.of(
                    "reminderId", 26L,
                    "eventType", "REMINDER_REQUESTED")));

            assertInstanceOf(Number.class, converted.get("reminderId"));
            assertEquals(26, ((Number) converted.get("reminderId")).intValue());
        } finally {
            deleteBroker(broker);
        }
    }

    // Tests that the wake-up fields survive conversion unchanged.
    @Test
    void shouldPreserveWakeUpFields() {

        Broker broker = declareBroker();

        try {
            Map<String, Object> converted = converted(sendAndReceive(broker, Map.of(
                    "reminderId", 27L,
                    "eventType", "REMINDER_REQUESTED")));

            assertEquals(
                    Set.of("reminderId", "eventType"),
                    converted.keySet());
            assertEquals("REMINDER_REQUESTED", converted.get("eventType"));
        } finally {
            deleteBroker(broker);
        }
    }

    // Tests that two wake-ups are delivered as separate messages.
    @Test
    void shouldDeliverEachWakeUpSeparately() {

        Broker broker = declareBroker();

        try {
            rabbitTemplate.convertAndSend(
                    broker.exchange().getName(), "test.key",
                    Map.of("reminderId", 31L, "eventType", "REMINDER_REQUESTED"));
            rabbitTemplate.convertAndSend(
                    broker.exchange().getName(), "test.key",
                    Map.of("reminderId", 32L, "eventType", "REMINDER_REQUESTED"));

            Message first = rabbitTemplate.receive(broker.queue().getName(), 10_000);
            Message second = rabbitTemplate.receive(broker.queue().getName(), 10_000);

            assertNotNull(first);
            assertNotNull(second);
            assertEquals(31,
                    ((Number) converted(first).get("reminderId")).intValue());
            assertEquals(32,
                    ((Number) converted(second).get("reminderId")).intValue());
        } finally {
            deleteBroker(broker);
        }
    }

    // Tests that the configured converter is the Jackson JSON converter.
    @Test
    void shouldUseJacksonJsonMessageConverter() {

        assertInstanceOf(
                JacksonJsonMessageConverter.class,
                rabbitTemplate.getMessageConverter());
    }
}
