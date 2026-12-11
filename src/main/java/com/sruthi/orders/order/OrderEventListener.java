package com.sruthi.orders.order;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

/**
 * Consumes OrderCreatedEvent and confirms the order asynchronously. In a real
 * system this would be a separate service (payments, inventory) reacting to the event.
 */
@Component
public class OrderEventListener {

    private static final Logger log = LoggerFactory.getLogger(OrderEventListener.class);

    private final OrderService orderService;

    public OrderEventListener(OrderService orderService) {
        this.orderService = orderService;
    }

    @KafkaListener(topics = "${app.kafka.order-created-topic}")
    public void onOrderCreated(OrderCreatedEvent event) {
        log.info("received OrderCreatedEvent for order {}", event.orderId());
        orderService.confirm(event.orderId());
    }
}
