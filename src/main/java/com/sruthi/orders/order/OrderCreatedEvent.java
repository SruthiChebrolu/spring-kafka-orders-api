package com.sruthi.orders.order;

import java.math.BigDecimal;
import java.time.Instant;

/** Published to Kafka when an order is created. Keyed by orderId so events for one order stay in order. */
public record OrderCreatedEvent(String orderId, String customer, BigDecimal total, Instant createdAt) {

    static OrderCreatedEvent from(Order order) {
        return new OrderCreatedEvent(order.id(), order.customer(), order.total(), order.createdAt());
    }
}
