package com.dawaa.order.service;

import org.springframework.stereotype.Component;
import org.springframework.web.context.annotation.RequestScope;

@Component
@RequestScope
public class CheckoutState {

    private String reservedOrderRef;

    public String getReservedOrderRef() {
        return reservedOrderRef;
    }

    public void setReservedOrderRef(String reservedOrderRef) {
        this.reservedOrderRef = reservedOrderRef;
    }
}
