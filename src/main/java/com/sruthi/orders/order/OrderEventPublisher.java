package com.sruthi.orders.order;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

@Component
public class OrderEventPublisher {

    private static final Logger log = LoggerFactory.getLogger(OrderEventPublisher.class);

    private final KafkaTemplate<String, OrderCreatedEvent> kafka;
    private final String topic;

    public OrderEventPublisher(KafkaTemplate<String, OrderCreatedEvent> kafka,
                               @Value("${app.kafka.order-created-topic}") String topic) {
        this.kafka = kafka;
        this.topic = topic;
    }

    public void publish(OrderCreatedEvent event) {
        kafka.send(topic, event.orderId(), event).whenComplete((result, ex) -> {
            if (ex != null) {
                log.error("failed to publish OrderCreatedEvent for order {}", event.orderId(), ex);
            } else {
                log.info("published order {} to {}-{}@{}", event.orderId(), topic,
                    result.getRecordMetadata().partition(), result.getRecordMetadata().offset());
            }
        });
    }
}
