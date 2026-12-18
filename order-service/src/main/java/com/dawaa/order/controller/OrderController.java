package com.dawaa.order.controller;

import com.dawaa.order.dto.CheckoutRequest;
import com.dawaa.order.model.Order;
import com.dawaa.order.service.CheckoutService;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class OrderController {

    private final CheckoutService checkoutService;

    public OrderController(CheckoutService checkoutService) {
        this.checkoutService = checkoutService;
    }

    @PostMapping("/checkout")
    @ResponseStatus(HttpStatus.CREATED)
    public Order checkout(@RequestHeader("X-User-Id") Long customerId,
                          @RequestBody CheckoutRequest request) {
        return checkoutService.checkout(customerId, request.address());
    }
}
