package com.example.orders.web;

import com.example.orders.model.Order;
import com.example.orders.repo.OrderRepository;
import com.example.orders.service.OrderService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.security.oauth2.resource.servlet.OAuth2ResourceServerAutoConfiguration;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.http.MediaType;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(
    controllers = OrderController.class,
    excludeAutoConfiguration = OAuth2ResourceServerAutoConfiguration.class
)
@AutoConfigureMockMvc(addFilters = false)
@TestPropertySource(properties = "topics.orders=orders")
class OrderApiTest {

    @Autowired MockMvc mvc;

    @MockBean OrderService orderService;
    @MockBean OrderRepository orderRepo;

    @Test
    void postOrder_validPayload_returns202() throws Exception {
        when(orderService.create(any())).thenReturn(new Order());

        String body = """
            {
              "items": [
                {"productId": 1, "qty": 2},
                {"productId": 2, "qty": 1}
              ]
            }
            """;

        mvc.perform(post("/api/orders")
               .contentType(MediaType.APPLICATION_JSON)
               .content(body))
           .andExpect(status().isAccepted());
    }

    @Test
    void postOrder_emptyItems_returns400() throws Exception {
        String body = """
            {"items": []}
            """;

        mvc.perform(post("/api/orders")
               .contentType(MediaType.APPLICATION_JSON)
               .content(body))
           .andExpect(status().isBadRequest());
    }

    @Test
    void getOrders_returns200WithPagedResponse() throws Exception {
        var page = new PageImpl<>(List.of(new Order()), Pageable.ofSize(20), 1);
        when(orderRepo.findAll(any(Pageable.class))).thenReturn(page);

        mvc.perform(get("/api/orders"))
           .andExpect(status().isOk())
           .andExpect(jsonPath("$.content").isArray());
    }
}
