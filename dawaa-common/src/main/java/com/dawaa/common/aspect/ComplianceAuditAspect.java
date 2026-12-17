package com.dawaa.common.aspect;

import com.dawaa.common.annotation.ComplianceAudit;
import com.dawaa.common.audit.AuditRecord;
import com.dawaa.common.audit.AuditWriter;
import com.dawaa.common.audit.AuditTargetResolver;
import com.dawaa.common.context.RequestUserContext;
import com.dawaa.common.exception.DawaaException;
import com.dawaa.common.trace.AspectTrace;

import org.aspectj.lang.JoinPoint;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.annotation.AfterReturning;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpStatus;

import java.time.Instant;

@Aspect
@Order(5)
public class ComplianceAuditAspect {

    private final AuditWriter auditWriter;
    private final AuditTargetResolver targetResolver;

    public ComplianceAuditAspect(
            AuditWriter auditWriter,
            AuditTargetResolver targetResolver
    ) {
        this.auditWriter = auditWriter;
        this.targetResolver = targetResolver;
    }

    @AfterReturning(
            pointcut = "@annotation(complianceAudit)",
            returning = "result",
            argNames = "joinPoint,complianceAudit,result"
    )
    public void audit(
            JoinPoint joinPoint,
            ComplianceAudit complianceAudit,
            Object result
    ) {

        try {

            var user = RequestUserContext.currentUser()
                    .orElseThrow(() -> new DawaaException(
                            "FORBIDDEN",
                            "Audit requires an authenticated user.",
                            HttpStatus.FORBIDDEN
                    ));

            String target = targetResolver.resolveTarget(
                    complianceAudit.action(),
                    joinPoint.getArgs(),
                    result
            );

            if (target == null || target.isBlank()) {
                throw new IllegalStateException(
                        "Audit target could not be resolved."
                );
            }

            AuditRecord record = new AuditRecord(
                    user.userId(),
                    user.role(),
                    complianceAudit.action(),
                    target,
                    Instant.now()
            );

            auditWriter.append(record);

            AspectTrace.record(
                    "ComplianceAudit",
                    "recorded"
            );

        } catch (RuntimeException exception) {

            AspectTrace.record(
                    "ComplianceAudit",
                    "failed"
            );

            throw exception;
        }
    }
}
