# Dawaa Common

Shared AOP infrastructure for Dawaa business services.

## Maven dependency

    <dependency>
        <groupId>com.dawaa</groupId>
        <artifactId>dawaa-common</artifactId>
    </dependency>

The parent Maven POM manages the version.

## Shared annotations

- @RequiresRole
- @ComplianceAudit
- @RequiresPrescription
- @DispensingLimit
- @RetryOnFailure
- @ReleaseStockOnFailure

Do not rename or duplicate these annotations.

## Shared aspects

- RoleAuthorizationAspect: checks trusted caller role.
- ComplianceAuditAspect: appends audit records after successful operations.
- PerformanceMonitorAspect: monitors service methods.

## Configuration properties

dawaa.regulation.role-authorization.enabled=true
dawaa.regulation.compliance-audit.enabled=true
dawaa.performance.enabled=true
dawaa.performance.threshold-ms=500

Services using compliance audit persistence must configure:

dawaa.audit.persistence-enabled=true

They must provide implementations of AuditWriter and AuditTargetResolver.

AuditWriter must append records to the owning service's database.
AuditTargetResolver must return a safe identifier such as an order ID
or prescription ID, not raw prescription contents or sensitive data.

## Aspect trace

All custom aspects should report their outcomes using:

    AspectTrace.record(aspectName, outcome);

The X-Aspect-Trace response header is propagated through API Gateway.

## Precedence

- PerformanceMonitorAspect: 0
- RoleAuthorizationAspect: 1
- PrescriptionAspect: 2
- DispensingLimitAspect: 3
- PaymentRetryAspect: 4
- StockCompensationAspect: 6
- Spring transaction management: 7
- ComplianceAuditAspect: 8

Audited database writes must use @Transactional.
AuditWriter must participate in the same local transaction
and must not use REQUIRES_NEW.

An audit failure rolls back the business operation.
Stock compensation runs outside the failed local transaction.

## Security boundary

Business services trust X-User-Id and X-User-Role supplied by
API Gateway. Internal service ports must not be publicly exposed.

## Tests

    mvn -pl dawaa-common -am clean test
