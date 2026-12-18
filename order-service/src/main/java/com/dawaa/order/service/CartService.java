package com.dawaa.order.service;

import com.dawaa.common.annotation.DispensingLimit;
import com.dawaa.common.annotation.RequiresPrescription;
import com.dawaa.common.annotation.RequiresRole;
import com.dawaa.common.annotation.Role;
import com.dawaa.common.exception.DawaaException;
import com.dawaa.order.client.CatalogClient;
import com.dawaa.order.dto.CartResponse;
import com.dawaa.order.dto.DrugDto;
import com.dawaa.order.model.CartItem;
import com.dawaa.order.repository.CartItemRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;

@Service
public class CartService {

    private final CartItemRepository cartItemRepository;
    private final CatalogClient catalogClient;

    public CartService(CartItemRepository cartItemRepository, CatalogClient catalogClient) {
        this.cartItemRepository = cartItemRepository;
        this.catalogClient = catalogClient;
    }

    @RequiresRole(Role.CUSTOMER)
    @RequiresPrescription
    @DispensingLimit
    @Transactional
    public CartResponse addToCart(Long customerId, Long drugId, int qty) {
        if (drugId == null || qty < 1) {
            throw new DawaaException("INVALID_INPUT", "A drug and a quantity of at least 1 are required.",
                    HttpStatus.UNPROCESSABLE_ENTITY);
        }

        DrugDto drug = catalogClient.getDrug(drugId);
        CartItem item = cartItemRepository.findByCustomerIdAndDrugId(customerId, drugId)
                .orElse(new CartItem(customerId, drugId, drug.name(), 0, drug.price()));

        int newQuantity = item.getQuantity() + qty;
        if (drug.stock() < newQuantity) {
            throw new DawaaException("NO_STOCK",
                    "Not enough stock for " + drug.name() + ": available " + drug.stock(),
                    HttpStatus.CONFLICT);
        }

        item.setQuantity(newQuantity);
        item.setDrugName(drug.name());
        item.setUnitPrice(drug.price());
        cartItemRepository.save(item);
        return getCart(customerId);
    }

    @RequiresRole(Role.CUSTOMER)
    @Transactional
    public CartResponse removeFromCart(Long customerId, Long drugId) {
        CartItem item = cartItemRepository.findByCustomerIdAndDrugId(customerId, drugId)
                .orElseThrow(() -> new DawaaException("NOT_IN_CART",
                        "Drug " + drugId + " is not in your cart.", HttpStatus.NOT_FOUND));
        cartItemRepository.delete(item);
        return getCart(customerId);
    }

    @RequiresRole(Role.CUSTOMER)
    public CartResponse getCart(Long customerId) {
        List<CartItem> items = cartItemRepository.findByCustomerId(customerId);
        return new CartResponse(items, total(items));
    }

    public BigDecimal total(List<CartItem> items) {
        BigDecimal total = BigDecimal.ZERO;
        for (CartItem item : items) {
            total = total.add(item.getLineTotal());
        }
        return total;
    }
}
