package com.dawaa.order.service;

import com.dawaa.order.model.Order;
import com.dawaa.order.model.OrderItem;
import com.dawaa.order.repository.OrderRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
class DispensingHistoryTest {

    @Autowired
    private DispensingHistory dispensingHistory;

    @Autowired
    private OrderRepository orderRepository;

    @BeforeEach
    void setUp() {
        orderRepository.deleteAll();
    }

    @Test
    void sumsOnlyThisCustomerAndDrugInLast30Days() {
        saveOrder(7L, 5L, 4, 1);
        saveOrder(7L, 5L, 6, 29);
        saveOrder(7L, 5L, 100, 31);
        saveOrder(7L, 6L, 9, 1);
        saveOrder(8L, 5L, 9, 1);

        assertThat(dispensingHistory.quantityLast30Days(7L, 5L)).isEqualTo(10);
    }

    @Test
    void noOrdersMeansZero() {
        assertThat(dispensingHistory.quantityLast30Days(7L, 5L)).isZero();
    }

    private void saveOrder(Long customerId, Long drugId, int qty, int daysAgo) {
        Order order = new Order(UUID.randomUUID().toString(), customerId, "Cairo", BigDecimal.TEN,
                "TX-1", LocalDateTime.now().minusDays(daysAgo));
        order.getItems().add(new OrderItem(drugId, "Drug " + drugId, qty, BigDecimal.ONE));
        orderRepository.save(order);
    }
}
