package com.dawaa.common.config;

import com.dawaa.common.aspect.RoleAuthorizationAspect;
import com.dawaa.common.aspect.ComplianceAuditAspect;
import com.dawaa.common.aspect.PerformanceMonitorAspect;
import com.dawaa.common.audit.AuditWriter;
import com.dawaa.common.audit.AuditTargetResolver;
import com.dawaa.common.exception.GlobalExceptionHandler;
import com.dawaa.common.trace.AspectTraceFilter;

import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.EnableAspectJAutoProxy;
import org.springframework.transaction.annotation.EnableTransactionManagement;

@AutoConfiguration(beforeName = "org.springframework.boot.transaction.autoconfigure.TransactionAutoConfiguration")
@ConditionalOnWebApplication(
        type = ConditionalOnWebApplication.Type.SERVLET
)
@ConditionalOnClass(name = {
        "jakarta.servlet.Filter",
        "org.springframework.web.servlet.DispatcherServlet"
})
@EnableAspectJAutoProxy(proxyTargetClass = true)
public class DawaaAutoConfiguration {

    @Bean
    @ConditionalOnMissingBean
    @ConditionalOnProperty(
            name = "dawaa.regulation.role-authorization.enabled",
            havingValue = "true",
            matchIfMissing = true
    )
    public RoleAuthorizationAspect roleAuthorizationAspect() {
        return new RoleAuthorizationAspect();
    }

    @Bean
    @ConditionalOnMissingBean
    @ConditionalOnProperty(
            name = "dawaa.performance.enabled",
            havingValue = "true",
            matchIfMissing = true
    )
    public PerformanceMonitorAspect performanceMonitorAspect(
            @Value("${dawaa.performance.threshold-ms:500}")
            long thresholdMs
    ) {

        if (thresholdMs < 0) {
            throw new IllegalArgumentException(
                    "Performance threshold cannot be negative."
            );
        }

        return new PerformanceMonitorAspect(thresholdMs);
    }

    @Bean
    @ConditionalOnMissingBean
    public AspectTraceFilter aspectTraceFilter() {
        return new AspectTraceFilter();
    }

    @Bean
    @ConditionalOnMissingBean
    public GlobalExceptionHandler globalExceptionHandler() {
        return new GlobalExceptionHandler();
    }

    @Configuration(proxyBeanMethods = false)
    @ConditionalOnProperty(
            name = "dawaa.audit.persistence-enabled",
            havingValue = "true"
    )
    static class AuditConfiguration {

        @Bean
        @ConditionalOnMissingBean
        @ConditionalOnProperty(
                name = "dawaa.regulation.compliance-audit.enabled",
                havingValue = "true",
                matchIfMissing = true
        )
        public ComplianceAuditAspect complianceAuditAspect(
                AuditWriter auditWriter,
                AuditTargetResolver targetResolver
        ) {
            return new ComplianceAuditAspect(
                    auditWriter,
                    targetResolver
            );
        }
    }

    @Configuration(proxyBeanMethods = false)
    @ConditionalOnClass(name = {
            "org.springframework.transaction.annotation.EnableTransactionManagement",
            "org.springframework.transaction.PlatformTransactionManager"
    })
    @ConditionalOnProperty(
            name = "dawaa.audit.persistence-enabled",
            havingValue = "true"
    )
    @EnableTransactionManagement(order = 7, proxyTargetClass = true)
    static class AuditTransactionConfiguration {
    }

}
