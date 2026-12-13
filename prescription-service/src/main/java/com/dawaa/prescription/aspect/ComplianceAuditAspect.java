package com.dawaa.prescription.aspect;

import com.dawaa.common.annotation.ComplianceAudit;
import com.dawaa.prescription.model.Prescription;
import com.dawaa.prescription.service.AuditService;
import jakarta.servlet.http.HttpServletRequest;
import org.aspectj.lang.annotation.AfterReturning;
import org.aspectj.lang.annotation.Aspect;
import org.springframework.stereotype.Component;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

/**
 * TEMPORARY copy: the shared ComplianceAuditAspect belongs to dawaa-common (Member 1).
 * Runs only after the business method returned, so refused operations are never recorded (PHA-4, REG-3).
 */
@Aspect
@Component
public class ComplianceAuditAspect {

    private final AuditService auditService;

    public ComplianceAuditAspect(AuditService auditService) {
        this.auditService = auditService;
    }

    @AfterReturning(pointcut = "@annotation(audit)", returning = "result")
    public void record(ComplianceAudit audit, Object result) {
        HttpServletRequest request =
                ((ServletRequestAttributes) RequestContextHolder.currentRequestAttributes()).getRequest();
        String target = result instanceof Prescription p ? "Prescription:" + p.getId() : String.valueOf(result);
        auditService.record(request.getHeader("X-User-Id"), request.getHeader("X-User-Role"),
                audit.action(), target);
    }
}
