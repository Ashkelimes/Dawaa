package com.dawaa.order.aspect;

import com.dawaa.common.exception.DawaaException;
import com.dawaa.common.trace.AspectTrace;
import com.dawaa.order.client.CatalogClient;
import com.dawaa.order.dto.Classification;
import com.dawaa.order.dto.DrugDto;
import com.dawaa.order.service.DispensingHistory;
import org.aspectj.lang.JoinPoint;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.annotation.Before;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;

import java.util.Map;

@Aspect
@Component
@Order(3)
@ConditionalOnProperty(name = "dawaa.regulation.dispensing-limit.enabled", havingValue = "true", matchIfMissing = true)
public class DispensingLimitAspect {

    private final CatalogClient catalogClient;
    private final DispensingHistory dispensingHistory;
    private final RequestedItems requestedItems;

    public DispensingLimitAspect(CatalogClient catalogClient, DispensingHistory dispensingHistory,
                                 RequestedItems requestedItems) {
        this.catalogClient = catalogClient;
        this.dispensingHistory = dispensingHistory;
        this.requestedItems = requestedItems;
    }

    @Before("@annotation(com.dawaa.common.annotation.DispensingLimit)")
    public void checkLimit(JoinPoint joinPoint) {
        Long customerId = requestedItems.customerId(joinPoint);

        for (Map.Entry<Long, Integer> entry : requestedItems.quantitiesByDrug(joinPoint).entrySet()) {
            DrugDto drug = catalogClient.getDrug(entry.getKey());
            if (drug.classification() != Classification.CONTROLLED) {
                continue;
            }
            int limit = drug.maxQtyPer30Days();
            int bought = dispensingHistory.quantityLast30Days(customerId, drug.id());
            int requested = entry.getValue();
            if (bought + requested > limit) {
                AspectTrace.record("DispensingLimit", "blocked");
                throw new DawaaException("LIMIT_REACHED",
                        "You can buy at most " + limit + " of " + drug.name() + " in 30 days. "
                                + "Already bought: " + bought + ", requested: " + requested + ".",
                        HttpStatus.CONFLICT);
            }
        }

        AspectTrace.record("DispensingLimit", "passed");
    }
}
