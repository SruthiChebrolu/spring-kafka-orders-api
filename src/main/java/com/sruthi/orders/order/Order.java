package com.sruthi.orders.order;

import java.math.BigDecimal;
import java.time.Instant;

public record Order(
    String id,
    String customer,
    String product,
    int quantity,
    BigDecimal unitPrice,
    OrderStatus status,
    Instant createdAt) {

    public BigDecimal total() {
        return unitPrice.multiply(BigDecimal.valueOf(quantity));
    }

    public Order withStatus(OrderStatus newStatus) {
        return new Order(id, customer, product, quantity, unitPrice, newStatus, createdAt);
    }
}
