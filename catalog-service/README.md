# catalog-service (port 8082)
Drugs, classification, dispensing limit, stock, and all-or-nothing reserve/release. Endpoints: `contracts/api-contracts.md`.

Stack as in the labs: Spring Boot 4.1.1, Java 17, Spring MVC, Spring Data JPA, MySQL (H2 in tests), AspectJ.

Run: start MySQL, then `mvn spring-boot:run` (env `DB_USER`, `DB_PASSWORD`; defaults root / empty). Demo drugs are seeded on first start.
Build `dawaa-common` first: `cd dawaa-common && mvn install`.
Test: `mvn test`. Callers send `X-User-Id` / `X-User-Role` headers (the Gateway does this in the full system).

`aspect/RoleAuthorizationAspect` is a TEMPORARY copy; delete it when Member 1's shared aspect lands in `dawaa-common`.
