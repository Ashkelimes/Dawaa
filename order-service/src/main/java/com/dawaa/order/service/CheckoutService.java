package com.dawaa.order.service;

import com.dawaa.common.annotation.ComplianceAudit;
import com.dawaa.common.annotation.DispensingLimit;
import com.dawaa.common.annotation.ReleaseStockOnFailure;
import com.dawaa.common.annotation.RequiresPrescription;
import com.dawaa.common.annotation.RequiresRole;
import com.dawaa.common.annotation.Role;
import com.dawaa.common.exception.DawaaException;
import com.dawaa.order.client.CatalogClient;
import com.dawaa.order.dto.ReserveRequest;
import com.dawaa.order.dto.StockItem;
import com.dawaa.order.model.CartItem;
import com.dawaa.order.model.Order;
import com.dawaa.order.model.OrderItem;
import com.dawaa.order.repository.CartItemRepository;
import com.dawaa.order.repository.OrderRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Service
public class CheckoutService {

    private final CartItemRepository cartItemRepository;
    private final OrderRepository orderRepository;
    private final CatalogClient catalogClient;
    private final PaymentService paymentService;
    private final CartService cartService;
    private final CheckoutState checkoutState;

    public CheckoutService(CartItemRepository cartItemRepository, OrderRepository orderRepository,
                           CatalogClient catalogClient, PaymentService paymentService, CartService cartService,
                           CheckoutState checkoutState) {
        this.cartItemRepository = cartItemRepository;
        this.orderRepository = orderRepository;
        this.catalogClient = catalogClient;
        this.paymentService = paymentService;
        this.cartService = cartService;
        this.checkoutState = checkoutState;
    }

    @RequiresRole(Role.CUSTOMER)
    @RequiresPrescription
    @DispensingLimit
    @ReleaseStockOnFailure
    @ComplianceAudit(action = "DISPENSE")
    @Transactional
    public Order checkout(Long customerId, String address) {
        if (address == null || address.isBlank()) {
            throw new DawaaException("INVALID_INPUT", "A delivery address is required.",
                    HttpStatus.UNPROCESSABLE_ENTITY);
        }

        List<CartItem> cartItems = cartItemRepository.findByCustomerId(customerId);
        if (cartItems.isEmpty()) {
            throw new DawaaException("EMPTY_CART", "Your cart is empty.", HttpStatus.UNPROCESSABLE_ENTITY);
        }

        String orderRef = "ORD-" + UUID.randomUUID();
        List<StockItem> stockItems = new ArrayList<>();
        for (CartItem item : cartItems) {
            stockItems.add(new StockItem(item.getDrugId(), item.getQuantity()));
        }
        catalogClient.reserveStock(new ReserveRequest(orderRef, stockItems));
        checkoutState.setReservedOrderRef(orderRef);

        BigDecimal total = cartService.total(cartItems);
        String paymentRef = paymentService.charge(orderRef, total);

        Order order = new Order(orderRef, customerId, address, total, paymentRef, LocalDateTime.now());
        for (CartItem item : cartItems) {
            order.getItems().add(new OrderItem(item.getDrugId(), item.getDrugName(),
                    item.getQuantity(), item.getUnitPrice()));
        }
        orderRepository.save(order);
        cartItemRepository.deleteByCustomerId(customerId);
        return order;
    }

    @RequiresRole(Role.CUSTOMER)
    public List<Order> orderHistory(Long customerId) {
        return orderRepository.findByCustomerIdOrderByCreatedAtDesc(customerId);
    }
}
