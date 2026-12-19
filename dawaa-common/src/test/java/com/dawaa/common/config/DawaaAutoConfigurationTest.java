package com.dawaa.common.config;

import com.dawaa.common.annotation.RequiresRole;
import com.dawaa.common.annotation.Role;
import com.dawaa.common.aspect.RoleAuthorizationAspect;
import com.dawaa.common.aspect.ComplianceAuditAspect;
import com.dawaa.common.aspect.PerformanceMonitorAspect;
import com.dawaa.common.audit.AuditWriter;
import com.dawaa.common.audit.AuditTargetResolver;
import com.dawaa.common.exception.GlobalExceptionHandler;
import com.dawaa.common.trace.AspectTrace;
import com.dawaa.common.trace.AspectTraceFilter;

import org.junit.jupiter.api.Test;

import org.springframework.aop.support.AopUtils;
import org.springframework.boot.autoconfigure.AutoConfigurations;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.boot.test.context.runner.WebApplicationContextRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.config.annotation.EnableWebMvc;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class DawaaAutoConfigurationTest {

    private final WebApplicationContextRunner runner =
            new WebApplicationContextRunner()
                    .withConfiguration(
                            AutoConfigurations.of(
                                    DawaaAutoConfiguration.class
                            )
                    );

    @Test
    void shouldRegisterDefaultComponents() {

        runner.run(context -> {

            assertThat(context)
                    .hasSingleBean(RoleAuthorizationAspect.class)
                    .hasSingleBean(PerformanceMonitorAspect.class)
                    .hasSingleBean(AspectTraceFilter.class)
                    .hasSingleBean(GlobalExceptionHandler.class)
                    .doesNotHaveBean(ComplianceAuditAspect.class);
        });
    }

    @Test
    void shouldDisableRoleAuthorization() {

        runner.withPropertyValues(
                "dawaa.regulation.role-authorization.enabled=false"
        ).run(context -> {

            assertThat(context)
                    .doesNotHaveBean(RoleAuthorizationAspect.class)
                    .hasSingleBean(PerformanceMonitorAspect.class);
        });
    }

    @Test
    void shouldDisablePerformanceMonitoring() {

        runner.withPropertyValues(
                "dawaa.performance.enabled=false"
        ).run(context -> {

            assertThat(context)
                    .doesNotHaveBean(PerformanceMonitorAspect.class)
                    .hasSingleBean(RoleAuthorizationAspect.class);
        });
    }

    @Test
    void shouldConfigurePerformanceThreshold() {

        runner.withPropertyValues(
                "dawaa.performance.threshold-ms=1000"
        ).run(context -> {

            PerformanceMonitorAspect aspect =
                    context.getBean(PerformanceMonitorAspect.class);

            assertThat(
                    ReflectionTestUtils.getField(
                            aspect,
                            "thresholdMs"
                    )
            ).isEqualTo(1000L);
        });
    }

    @Test
    void shouldRejectNegativePerformanceThreshold() {

        runner.withPropertyValues(
                "dawaa.performance.threshold-ms=-1"
        ).run(context -> {

            assertThat(context).hasFailed();

            assertThat(context.getStartupFailure())
                    .hasRootCauseInstanceOf(
                            IllegalArgumentException.class
                    );
        });
    }

    @Test
    void shouldEnableComplianceAudit() {

        runner.withPropertyValues(
                "dawaa.audit.persistence-enabled=true"
        ).withBean(
                AuditWriter.class,
                () -> record -> {}
        ).withBean(
                AuditTargetResolver.class,
                () -> (action, arguments, result) -> "Order:501"
        ).run(context -> {

            assertThat(context)
                    .hasSingleBean(ComplianceAuditAspect.class);
        });
    }

    @Test
    void shouldDisableComplianceAudit() {

        runner.withPropertyValues(
                "dawaa.audit.persistence-enabled=true",
                "dawaa.regulation.compliance-audit.enabled=false"
        ).run(context -> {

            assertThat(context)
                    .hasNotFailed()
                    .doesNotHaveBean(ComplianceAuditAspect.class);
        });
    }

    @Test
    void shouldFailWhenAuditDependenciesAreMissing() {

        runner.withPropertyValues(
                "dawaa.audit.persistence-enabled=true"
        ).run(context -> {

            assertThat(context).hasFailed();
        });
    }

    @Test
    void shouldNotActivateInNonWebApplication() {

        new ApplicationContextRunner()
                .withConfiguration(
                        AutoConfigurations.of(
                                DawaaAutoConfiguration.class
                        )
                ).run(context -> {

                    assertThat(context)
                            .doesNotHaveBean(RoleAuthorizationAspect.class)
                            .doesNotHaveBean(PerformanceMonitorAspect.class)
                            .doesNotHaveBean(ComplianceAuditAspect.class)
                            .doesNotHaveBean(AspectTraceFilter.class);
                });
    }

    @Test
    void shouldAllowAuthorizedHttpRequest() {

        runner.withUserConfiguration(
                HttpTestConfiguration.class
        ).run(context -> {

            assertThat(
                    AopUtils.isAopProxy(
                            context.getBean(TestController.class)
                    )
            ).isTrue();

            MockMvc mvc = MockMvcBuilders
                    .webAppContextSetup(context)
                    .addFilters(context.getBean(AspectTraceFilter.class))
                    .build();

            mvc.perform(
                    get("/test/admin")
                            .header("X-User-Id", "15")
                            .header("X-User-Role", "ADMIN")
            )
                    .andExpect(status().isOk())
                    .andExpect(content().string("success"))
                    .andExpect(header().string(
                            AspectTrace.HEADER_NAME,
                            "RoleAuthorization: passed"
                    ));
        });
    }

    @Test
    void shouldRejectUnauthorizedHttpRequest() {

        runner.withUserConfiguration(
                HttpTestConfiguration.class
        ).run(context -> {

            MockMvc mvc = MockMvcBuilders
                    .webAppContextSetup(context)
                    .addFilters(context.getBean(AspectTraceFilter.class))
                    .build();

            mvc.perform(
                    get("/test/admin")
                            .header("X-User-Id", "15")
                            .header("X-User-Role", "CUSTOMER")
            )
                    .andExpect(status().isForbidden())
                    .andExpect(jsonPath("$.reason").value("FORBIDDEN"))
                    .andExpect(jsonPath("$.message").value(
                            "You do not have permission to perform this action."
                    ))
                    .andExpect(header().string(
                            AspectTrace.HEADER_NAME,
                            "RoleAuthorization: blocked"
                    ));
        });
    }

    @Configuration(proxyBeanMethods = false)
    @EnableWebMvc
    static class HttpTestConfiguration {

        @Bean
        TestController testController() {
            return new TestController();
        }
    }

    @RestController
    public static class TestController {

        @GetMapping("/test/admin")
        @RequiresRole(Role.ADMIN)
        public String adminOperation() {
            return "success";
        }
    }
}
