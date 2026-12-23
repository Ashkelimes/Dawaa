package com.dawaa.order.controller;

import com.dawaa.order.dto.AddToCartRequest;
import com.dawaa.order.dto.CartResponse;
import com.dawaa.order.service.CartService;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/cart")
public class CartController {

    private final CartService cartService;

    public CartController(CartService cartService) {
        this.cartService = cartService;
    }

    @GetMapping
    public CartResponse getCart(@RequestHeader("X-User-Id") Long customerId) {
        return cartService.getCart(customerId);
    }

    @PostMapping("/items")
    public CartResponse addItem(@RequestHeader("X-User-Id") Long customerId,
                                @RequestBody AddToCartRequest request) {
        return cartService.addToCart(customerId, request.drugId(), request.qty());
    }

    @DeleteMapping("/items/{drugId}")
    public CartResponse removeItem(@RequestHeader("X-User-Id") Long customerId,
                                   @PathVariable Long drugId) {
        return cartService.removeFromCart(customerId, drugId);
    }
}
