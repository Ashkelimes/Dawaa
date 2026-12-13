# Task split (4 independent workstreams)

Requirements: `docs/Dawaa_System_Requirements.pdf`. Everyone reads sections 2, 5, 7 and 8 first, then their own part.
Work only inside your own folders. Code against `contracts/api-contracts.md` and the annotation stubs in `dawaa-common`; use mocks or stubs for services you depend on until they land.

## Member 1: Platform, security and shared aspects
Folders: `dawaa-common`, `eureka-server`, `api-gateway`, `user-service`, root `pom.xml`.
- Parent Maven pom, Spring Boot/Cloud versions, module list (do this first, in the first day, and merge to main).
- Eureka server; Gateway with JWT validation and X-User-Id / X-User-Role forwarding (NFR-01, NFR-11).
- User Service: register, login, BCrypt, JWT 60 min, seeded pharmacist/admin (FR-01, FR-02, NFR-03).
- dawaa-common aspects: RoleAuthorizationAspect, ComplianceAuditAspect + AuditRecord (append-only), PerformanceMonitorAspect (>500 ms), AspectTrace + X-Aspect-Trace header, @Order precedence, on/off config switches (NFR-02, 05, 08, 09, FR-15, FR-17).
- Report: sections 7.5, 5.6 diagrams for common.

## Member 2: Catalog and Prescription services
Folders: `catalog-service`, `prescription-service`.
- Catalog: drugs CRUD, search, classification, dispensing limit, stock, reserve (all-or-nothing) and release (FR-03 to FR-05, DOM-1, DOM-3, DOM-4).
- Prescription: upload with validation, pending queue, approve/reject, my prescriptions, coverage check, image access control, no content in logs (FR-06 to FR-09, NFR-04).
- Annotate approve/reject with @RequiresRole and @ComplianceAudit; audit log endpoint with filters (FR-16).
- Own MySQL schemas, OpenAPI docs (NFR-10), unit tests.

## Member 3: Order Service, payment and the order-side aspects
Folders: `order-service`, `payment-gateway-mock`.
- Cart, checkout, order history, DispensingHistory, Feign clients (FR-10, FR-13, FR-14).
- Aspects in the Order Service: PrescriptionAspect, DispensingLimitAspect, PaymentRetryAspect (3 attempts, 200/400 ms), StockCompensationAspect, with enable switches and AspectTrace reporting (FR-11, FR-12, NFR-06, NFR-07, NFR-09).
- PaymentService must be a separate bean so the retry proxy applies (section 7.7).
- Mock Payment Gateway: idempotent charge, configurable failure rate (PGW-1 to PGW-3).
- Audit log endpoint on Order (FR-16), @Transactional on writes.

## Member 4: Frontend, integration, demo and report
Folders: `frontend`, `docker-compose.yml`, `docs`.
- React app (desktop) for the three roles: login/register, catalog, upload/track prescriptions, cart, checkout, orders, pharmacist queue, admin drugs/stock/audit log (UC-01 to UC-11).
- Display X-Aspect-Trace labels next to each action and show refusal reasons (FR-17, NFR-12, CUS-5).
- docker-compose with MySQL databases per service and all services; start scripts.
- Demo script for the three highlights (aspect trace, regulation switches, payment failure injection); end-to-end test checklist.
- Owns the final written report/submission package and merges documentation.

## Dependencies and order
1. Day 1: Member 1 merges parent pom + module skeletons; everyone rebases.
2. Members 2 and 3 can start immediately against the contracts and annotation stubs; Member 4 builds UI against the contracts with mock data.
3. Integration week: Member 4 runs docker-compose end to end; owners fix their own issues.
