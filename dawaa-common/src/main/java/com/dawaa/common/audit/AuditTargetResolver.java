package com.dawaa.common.audit;

public interface AuditTargetResolver {

    String resolveTarget(
            String action,
            Object[] arguments,
            Object result
    );
}
