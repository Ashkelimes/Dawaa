package com.dawaa.order.controller;

import com.dawaa.order.dto.CheckoutRequest;
import com.dawaa.order.dto.DispensingHistoryResponse;
import com.dawaa.order.model.Order;
import com.dawaa.order.service.CheckoutService;
import com.dawaa.order.service.DispensingHistory;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
public class OrderController {

    private final CheckoutService checkoutService;
    private final DispensingHistory dispensingHistory;

    public OrderController(CheckoutService checkoutService, DispensingHistory dispensingHistory) {
        this.checkoutService = checkoutService;
        this.dispensingHistory = dispensingHistory;
    }

    @PostMapping("/checkout")
    @ResponseStatus(HttpStatus.CREATED)
    public Order checkout(@RequestHeader("X-User-Id") Long customerId,
                          @RequestBody CheckoutRequest request) {
        return checkoutService.checkout(customerId, request.address());
    }

    @GetMapping("/orders/mine")
    public List<Order> myOrders(@RequestHeader("X-User-Id") Long customerId) {
        return checkoutService.orderHistory(customerId);
    }

    @GetMapping("/orders/history/{userId}/{drugId}")
    public DispensingHistoryResponse dispensingHistory(@PathVariable Long userId, @PathVariable Long drugId,
                                                       @RequestParam(defaultValue = "30") int days) {
        int quantity = dispensingHistory.quantityInLastDays(userId, drugId, days);
        return new DispensingHistoryResponse(userId, drugId, days, quantity);
    }
}
