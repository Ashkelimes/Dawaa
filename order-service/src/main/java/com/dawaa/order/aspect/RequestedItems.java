package com.dawaa.order.aspect;

import com.dawaa.order.model.CartItem;
import com.dawaa.order.repository.CartItemRepository;
import org.aspectj.lang.JoinPoint;
import org.springframework.stereotype.Component;

import java.util.LinkedHashMap;
import java.util.Map;

@Component
public class RequestedItems {

    private final CartItemRepository cartItemRepository;

    public RequestedItems(CartItemRepository cartItemRepository) {
        this.cartItemRepository = cartItemRepository;
    }

    public Long customerId(JoinPoint joinPoint) {
        return (Long) joinPoint.getArgs()[0];
    }

    public Map<Long, Integer> quantitiesByDrug(JoinPoint joinPoint) {
        Object[] args = joinPoint.getArgs();
        Long customerId = (Long) args[0];
        Map<Long, Integer> result = new LinkedHashMap<>();

        if (joinPoint.getSignature().getName().equals("addToCart")) {
            Long drugId = (Long) args[1];
            int qty = (Integer) args[2];
            if (drugId != null) {
                int alreadyInCart = cartItemRepository.findByCustomerIdAndDrugId(customerId, drugId)
                        .map(CartItem::getQuantity)
                        .orElse(0);
                result.put(drugId, alreadyInCart + qty);
            }
        } else {
            for (CartItem item : cartItemRepository.findByCustomerId(customerId)) {
                result.put(item.getDrugId(), item.getQuantity());
            }
        }
        return result;
    }
}
