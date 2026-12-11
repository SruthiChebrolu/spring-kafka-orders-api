package com.sruthi.orders.order;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

class OrderServiceTest {

    private static final Instant NOW = Instant.parse("2026-12-01T10:00:00Z");

    private OrderRepository repository;
    private OrderEventPublisher publisher;
    private OrderService service;

    @BeforeEach
    void setUp() {
        repository = new OrderRepository();
        publisher = mock(OrderEventPublisher.class);
        service = new OrderService(repository, publisher, Clock.fixed(NOW, ZoneOffset.UTC));
    }

    @Test
    void createSavesPendingOrderAndPublishesEvent() {
        Order order = service.create("alice", new OrderRequest("keyboard", 2, new BigDecimal("49.99")));

        assertThat(order.status()).isEqualTo(OrderStatus.PENDING);
        assertThat(order.customer()).isEqualTo("alice");
        assertThat(order.total()).isEqualByComparingTo("99.98");
        assertThat(repository.findById(order.id())).contains(order);

        ArgumentCaptor<OrderCreatedEvent> event = ArgumentCaptor.forClass(OrderCreatedEvent.class);
        verify(publisher).publish(event.capture());
        assertThat(event.getValue().orderId()).isEqualTo(order.id());
        assertThat(event.getValue().total()).isEqualByComparingTo("99.98");
        assertThat(event.getValue().createdAt()).isEqualTo(NOW);
    }

    @Test
    void confirmMovesPendingToConfirmedAndIsIdempotent() {
        Order order = service.create("alice", new OrderRequest("mouse", 1, new BigDecimal("19.99")));

        service.confirm(order.id());
        service.confirm(order.id());

        assertThat(service.get(order.id()).status()).isEqualTo(OrderStatus.CONFIRMED);
    }

    @Test
    void confirmIgnoresUnknownOrders() {
        service.confirm("does-not-exist");
        assertThat(repository.findAll()).isEmpty();
    }

    @Test
    void getAndDeleteUnknownOrderThrowsNotFound() {
        assertThatThrownBy(() -> service.get("missing")).isInstanceOf(OrderNotFoundException.class);
        assertThatThrownBy(() -> service.delete("missing")).isInstanceOf(OrderNotFoundException.class);
    }

    @Test
    void publisherIsNotCalledWhenNothingIsCreated() {
        service.list();
        verify(publisher, never()).publish(any());
    }
}
