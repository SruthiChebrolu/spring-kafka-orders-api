package com.sruthi.orders.order;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.sruthi.orders.config.SecurityConfig;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

@WebMvcTest(OrderController.class)
@Import(SecurityConfig.class)
class OrderControllerSecurityTest {

    @Autowired
    private MockMvc mvc;

    @MockBean
    private OrderService orderService;

    private static final String BODY = """
        {"product": "keyboard", "quantity": 2, "unitPrice": 49.99}
        """;

    private static Order order(String id, String customer) {
        return new Order(id, customer, "keyboard", 2, new BigDecimal("49.99"), OrderStatus.PENDING,
            Instant.parse("2026-12-01T10:00:00Z"));
    }

    private static RequestPostProcessor user(String name) {
        return jwt().jwt(j -> j.subject(name)).authorities(new SimpleGrantedAuthority("ROLE_USER"));
    }

    private static RequestPostProcessor admin() {
        return jwt().jwt(j -> j.subject("admin")).authorities(new SimpleGrantedAuthority("ROLE_ADMIN"));
    }

    @Test
    void requestWithoutTokenIsRejected() throws Exception {
        mvc.perform(get("/api/orders/1")).andExpect(status().isUnauthorized());
    }

    @Test
    void userCanCreateOrderForThemselves() throws Exception {
        when(orderService.create(eq("alice"), any())).thenReturn(order("o-1", "alice"));

        mvc.perform(post("/api/orders").with(user("alice"))
                .contentType(MediaType.APPLICATION_JSON).content(BODY))
            .andExpect(status().isCreated())
            .andExpect(header().string("Location", "/api/orders/o-1"))
            .andExpect(jsonPath("$.customer").value("alice"));
    }

    @Test
    void invalidOrderIsRejectedWithBadRequest() throws Exception {
        mvc.perform(post("/api/orders").with(user("alice"))
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"product\": \"\", \"quantity\": 0, \"unitPrice\": -1}"))
            .andExpect(status().isBadRequest());
    }

    @Test
    void userCanReadOwnOrderButNotSomeoneElses() throws Exception {
        when(orderService.get("o-1")).thenReturn(order("o-1", "alice"));

        mvc.perform(get("/api/orders/o-1").with(user("alice"))).andExpect(status().isOk());
        mvc.perform(get("/api/orders/o-1").with(user("bob"))).andExpect(status().isForbidden());
    }

    @Test
    void adminCanReadAnyOrder() throws Exception {
        when(orderService.get("o-1")).thenReturn(order("o-1", "alice"));
        mvc.perform(get("/api/orders/o-1").with(admin())).andExpect(status().isOk());
    }

    @Test
    void onlyAdminCanListAndDeleteOrders() throws Exception {
        when(orderService.list()).thenReturn(List.of(order("o-1", "alice")));

        mvc.perform(get("/api/orders").with(user("alice"))).andExpect(status().isForbidden());
        mvc.perform(delete("/api/orders/o-1").with(user("alice"))).andExpect(status().isForbidden());

        mvc.perform(get("/api/orders").with(admin())).andExpect(status().isOk());
        mvc.perform(delete("/api/orders/o-1").with(admin())).andExpect(status().isNoContent());
    }

    @Test
    void unknownOrderReturnsNotFound() throws Exception {
        when(orderService.get("missing")).thenThrow(new OrderNotFoundException("missing"));
        mvc.perform(get("/api/orders/missing").with(admin())).andExpect(status().isNotFound());
    }
}
