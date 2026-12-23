package com.dawaa.prescription.config;

import com.dawaa.common.audit.AuditTargetResolver;
import com.dawaa.common.audit.AuditWriter;
import com.dawaa.prescription.model.Prescription;
import com.dawaa.prescription.service.AuditService;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Plugs this service's append-only audit table into the shared ComplianceAuditAspect from dawaa-common.
 * The aspect itself is registered by DawaaAutoConfiguration (needs dawaa.audit.persistence-enabled=true).
 */
@Configuration
public class AuditConfig {

    @Bean
    public AuditWriter auditWriter(AuditService auditService) {
        return record -> auditService.record(record.getActor(), record.getRole().name(),
                record.getAction(), record.getTarget());
    }

    @Bean
    public AuditTargetResolver auditTargetResolver() {
        return (action, arguments, result) ->
                result instanceof Prescription p ? "Prescription:" + p.getId() : String.valueOf(result);
    }
}
