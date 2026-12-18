package com.dawaa.order.aspect;

import com.dawaa.common.trace.AspectTrace;
import com.dawaa.order.client.CatalogClient;
import com.dawaa.order.dto.ReleaseRequest;
import com.dawaa.order.service.CheckoutState;
import org.aspectj.lang.annotation.AfterThrowing;
import org.aspectj.lang.annotation.Aspect;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

@Aspect
@Component
@Order(6)
@ConditionalOnProperty(name = "dawaa.stock-compensation.enabled", havingValue = "true", matchIfMissing = true)
public class StockCompensationAspect {

    private static final Logger log = LoggerFactory.getLogger(StockCompensationAspect.class);

    private final CatalogClient catalogClient;
    private final CheckoutState checkoutState;

    public StockCompensationAspect(CatalogClient catalogClient, CheckoutState checkoutState) {
        this.catalogClient = catalogClient;
        this.checkoutState = checkoutState;
    }

    @AfterThrowing(pointcut = "@annotation(com.dawaa.common.annotation.ReleaseStockOnFailure)", throwing = "failure")
    public void releaseStock(Exception failure) {
        String orderRef = checkoutState.getReservedOrderRef();
        if (orderRef == null) {
            AspectTrace.record("StockCompensation", "nothing reserved");
            return;
        }

        try {
            catalogClient.releaseStock(new ReleaseRequest(orderRef));
            log.info("Released stock for {} after checkout failed: {}", orderRef, failure.getMessage());
            AspectTrace.record("StockCompensation", "released");
        } catch (RuntimeException e) {
            log.error("Could not release stock for {}", orderRef, e);
            AspectTrace.record("StockCompensation", "release failed");
        }
    }
}
