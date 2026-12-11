package com.sruthi.orders.order;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.kafka.test.context.EmbeddedKafka;

/** Full round trip through a real (embedded) Kafka broker: create, publish, consume, confirm. */
@SpringBootTest
@EmbeddedKafka(partitions = 1, topics = "orders.created", bootstrapServersProperty = "spring.kafka.bootstrap-servers")
class OrderKafkaIntegrationTest {

    @Autowired
    private OrderService orderService;

    @Test
    void createdOrderIsConfirmedByKafkaConsumer() throws InterruptedException {
        Order order = orderService.create("alice", new OrderRequest("monitor", 1, new BigDecimal("199.00")));
        assertThat(order.status()).isEqualTo(OrderStatus.PENDING);

        Instant deadline = Instant.now().plus(Duration.ofSeconds(15));
        while (orderService.get(order.id()).status() != OrderStatus.CONFIRMED && Instant.now().isBefore(deadline)) {
            Thread.sleep(100);
        }
        assertThat(orderService.get(order.id()).status()).isEqualTo(OrderStatus.CONFIRMED);
    }
}
