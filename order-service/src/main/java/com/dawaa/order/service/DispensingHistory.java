package com.dawaa.order.service;

import com.dawaa.order.repository.OrderRepository;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;

@Service
public class DispensingHistory {

    private final OrderRepository orderRepository;

    public DispensingHistory(OrderRepository orderRepository) {
        this.orderRepository = orderRepository;
    }

    public int quantityLast30Days(Long customerId, Long drugId) {
        return quantityInLastDays(customerId, drugId, 30);
    }

    public int quantityInLastDays(Long customerId, Long drugId, int days) {
        LocalDateTime since = LocalDateTime.now().minusDays(days);
        return orderRepository.sumQuantitySince(customerId, drugId, since);
    }
}
