package com.dawaa.order.aspect;

import com.dawaa.common.exception.DawaaException;
import com.dawaa.common.trace.AspectTrace;
import com.dawaa.order.client.CatalogClient;
import com.dawaa.order.client.PrescriptionClient;
import com.dawaa.order.dto.Classification;
import com.dawaa.order.dto.DrugDto;
import org.aspectj.lang.JoinPoint;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.annotation.Before;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;

@Aspect
@Component
@Order(2)
@ConditionalOnProperty(name = "dawaa.regulation.prescription.enabled", havingValue = "true", matchIfMissing = true)
public class PrescriptionAspect {

    private final CatalogClient catalogClient;
    private final PrescriptionClient prescriptionClient;
    private final RequestedItems requestedItems;

    public PrescriptionAspect(CatalogClient catalogClient, PrescriptionClient prescriptionClient,
                              RequestedItems requestedItems) {
        this.catalogClient = catalogClient;
        this.prescriptionClient = prescriptionClient;
        this.requestedItems = requestedItems;
    }

    @Before("@annotation(com.dawaa.common.annotation.RequiresPrescription)")
    public void checkPrescription(JoinPoint joinPoint) {
        Long customerId = requestedItems.customerId(joinPoint);

        for (Long drugId : requestedItems.quantitiesByDrug(joinPoint).keySet()) {
            DrugDto drug = catalogClient.getDrug(drugId);
            if (drug.classification() == Classification.OTC) {
                continue;
            }
            boolean covered = prescriptionClient.coverage(customerId, drugId).covered();
            if (!covered) {
                AspectTrace.record("Prescription", "blocked");
                throw new DawaaException("NO_PRESCRIPTION",
                        drug.name() + " needs a valid, approved prescription that covers it.",
                        HttpStatus.FORBIDDEN);
            }
        }

        AspectTrace.record("Prescription", "passed");
    }
}
