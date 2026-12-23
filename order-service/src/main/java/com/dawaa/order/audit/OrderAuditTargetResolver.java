package com.dawaa.order.audit;

import com.dawaa.common.audit.AuditTargetResolver;
import com.dawaa.order.model.Order;
import org.springframework.stereotype.Component;

@Component
public class OrderAuditTargetResolver implements AuditTargetResolver {

    @Override
    public String resolveTarget(String action, Object[] arguments, Object result) {
        if (result instanceof Order order) {
            return "Order " + order.getOrderRef();
        }
        return action;
    }
}
