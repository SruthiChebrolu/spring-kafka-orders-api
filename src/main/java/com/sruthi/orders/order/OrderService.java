package com.sruthi.orders.order;

import java.time.Clock;
import java.time.Instant;
import java.util.Collection;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

@Service
public class OrderService {

    private final OrderRepository repository;
    private final OrderEventPublisher publisher;
    private final Clock clock;

    @Autowired
    public OrderService(OrderRepository repository, OrderEventPublisher publisher) {
        this(repository, publisher, Clock.systemUTC());
    }

    OrderService(OrderRepository repository, OrderEventPublisher publisher, Clock clock) {
        this.repository = repository;
        this.publisher = publisher;
        this.clock = clock;
    }

    public Order create(String customer, OrderRequest request) {
        Order order = new Order(
            UUID.randomUUID().toString(),
            customer,
            request.product(),
            request.quantity(),
            request.unitPrice(),
            OrderStatus.PENDING,
            Instant.now(clock));
        repository.save(order);
        publisher.publish(OrderCreatedEvent.from(order));
        return order;
    }

    public Order get(String id) {
        return repository.findById(id).orElseThrow(() -> new OrderNotFoundException(id));
    }

    public Collection<Order> list() {
        return repository.findAll();
    }

    /** Idempotent: confirming an already-confirmed or deleted order is a no-op. */
    public void confirm(String id) {
        repository.findById(id)
            .filter(o -> o.status() == OrderStatus.PENDING)
            .ifPresent(o -> repository.save(o.withStatus(OrderStatus.CONFIRMED)));
    }

    public void delete(String id) {
        if (!repository.deleteById(id)) {
            throw new OrderNotFoundException(id);
        }
    }
}
