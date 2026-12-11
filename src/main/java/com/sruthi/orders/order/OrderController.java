package com.sruthi.orders.order;

import jakarta.validation.Valid;
import java.net.URI;
import java.util.Collection;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/orders")
public class OrderController {

    private final OrderService orderService;

    public OrderController(OrderService orderService) {
        this.orderService = orderService;
    }

    @PostMapping
    public ResponseEntity<Order> create(@Valid @RequestBody OrderRequest request, Authentication auth) {
        Order order = orderService.create(auth.getName(), request);
        return ResponseEntity.created(URI.create("/api/orders/" + order.id())).body(order);
    }

    /** Users may read only their own orders; admins may read any order. */
    @GetMapping("/{id}")
    public Order get(@PathVariable String id, Authentication auth) {
        Order order = orderService.get(id);
        boolean isAdmin = auth.getAuthorities().stream().anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN"));
        if (!isAdmin && !order.customer().equals(auth.getName())) {
            throw new AccessDeniedException("not your order");
        }
        return order;
    }

    @GetMapping
    public Collection<Order> list() {
        return orderService.list();
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable String id) {
        orderService.delete(id);
        return ResponseEntity.noContent().build();
    }
}
