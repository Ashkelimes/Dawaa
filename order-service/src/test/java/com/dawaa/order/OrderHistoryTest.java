package com.dawaa.order;

import com.dawaa.order.model.Order;
import com.dawaa.order.model.OrderItem;
import com.dawaa.order.repository.OrderRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class OrderHistoryTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private OrderRepository orderRepository;

    @BeforeEach
    void setUp() {
        orderRepository.deleteAll();
        saveOrder("ORD-OLD", 7L, 5L, 4, 20);
        saveOrder("ORD-NEW", 7L, 5L, 3, 1);
        saveOrder("ORD-OTHER", 8L, 5L, 9, 1);
    }

    @Test
    void customerSeesOwnOrdersNewestFirst() throws Exception {
        mockMvc.perform(get("/orders/mine").header("X-User-Id", "7").header("X-User-Role", "CUSTOMER"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].orderRef").value("ORD-NEW"))
                .andExpect(jsonPath("$[1].orderRef").value("ORD-OLD"))
                .andExpect(jsonPath("$[0].items[0].quantity").value(3));
    }

    @Test
    void pharmacistCannotUseOrdersMine() throws Exception {
        mockMvc.perform(get("/orders/mine").header("X-User-Id", "7").header("X-User-Role", "PHARMACIST"))
                .andExpect(status().isForbidden());
    }

    @Test
    void dispensingHistoryEndpointSumsQuantity() throws Exception {
        mockMvc.perform(get("/orders/history/7/5"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.days").value(30))
                .andExpect(jsonPath("$.quantity").value(7));

        mockMvc.perform(get("/orders/history/7/5").param("days", "7"))
                .andExpect(jsonPath("$.quantity").value(3));
    }

    private void saveOrder(String orderRef, Long customerId, Long drugId, int qty, int daysAgo) {
        Order order = new Order(orderRef, customerId, "Cairo", BigDecimal.TEN, "TX-1",
                LocalDateTime.now().minusDays(daysAgo));
        order.getItems().add(new OrderItem(drugId, "Tramadol", qty, new BigDecimal("150.00")));
        orderRepository.save(order);
    }
}
